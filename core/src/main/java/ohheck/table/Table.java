package ohheck.table;

import java.util.ArrayList;
import java.util.List;

import ohheck.anim.Kick;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.PracticeCoach;
import ohheck.campaign.PracticeRound;
import ohheck.platform.GameOptions;
import ohheck.platform.Settings;
import ohheck.players.Seating;
import ohheck.records.SavedGame;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.rules.Suit;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Wording;

/*
 * A game at the card table: it seats the players and starts or resumes the match, moves it on each step and answers
 * what your touches ask of it. TableSession holds what differs between custom, practice, campaign and trick shot tables, and
 * TableRenderer everything seen. Its parts read it as a TableScene and act on it as TableActions.
 */
public final class Table implements TableScene, TableActions {

	private static final float FORCED_PLAY_AFTER = 0.45f;
	private static final String WIN = "Win", SKIP = "Skip";

	private final GameHost game;
	private final GameOptions options;
	private final TableStreams streams;
	private final TableSession session;
	private final TableLayout layout = new TableLayout();
	private final OverlayTargets targets = new OverlayTargets();
	private final TableInput input = new TableInput(this, this, targets);
	private final TableRenderer renderer;
	private final TableSounds sounds;
	private final BadgeKeeper badges;
	private final Autoplay autoplay;
	private final TableFlow flow;
	private float time;

	public Table(GameHost game, Painter paint, TableSetup setup) {
		this.game = game;
		this.options = game.options();
		this.streams = new TableStreams(options.seed);
		this.session = new TableSession(game, setup);
		this.renderer = new TableRenderer(game, paint, this, targets, session);
		this.sounds = new TableSounds(game.audio());
		this.badges = new BadgeKeeper(game.records());
		this.autoplay = options.autoplayHuman && setup.kind != TableKind.TRICK_SHOT ? new Autoplay(this, input, targets, options) : null;
		List<TableFlow.Listener> listeners = new ArrayList<TableFlow.Listener>();
		if (autoplay != null) {
			listeners.add(autoplay);
		}
		listeners.addAll(List.of(new Upkeep(), renderer.effects, sounds));
		if (setup.kind != TableKind.PRACTICE) {
			listeners.add(session.keeper());
		}
		if (session.kind.saved()) {
			listeners.add(badges);
		}
		this.flow = new TableFlow(listeners.toArray(new TableFlow.Listener[0]));
		flow.pick().drawFrom(streams.draw);
		if (autoplay == null && options.fixedStep <= 0) {
			flow.thinkWith(Thinker.background());
		}
		if (setup.saved == null) {
			startGame();
		} else {
			resumeGame(setup.saved);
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
				hint(Wording.pickedTrump(pick.seat() == Seating.YOU ? null : cast().name(pick.seat()), pick.suit()));
			} else if (last instanceof Move.SwapWidow swap && swap.seat() != Seating.YOU) {
				hint(Wording.widowSwap(cast().name(swap.seat()), swap.give() != null));
			}
		}

		@Override
		public void gameEnded(Match m) {
			targets.clearGameOverButton();
		}
	}

	private void startGame() {
		seat(session.seatFresh(streams.seating));
		renderer.effects.reset();
		Match m = session.newMatch(streams.deck);
		renderer.overlays.setMatch(m);
		if (cast().practice()) {
			flow.useBots(PracticeRound.bots());
		}
		if (session.shot() != null) {
			layout.openHands = true;
			flow.useBots(session.shot().shot.bots());
			flow.endHandsWith(TableState.SHOT_OVER);
			flow.resume(m);
			return;
		}
		badges.fresh();
		flow.start(m);
		flow.pick().waitFor(session.kind.coveredFor());
		if (session.kind == TableKind.DUEL) {
			flow.enter(TableState.VERSUS);
		}
	}

	private void resumeGame(SavedGame saved) {
		seat(session.seatSaved(saved, streams.seating));
		renderer.overlays.setMatch(saved.match());
		flow.resume(saved.match());
	}

	private void seat(Seating players) {
		layout.seat(players.players());
		flow.seat(players, session.championId(), streams.bots);
	}

	public void update(float step) {
		float pace = flow.lastTrickDecidesYourBid() ? Settings.STANDARD_PACE : game.settings().speedFactor();
		float dt = step * options.speed * pace;
		if (renderer.exit.running()) {
			if (renderer.exit.update(step)) {
				session.leave(time);
			}
			return;
		}
		if (input.menuOpen()) {
			if (autoplay != null) {
				autoplay.whilePaused(dt);
			}
			return;
		}
		time += dt;
		flow.match().timePasses(step);
		renderer.overlays.timePasses(step);
		flow.deal().shuffleOnce(game.settings().fastGame());
		flow.pick().fast(game.settings().fastGame());
		if (!session.holdsTheTable(this, dt)) {
			flow.update(dt);
		}
		sounds.update(flow, time);
		renderer.update(dt);
		if (autoplay != null) {
			autoplay.update(dt);
		}
		playForcedCard(dt);
	}

	private void playForcedCard(float dt) {
		float t = flow.stateTime();
		boolean justDue = t >= FORCED_PLAY_AFTER && t - dt < FORCED_PLAY_AFTER;
		if (!justDue || !playsForcedCards() || !humanCanPlay() || tip() != null || input.dragging()) {
			return;
		}
		List<Card> legal = flow.match().legalPlays(Seating.YOU);
		if (legal.size() == 1) {
			play(legal.get(0));
		}
	}

	private boolean playsForcedCards() {
		return autoplay == null && game.settings().forcedPlays();
	}

	public void arrange(float w, float h) {
		renderer.arrange(w, h);
	}

	public void draw(float w, float h) {
		renderer.draw(w, h);
	}

	public boolean animating() {
		if (input.menuOpen() || tip() != null) {
			return false;
		}
		return flow.state().animating(this) || input.dragging() || renderer.animating() || finishing();
	}

	public Kick kick() {
		return renderer.effects.kick;
	}

	public void show() {
		Cosmetic look = session.duelLook();
		if (look != null) {
			game.assets().dress(look);
		}
		game.audio().startMusic();
	}

	public void hide() {
		sounds.stop();
		if (session.duelLook() != null) {
			game.assets().dress(game.settings());
		}
	}

	public void pause() {
		session.save(match());
		if (autoplay == null) {
			input.openMenu();
		}
	}

	public String stateTag() {
		return renderer.overlays.stopwatchTag() + renderer.overlays.challengeTag() + session.stateTag(this);
	}

	public boolean inCampaign() {
		return cast().campaign();
	}

	public SavedGame inProgress() {
		return session.saving(match());
	}

	public boolean isGameOver() {
		return flow.match().phase() == Match.Phase.GAME_OVER;
	}

	public void reviewTricks(int which) {
		targets.review(which);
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
	public TableCast cast() {
		return session.cast();
	}

	@Override
	public GameEnd end() {
		return renderer.effects.end;
	}

	@Override
	public boolean showdownLost() {
		return session.showdownLost(flow.match());
	}

	@Override
	public void retryShowdown() {
		session.playAgain();
	}

	@Override
	public boolean newBest() {
		return session.recorder.newBest();
	}

	@Override
	public float time() {
		return time;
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
	public ShotGuide shot() {
		return session.shot();
	}

	@Override
	public ChallengeView challenge() {
		return session.challenge();
	}

	@Override
	public String devButton() {
		if (!game.settings().devMode()) {
			return null;
		}
		if (session.shot() != null) {
			return SKIP;
		}
		return cast().campaign() ? WIN : null;
	}

	@Override
	public int leaving() {
		return session.leaving();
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

	@Override
	public boolean bid(int b) {
		return session.holdsBid(this, b) || flow.bid(b);
	}

	@Override
	public void play(Card c) {
		input.clearTouch();
		if (!session.holdsPlay(this, c)) {
			flow.play(c);
		}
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
		renderer.effects.skipEnd(flow.stateTime());
	}

	@Override
	public void hint(String s) {
		renderer.overlays.hint(s);
	}

	@Override
	public void dismissTip() {
		session.dismissTip();
		renderer.effects.dropSign(time);
	}

	@Override
	public void retryShot() {
		game.playTrickShot(session.shot().shot);
	}

	@Override
	public void backToBoard() {
		game.showBoard(session.shot().shot.chapter);
	}

	@Override
	public void refuseBid(int b) {
		renderer.overlays.refuseBid(b);
		sounds.refusedBid();
	}

	@Override
	public void refuseCard(Card c) {
		sounds.refusedCard();
	}

	@Override
	public void liftWidow() {
		sounds.liftedWidow();
	}

	@Override
	public void touchedCard() {
		sounds.touchedCard();
	}

	@Override
	public void forceWin() {
		if (session.shot() != null) {
			session.skipShot();
			backToBoard();
		} else {
			session.forceWin(match());
			leaveTable();
		}
	}

	@Override
	public boolean tapStopwatch(float x, float y) {
		Stopwatch.Tap tap = renderer.overlays.tapStopwatch(x, y);
		if (tap == Stopwatch.Tap.SHOWN) {
			sounds.stopwatchShown();
		}
		return tap != Stopwatch.Tap.MISSED;
	}

	@Override
	public boolean tapChallenge(float x, float y) {
		boolean tapped = renderer.overlays.tapChallenge(x, y);
		if (tapped) {
			sounds.challengeShown();
		}
		return tapped;
	}

	public void pressChallenge() {
		renderer.overlays.pressChallenge();
		sounds.challengeShown();
	}

	public void pressStopwatch() {
		renderer.overlays.pressStopwatch();
		sounds.stopwatchShown();
	}

	@Override
	public void leaveTable() {
		if (renderer.exit.running()) {
			return;
		}
		if (session.returnsToChapter()) {
			renderer.exit.start();
		} else {
			session.leave(time);
		}
	}

	public boolean exiting() {
		return renderer.exit.running();
	}

	@Override
	public void newGame() {
		game.abandonGame();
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
