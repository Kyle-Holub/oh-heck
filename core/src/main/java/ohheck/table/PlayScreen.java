package ohheck.table;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;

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
import ohheck.ui.BaseScreen;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * The card table screen: runs the table's flow each step and draws it in layers. What differs between a custom
 * game, practice and the campaign is in TableSession; the flourishes are in TableEffects.
 */
public class PlayScreen extends BaseScreen implements TableScene, TableActions {

	private final GameOptions options;
	private final TableStreams streams;
	private final TableSession session;
	private final TableLayout layout = new TableLayout();
	private final TableOverlays overlays;
	private final OverlayTargets targets = new OverlayTargets();
	private final TableFlow flow;
	private final TableSounds sounds;
	private final TableEffects effects;
	private final CardArt art;
	private final TableDrawing drawing;
	private final CardSprites cards = new CardSprites();
	private final YourSeat you;
	private final PracticeGuide guide;
	private final BadgeKeeper badges;
	private final TableInput input = new TableInput(this, this, targets);
	private final List<Card> handOrder = new ArrayList<Card>();
	private final List<Rectangle> handRects = new ArrayList<Rectangle>();
	private float time, refusedAt = -99;
	private Card refused;

	public static PlayScreen fresh(GameHost game) {
		return new PlayScreen(game, null, null, null, false);
	}

	public static PlayScreen practice(GameHost game, boolean firstTime) {
		PlayScreen p = new PlayScreen(game, null, null, null, true);
		if (firstTime) {
			p.session.firstPractice();
		}
		return p;
	}

	public static PlayScreen resume(GameHost game, SavedGame saved) {
		return new PlayScreen(game, saved, saved.chapter(), saved.stage(), false);
	}

	public static PlayScreen campaign(GameHost game, Chapter chapter, Stage stage) {
		return new PlayScreen(game, null, chapter, stage, false);
	}

	private PlayScreen(GameHost game, SavedGame saved, Chapter chapter, Stage stage, boolean practice) {
		super(game);
		this.session = new TableSession(game, chapter, stage, practice);
		this.guide = session.guide;
		this.options = game.options();
		this.streams = TableStreams.of(options.seed);
		this.art = new CardArt(batch, assets);
		this.overlays = new TableOverlays(paint, this, layout, art, targets);
		this.effects = new TableEffects(paint, art, this, game.audio(), overlays.ending(), session.kind, session.sign, !options.autoplayHuman);
		this.you = options.autoplayHuman ? new Autoplay(this, input, targets, options) : YourSeat.PERSON;
		this.drawing = new TableDrawing(this, paint, art, game.post(), game.settings()::handSort);
		this.badges = new BadgeKeeper(game.records());
		this.sounds = new TableSounds(game.audio());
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

	@Override
	public void skipGameEnd() {
		effects.skipEnd(flow.stateTime());
	}

	@Override
	public void refuseBid(int b) {
		overlays.refuseBid(b);
		game.audio().play(Audio.Effect.TANKARD);
	}

	@Override
	public void forceWin() {
		session.win();
		showHighScores();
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
	public boolean isMenuOpen() {
		return input.menuOpen();
	}

	@Override
	public boolean isDragging() {
		return input.dragging();
	}

	public boolean isGameOver() {
		return flow.match().phase() == Match.Phase.GAME_OVER;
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
	public TableFlow flow() {
		return flow;
	}

	@Override
	public float time() {
		return time;
	}

	@Override
	public Card pressedCard() {
		return input.pressed();
	}

	@Override
	public float dragX() {
		return input.dragX();
	}

	@Override
	public float dragY() {
		return input.dragY();
	}

	@Override
	public TableLayout layout() {
		return layout;
	}

	@Override
	public List<Card> handOrder() {
		return handOrder;
	}

	@Override
	public List<Rectangle> handRects() {
		return handRects;
	}

	@Override
	public boolean humanCanPlay() {
		return !input.menuOpen() && flow.yourTurnToPlay();
	}

	@Override
	protected void update(float step) {
		advance(step * options.speed * game.settings().speedFactor());
	}

	private void advance(float dt) {
		if (input.menuOpen()) {
			you.whilePaused(dt);
			return;
		}
		time += dt;
		if (finishing()) {
			if (guide.finaleFlips(time - dt, time)) {
				effects.sparks.burst(w / 2, h / 2, 120);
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

	@Override
	public boolean animating() {
		if (input.menuOpen() || tip() != null) {
			return false;
		}
		if (flow.state().animating(this)) {
			return true;
		}
		return input.dragging() || effects.animating() || cards.moving(time) || overlays.refusing() || finishing();
	}

	@Override
	public void show() {
		super.show();
		Cosmetic look = session.duelLook();
		if (look != null) {
			assets.dress(look, look);
		}
		game.audio().startMusic();
	}

	@Override
	public void hide() {
		super.hide();
		sounds.stop();
		if (session.duelLook() != null) {
			assets.dress(game.settings().cardBack(), game.settings().felt());
		}
	}

	@Override
	public String habit(int seat) {
		return session.habit(seat);
	}

	@Override
	public String name(int seat) {
		return session.name(seat);
	}

	@Override
	public void pause() {
		session.save(match());
		if (you.menuOnPause()) {
			input.openMenu();
		}
	}

	@Override
	protected void touchDown(float x, float y) {
		super.touchDown(x, y);
		input.touchDown(x, y);
	}

	@Override
	protected void touchDragged(float x, float y) {
		input.touchDragged(x, y);
	}

	@Override
	protected void touchUp(float x, float y) {
		if (!input.touchUp(x, y)) {
			super.touchUp(x, y);
		}
	}

	@Override
	protected void tap(float x, float y) {
		input.tap(x, y);
	}

	@Override
	protected void back() {
		input.back();
	}

	@Override
	public boolean bid(int b) {
		if (guide != null && (!flow.trumpFaceUp() || guide.update(this) || !guide.allows(match(), new Move.Bid(Seating.YOU, b)))) {
			return true;
		}
		return flow.bid(b);
	}

	@Override
	public boolean swapWidow(Card give, Card take) {
		input.clearTouch();
		return flow.swapWidow(give, take);
	}

	@Override
	public void refuseCard(Card c) {
		refused = c;
		refusedAt = time;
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
	public Card refusedCard() {
		return refused;
	}

	@Override
	public float refusedFor() {
		return time - refusedAt;
	}

	@Override
	public int reviewing() {
		return targets.review();
	}

	public void reviewTricks(int which) {
		targets.review(which);
	}

	@Override
	public Card hoveredCard() {
		return input.hovered();
	}

	@Override
	public boolean pickTrump(Suit s) {
		return flow.pickTrump(s);
	}

	@Override
	public boolean finishing() {
		return session.finishing();
	}

	@Override
	public boolean inPractice() {
		return guide != null;
	}

	@Override
	public String placardName(int seat) {
		return session.placardName(seat);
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
	public PracticeCoach.Tip tip() {
		return session.tip();
	}

	@Override
	public void dismissTip() {
		if (guide != null) {
			guide.dismiss();
		}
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
	public boolean skip() {
		return flow.skip();
	}

	@Override
	public boolean nextHand() {
		return flow.nextHand();
	}

	@Override
	public void hint(String s) {
		overlays.hint(s);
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

	@Override
	protected void draw() {
		ScreenUtils.clear(Palette.BG);
		kickX = effects.kick.dx(time);
		kickY = effects.kick.dy(time);
		kickZoom = effects.kick.zoom(time);
		begin();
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
		batch.end();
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
		if (flow.state() == TableState.VERSUS
				|| flow.state() == TableState.PICK_DEALER && !DealerPick.landed(flow.stateTime())) {
			return;
		}
		cards.draw(batch, assets, art, match(), flow.trumpFaceUp(), time, paint.fade());
		if (flow.isDealing()) {
			flow.deal().drawDeck(batch, assets, art, layout);
		}
	}

	@Override
	public String stateTag() {
		PracticeCoach.Tip t = tip();
		return t != null ? "tip:" + t.id() : guide != null ? "practice:" + TableState.describe(this) : TableState.describe(this);
	}

	private boolean gameOver() {
		return flow.state() == TableState.GAME_OVER;
	}
}
