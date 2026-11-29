package ohheck.table;

import java.util.List;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import ohheck.anim.Kick;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.PracticeCoach;
import ohheck.campaign.PracticeRound;
import ohheck.campaign.Stage;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.players.Seating;
import ohheck.records.SavedGame;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.rules.Suit;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Wording;

/*
 * A game at the card table: it seats the players and starts or resumes the match, moves the table on each step and
 * draws it in layers. Its parts read it as a TableScene and act on it as TableActions. What differs between a
 * custom game, practice and the campaign is in TableSession; the flourishes are in TableEffects.
 */
public final class Table implements TableScene, TableActions {

	private final GameHost game;
	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final GameOptions options;
	private final TableStreams streams;
	private final TableSession session;
	private final PracticeGuide guide;
	private final TableLayout layout = new TableLayout();
	private final OverlayTargets targets = new OverlayTargets();
	private final TableInput input = new TableInput(this, this, targets);
	private final CardSprites cards = new CardSprites();
	private final CardArt art;
	private final TableOverlays overlays;
	private final TableEffects effects;
	private final TableDrawing drawing;
	private final TableSounds sounds;
	private final BadgeKeeper badges;
	private final YourSeat you;
	private final TableFlow flow;
	private float time;

	public Table(GameHost game, Painter paint, SavedGame saved, Chapter chapter, Stage stage, boolean practice) {
		this.game = game;
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.options = game.options();
		this.streams = TableStreams.of(options.seed);
		this.session = new TableSession(game, chapter, stage, practice);
		this.guide = session.guide;
		this.art = new CardArt(batch, assets);
		this.overlays = new TableOverlays(paint, this, layout, art, targets);
		this.effects = new TableEffects(paint, art, this, game.audio(), overlays.ending(), session.kind, session.sign, !options.autoplayHuman);
		this.drawing = new TableDrawing(this, paint, art, game.post(), game.settings()::handSort);
		this.sounds = new TableSounds(game.audio());
		this.badges = new BadgeKeeper(game.records());
		this.you = options.autoplayHuman ? new Autoplay(this, input, targets, options) : YourSeat.PERSON;
		this.flow = practice ? new TableFlow(you, new Upkeep(), effects, sounds)
				: new TableFlow(you, new Upkeep(), effects, sounds, session.keeper(), badges);
		if (!you.thinkAtOnce() && options.fixedStep <= 0) {
			flow.thinkWith(Thinker.background());
		}
		if (saved == null) {
			startGame();
		} else {
			resumeGame(saved);
		}
	}

	public void firstPractice() {
		session.firstPractice();
	}

	private final class Upkeep implements TableFlow.Listener {
		@Override
		public void beforeDeal(Match m) {
			input.clearTouch();
			if (m.suddenDeath()) {
				hint(Wording.SUDDEN_DEATH);
			}
		}

		@Override
		public void changed(Match m) {
			session.save(m);
			List<Move> moves = m.moves();
			Move last = moves.isEmpty() ? null : moves.get(moves.size() - 1);
			if (last instanceof Move.PickTrump pick) {
				hint(Wording.pickedTrump(pick.seat() == Seating.YOU ? null : name(pick.seat()), pick.suit()));
			} else if (last instanceof Move.SwapWidow swap && swap.seat() != Seating.YOU) {
				hint(Wording.widowSwap(name(swap.seat()), swap.give() != null));
			}
		}

		@Override
		public void gameEnded(Match m) {
			targets.clearGameOverButtons();
		}
	}

	private void startGame() {
		seat(session.seatFresh(streams.seating));
		effects.reset();
		Match m = session.newMatch(streams.deck);
		overlays.setMatch(m);
		if (guide != null) {
			flow.useBots(PracticeRound.bots());
		}
		badges.fresh();
		flow.start(m);
		if (session.kind == TableKind.DUEL) {
			flow.enter(TableState.VERSUS);
		}
	}

	private void resumeGame(SavedGame saved) {
		seat(session.seatSaved(saved, streams.seating));
		overlays.setMatch(saved.match());
		flow.resume(saved.match());
	}

	private void seat(Seating players) {
		layout.seat(players.players());
		flow.seat(players, session.championId(), streams.bots);
	}

	public void update(float step) {
		float dt = step * options.speed * game.settings().speedFactor();
		if (input.menuOpen()) {
			you.whilePaused(dt);
			return;
		}
		time += dt;
		if (finishing()) {
			if (guide.finaleFlips(time - dt, time)) {
				effects.sparks.burst(layout.w / 2, layout.h / 2, 120);
			}
			if (guide.finaleEnds(time)) {
				game.finishPractice();
			}
		} else if (guide == null || !guide.update(this)) {
			flow.update(dt);
		}
		sounds.update(flow, time);
		overlays.update(dt);
		effects.update(dt, session.recorder.newHighScore());
		drawing.updateMotes(dt, flow.trumpFaceUp() && !gameOver());
		you.update(dt);
	}

	public boolean animating() {
		if (input.menuOpen() || tip() != null) {
			return false;
		}
		return flow.state().animating(this) || input.dragging() || effects.animating() || cards.moving(time) || overlays.refusing()
				|| finishing();
	}

	public Kick kick() {
		return effects.kick;
	}

	public void draw(float w, float h) {
		layout.resize(w, h);
		batch.draw(assets.table, 0, 0, w, h);
		effects.drawTension(w, h);
		drawTable();
		effects.drawFireworks();
		if (!input.menuOpen()) {
			overlays.drawMenuButton();
			flow.state().drawOverlay(this, overlays, session.recorder.newHighScore());
			if (tip() != null) {
				overlays.drawTip(tip());
			}
		}
		effects.drawShowerAndSparks();
		if (input.menuOpen()) {
			overlays.drawMenu();
		} else {
			overlays.drawHint();
		}
		effects.drawEdgesAndSign(w, h);
		if (finishing()) {
			guide.drawFinale(paint, layout, match(), time, w, h);
		}
		effects.drawArrival(w, h);
	}

	private void drawTable() {
		drawing.tally();
		drawing.bidTracker();
		drawing.trump(gameOver());
		drawing.widow();
		for (int seat = 0; seat < match().players(); seat++) {
			drawing.seat(seat);
		}
		drawing.momentum();
		effects.drawHitFlash();
		drawing.layoutHand();
		if (flow.state() == TableState.TRICK) {
			TrickView.drawTrickWon(art, assets, layout, match(), flow.stateTime());
		}
		cards.update(this, time);
		if (flow.state() == TableState.VERSUS || flow.state() == TableState.PICK_DEALER && !DealerPick.landed(flow.stateTime())) {
			return;
		}
		cards.draw(batch, assets, art, match(), flow.trumpFaceUp(), time, paint.fade());
		if (flow.isDealing()) {
			flow.deal().drawDeck(batch, assets, art, layout);
		}
	}

	public void show() {
		Cosmetic look = session.duelLook();
		if (look != null) {
			assets.dress(look, look);
		}
		game.audio().startMusic();
	}

	public void hide() {
		sounds.stop();
		if (session.duelLook() != null) {
			assets.dress(game.settings().cardBack(), game.settings().felt());
		}
	}

	public void pause() {
		session.save(match());
		if (you.menuOnPause()) {
			input.openMenu();
		}
	}

	public void touchDown(float x, float y) {
		input.touchDown(x, y);
	}

	public void touchDragged(float x, float y) {
		input.touchDragged(x, y);
	}

	public boolean touchUp(float x, float y) {
		return input.touchUp(x, y);
	}

	public void tap(float x, float y) {
		input.tap(x, y);
	}

	public void back() {
		input.back();
	}

	public String stateTag() {
		PracticeCoach.Tip t = tip();
		return t != null ? "tip:" + t.id() : guide != null ? "practice:" + TableState.describe(this) : TableState.describe(this);
	}

	public boolean isGameOver() {
		return flow.match().phase() == Match.Phase.GAME_OVER;
	}

	private boolean gameOver() {
		return flow.state() == TableState.GAME_OVER;
	}

	@Override
	public TableFlow flow() {
		return flow;
	}

	@Override
	public TableLayout layout() {
		return layout;
	}

	@Override
	public TableInput input() {
		return input;
	}

	@Override
	public float time() {
		return time;
	}

	@Override
	public String name(int seat) {
		return session.name(seat);
	}

	@Override
	public String habit(int seat) {
		return session.habit(seat);
	}

	@Override
	public String placardName(int seat) {
		return session.placardName(seat);
	}

	@Override
	public boolean inPractice() {
		return guide != null;
	}

	@Override
	public boolean inCampaign() {
		return session.kind.campaign();
	}

	@Override
	public boolean prizesWaiting() {
		return session.prizesWaiting();
	}

	@Override
	public boolean finishing() {
		return session.finishing();
	}

	@Override
	public PracticeCoach.Tip tip() {
		return session.tip();
	}

	@Override
	public boolean playable(Card c) {
		return match().legalPlays(Seating.YOU).contains(c) && session.allows(match(), new Move.Play(Seating.YOU, c));
	}

	@Override
	public boolean bidAllowed(int b) {
		return session.allows(match(), new Move.Bid(Seating.YOU, b));
	}

	@Override
	public int reviewing() {
		return targets.review();
	}

	public void reviewTricks(int which) {
		targets.review(which);
	}

	@Override
	public float podiumTime() {
		return gameOver() ? effects.end.podiumTime(flow.stateTime()) : -1;
	}

	@Override
	public float sinceResults() {
		return effects.end.sinceResults(flow.stateTime());
	}

	@Override
	public boolean podiumDone() {
		return effects.end.podiumDone(flow.stateTime());
	}

	@Override
	public boolean resultsShown() {
		return gameOver() && effects.end.resultsShown(flow.stateTime());
	}

	@Override
	public boolean bid(int b) {
		if (guide != null && (!flow.trumpFaceUp() || guide.update(this) || !guide.allows(match(), new Move.Bid(Seating.YOU, b)))) {
			return true;
		}
		return flow.bid(b);
	}

	@Override
	public void play(Card c) {
		input.clearTouch();
		if (guide != null && (guide.update(this) || !playable(c))) {
			return;
		}
		flow.play(c);
	}

	@Override
	public boolean pickTrump(Suit s) {
		return flow.pickTrump(s);
	}

	@Override
	public boolean swapWidow(Card give, Card take) {
		input.clearTouch();
		return flow.swapWidow(give, take);
	}

	@Override
	public boolean skip() {
		return flow.skip();
	}

	@Override
	public boolean nextHand() {
		return flow.nextHand();
	}

	@Override
	public void skipGameEnd() {
		effects.skipEnd(flow.stateTime());
	}

	@Override
	public void hint(String s) {
		overlays.hint(s);
	}

	@Override
	public void dismissTip() {
		if (guide != null) {
			guide.dismiss();
		}
	}

	@Override
	public void refuseBid(int b) {
		overlays.refuseBid(b);
		game.audio().play(Audio.Effect.TANKARD);
	}

	@Override
	public void refuseCard(Card c) {
		game.audio().play(Audio.Effect.THUP);
		game.audio().buzz(Audio.Buzz.DOUBLE);
	}

	@Override
	public void liftWidow() {
		game.audio().play(Audio.Effect.PAPER);
	}

	@Override
	public void touchedCard() {
		game.audio().buzz(Audio.Buzz.TICK);
	}

	@Override
	public void forceWin() {
		session.win();
		showHighScores();
	}

	@Override
	public void showHighScores() {
		session.leave(time);
	}

	@Override
	public void newGame() {
		session.playAgain();
	}

	@Override
	public void showOptions() {
		game.showOptions();
	}

	@Override
	public void showTitle() {
		game.showTitle();
	}
}
