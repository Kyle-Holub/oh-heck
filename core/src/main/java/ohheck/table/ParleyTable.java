package ohheck.table;

import java.util.Locale;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.parley.Parley;
import ohheck.parley.ParleyBot;
import ohheck.parley.Trick;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.players.Player;
import ohheck.records.SavedParley;
import ohheck.rules.Card;
import ohheck.ui.GameHost;

/*
 * A parley at a chapter's tavern as it is played: whose move it is, how long the other player takes, what is on show and
 * what your taps do. The first ever opens on how it plays. Each choice is saved, so leaving loses nothing, until somebody wins; then
 * your bids made count towards the chapter's seals. A level parley goes to SuddenDeath. Drawn by ParleyView.
 */
public final class ParleyTable {

	static final float SHOW = 1.5f, SWEEP = 0.34f;
	private static final float BUILDS_AFTER = 0.3f, LEADS_AFTER = 0.8f, LEADS_AFTER_BIDS = 1.6f, ANSWERS_AFTER = 0.9f, AUTOPLAY_AFTER = 0.5f, DRAWS_AFTER = 2;
	private static final double[] CAREFUL = { 0.45, 0.6, 0.75, 0.9 };
	private static final String SEEN = ".PARLEY";

	enum Mode {
		VERSUS, RULES, PLAYING, PAUSED, OVER
	}

	private final GameHost game;
	private final Random rng;
	private final Thinker thinker;
	final Chapter chapter;
	Player rival;
	Parley parley;
	private ParleyBot bot;
	Mode mode = Mode.VERSUS;
	float time, modeFor, phaseFor, shownFor;
	Trick shown;
	SuddenDeath death;
	int yourBid = -1, hisBid = -1, pickedCard = -1, pickedHouse = -1;
	Card taken;
	boolean tookHidden, bidsJustMade, level;
	String said = "", note = "";
	private boolean pausedFrom, hushed;
	private Future<Runnable> thinking;

	public ParleyTable(GameHost game, Chapter chapter) {
		this.game = game;
		this.chapter = chapter;
		GameOptions options = game.options();
		rng = GameOptions.random(options.seed, 0x9A41EL);
		thinker = options.fixedStep > 0 ? Thinker.AT_ONCE : Thinker.background();
		SavedParley saved = game.records().savedParley(rng);
		if (saved != null && saved.chapter() == chapter) {
			sit(Player.byId(saved.rivalId()), saved.parley());
			openRound();
			mode = Mode.PLAYING;
		} else {
			startAgain();
		}
	}

	void startAgain() {
		int seat = 1 + rng.nextInt(chapter.rivals.players() - 1);
		sit(chapter.rivals.at(seat), new Parley(chapter.emblem, rng));
		openRound();
		save();
		enter(Mode.VERSUS);
		game.audio().play(Audio.Effect.SHUFFLE);
	}

	private void sit(Player who, Parley p) {
		rival = who;
		parley = p;
		bot = new ParleyBot(CAREFUL[chapter.ordinal()], rng);
		thinking = null;
		shown = null;
		death = null;
		level = false;
		pausedFrom = false;
	}

	private void openRound() {
		yourBid = -1;
		hisBid = -1;
		taken = null;
		clearPicks();
		note = "";
		phaseFor = 0;
		said = parley.turn() == Parley.YOU ? "You lead this round." : rival.name + " leads this round.";
	}

	private void clearPicks() {
		pickedCard = -1;
		pickedHouse = -1;
	}

	void enter(Mode next) {
		mode = next;
		modeFor = 0;
	}

	public void update(float dt) {
		time += dt;
		modeFor += dt;
		if (mode == Mode.VERSUS && modeFor >= VersusBanner.LENGTH) {
			afterVersus();
		}
		if (mode == Mode.PLAYING) {
			phaseFor += dt;
			step(dt);
		}
		hush(death != null && mode == Mode.PLAYING);
		if (game.options().autoplayHuman) {
			autoplay();
		}
	}

	private void hush(boolean now) {
		if (now != hushed) {
			game.audio().duck(now);
			hushed = now;
		}
	}

	void afterVersus() {
		boolean told = game.settings().seen(chapter.name() + SEEN);
		game.settings().saw(chapter.name() + SEEN);
		enter(told ? Mode.PLAYING : Mode.RULES);
	}

	private void step(float dt) {
		if (shown != null) {
			showTrick(dt);
		} else if (death != null) {
			if (death.update(dt)) {
				deathTold();
			}
		} else if (parley.phase() == Parley.Phase.LEVEL) {
			level = true;
			death = new SuddenDeath(parley, rival.name, game.audio());
		} else if (thinking != null) {
			if (thinking.isDone() && phaseFor >= hisPause()) {
				Runnable decision = result(thinking);
				thinking = null;
				decision.run();
			}
		} else {
			letHimThink();
		}
	}

	private static Runnable result(Future<Runnable> thought) {
		try {
			return thought.get();
		} catch (InterruptedException | ExecutionException e) {
			throw new IllegalStateException("The other player couldn't decide", e);
		}
	}

	private float hisPause() {
		return switch (parley.phase()) {
		case BUILDING -> BUILDS_AFTER;
		case LEADING -> bidsJustMade ? LEADS_AFTER_BIDS : LEADS_AFTER;
		case ANSWERING -> ANSWERS_AFTER;
		default -> 0;
		};
	}

	private void letHimThink() {
		boolean his = parley.turn() == Parley.HIM;
		switch (parley.phase()) {
		case BUILDING -> {
			if (parley.builder() == Parley.HIM) {
				think(this::hisChoice);
			}
		}
		case BIDDING -> {
			if (hisBid < 0) {
				think(this::hisBidding);
			}
		}
		case LEADING, ANSWERING -> {
			if (his) {
				think(this::hisPlay);
			}
		}
		default -> {
		}
		}
	}

	private void think(Callable<Runnable> decision) {
		thinking = thinker.think(decision);
	}

	private Runnable hisChoice() {
		boolean keeps = bot.keeps(parley);
		return () -> {
			parley.choose(Parley.HIM, keeps);
			moved(Audio.Effect.PLAY_CARD);
		};
	}

	private Runnable hisBidding() {
		int bid = bot.bid(parley);
		return () -> {
			hisBid = bid;
			settleBids();
		};
	}

	private Runnable hisPlay() {
		ParleyBot.Play play = bot.play(parley);
		return () -> put(play.card(), play.houseCard());
	}

	private void moved(Audio.Effect sound) {
		phaseFor = 0;
		game.audio().play(sound);
		save();
	}

	private void save() {
		game.records().saveParley(new SavedParley(chapter, rival.id, parley));
	}

	void choose(boolean keep) {
		if (parley.phase() != Parley.Phase.BUILDING || parley.builder() != Parley.YOU) {
			return;
		}
		int at = parley.built();
		parley.choose(Parley.YOU, keep);
		taken = parley.inHand(Parley.YOU, at);
		tookHidden = !keep;
		moved(Audio.Effect.PLAY_CARD);
	}

	void bid(int n) {
		if (parley.phase() != Parley.Phase.BIDDING || yourBid >= 0 || !parley.canBid(Parley.YOU, n)) {
			return;
		}
		yourBid = n;
		settleBids();
	}

	private void settleBids() {
		if (yourBid < 0 || hisBid < 0) {
			return;
		}
		parley.bid(yourBid, hisBid);
		said = "You bid " + yourBid + ". " + rival.name + " bids " + hisBid + ".";
		bidsJustMade = true;
		moved(Audio.Effect.THUP);
	}

	boolean yourPlay() {
		boolean playing = parley.phase() == Parley.Phase.LEADING || parley.phase() == Parley.Phase.ANSWERING;
		return mode == Mode.PLAYING && shown == null && playing && parley.turn() == Parley.YOU;
	}

	void tapHouse(int j) {
		if (!yourPlay() || parley.phase() == Parley.Phase.ANSWERING || !parley.houseHas(j)) {
			return;
		}
		note = "";
		if (pickedCard >= 0) {
			tryPlay(pickedCard, j);
		} else {
			pickedHouse = pickedHouse == j ? -1 : j;
			game.audio().play(Audio.Effect.TICK);
		}
	}

	void tapCard(int i) {
		if (!yourPlay() || !parley.holding(Parley.YOU, i)) {
			return;
		}
		note = "";
		if (parley.phase() == Parley.Phase.ANSWERING) {
			tryPlay(i, parley.foughtOver());
		} else if (pickedHouse >= 0) {
			tryPlay(i, pickedHouse);
		} else {
			pickedCard = pickedCard == i ? -1 : i;
			game.audio().play(Audio.Effect.TICK);
		}
	}

	private void tryPlay(int card, int houseCard) {
		if (parley.canPlay(Parley.YOU, card, houseCard)) {
			put(card, houseCard);
			return;
		}
		note = "Follow suit: you hold " + parley.houseCard(houseCard).suit().name().toLowerCase(Locale.US) + ".";
		Audio audio = game.audio();
		audio.play(Audio.Effect.KNOCK);
		audio.buzz(Audio.Buzz.DOUBLE);
	}

	private void put(int card, int houseCard) {
		clearPicks();
		bidsJustMade = false;
		said = "";
		if (parley.phase() == Parley.Phase.LEADING) {
			parley.lead(card, houseCard);
		} else {
			shown = parley.answer(card);
			shownFor = 0;
			sayWho(shown.taker());
		}
		moved(Audio.Effect.PLAY_CARD);
	}

	private void sayWho(int taker) {
		said = switch (taker) {
		case Parley.YOU -> "";
		case Parley.HIM -> rival.name + " takes it.";
		default -> "The house takes it.";
		};
	}

	private void showTrick(float dt) {
		float before = shownFor;
		shownFor += dt;
		if (before < SHOW && shownFor >= SHOW) {
			game.audio().play(Audio.Effect.SWEEP);
		}
		if (shownFor < SHOW + SWEEP) {
			return;
		}
		shown = null;
		phaseFor = 0;
		said = parley.turn() == Parley.HIM ? rival.name + " leads." : "";
		if (parley.phase() == Parley.Phase.ROUND_OVER) {
			endRound();
		}
	}

	private void endRound() {
		boolean youMade = parley.madeBid(Parley.YOU, parley.bid(Parley.YOU));
		said = result("You", "your", Parley.YOU);
		note = result(rival.name, "his", Parley.HIM);
		game.audio().play(youMade ? Audio.Effect.STAMP : Audio.Effect.LOSE);
	}

	private String result(String who, String whose, int seat) {
		int bid = parley.bid(seat);
		return parley.madeBid(seat, bid) ? who + " made " + whose + " " + bid + "." : who + " bid " + bid + " and took " + parley.taken(seat) + ".";
	}

	void hurry() {
		shownFor = Math.max(shownFor, SHOW - 0.01f);
	}

	void next() {
		if (parley.phase() != Parley.Phase.ROUND_OVER || shown != null) {
			return;
		}
		parley.nextRound();
		switch (parley.phase()) {
		case LEVEL -> save();
		case OVER -> finish();
		default -> {
			openRound();
			moved(Audio.Effect.SHUFFLE);
		}
		}
	}

	private void deathTold() {
		death = null;
		if (parley.phase() == Parley.Phase.OVER) {
			finish();
		} else {
			save();
		}
	}

	private void finish() {
		record();
		showEnd();
	}

	private void record() {
		Campaign progress = game.records().campaign();
		progress.parley(chapter, parley.made(Parley.YOU), parley.winner() == Parley.YOU);
		game.records().saveCampaign();
		game.records().clearSavedParley();
	}

	private void showEnd() {
		game.audio().play(parley.winner() == Parley.YOU ? Audio.Effect.WIN : Audio.Effect.LOSE);
		enter(Mode.OVER);
	}

	boolean finalTableOpen() {
		return game.records().campaign().wonParley(chapter);
	}

	int best() {
		return game.records().campaign().bestParley(chapter);
	}

	boolean devMode() {
		return game.settings().devMode();
	}

	public void forceWin() {
		stopThinking();
		parley.forceWin();
		finish();
	}

	public void forceLevel() {
		stopThinking();
		parley.forceLevel();
		save();
		enter(Mode.PLAYING);
	}

	private void stopThinking() {
		thinking = null;
		shown = null;
		death = null;
	}

	void pause() {
		if (mode == Mode.PLAYING) {
			letGo();
			enter(Mode.PAUSED);
		}
	}

	void explain() {
		pausedFrom = true;
		enter(Mode.RULES);
	}

	boolean explaining() {
		return pausedFrom;
	}

	void playOn() {
		pausedFrom = false;
		enter(Mode.PLAYING);
	}

	public void letGo() {
		if (death != null) {
			death.letGo();
		}
	}

	void leave() {
		hush(false);
		game.showChapter(chapter);
	}

	private void autoplay() {
		if (mode == Mode.RULES && modeFor > 1) {
			playOn();
		}
		if (mode != Mode.PLAYING || phaseFor < AUTOPLAY_AFTER || shown != null) {
			return;
		}
		if (death != null) {
			if (death.stepFor() > DRAWS_AFTER) {
				death.drawForYou();
			}
			return;
		}
		switch (parley.phase()) {
		case BUILDING -> choose(parley.offered().suit() == parley.trump());
		case BIDDING -> {
			for (int bid = 0; bid < Parley.ROUNDS; bid++) {
				bid(bid);
			}
		}
		case LEADING, ANSWERING -> playAnything();
		case ROUND_OVER -> {
			if (phaseFor > 1) {
				next();
			}
		}
		default -> {
		}
		}
	}

	private void playAnything() {
		for (int j = 0; j < Parley.HAND; j++) {
			for (int i = 0; i < Parley.HAND && yourPlay(); i++) {
				boolean open = parley.phase() == Parley.Phase.LEADING ? parley.houseHas(j) : j == parley.foughtOver();
				if (open && parley.canPlay(Parley.YOU, i, j)) {
					put(i, j);
				}
			}
		}
	}

	public String stateTag() {
		return "parley:" + switch (mode) {
		case VERSUS -> "versus";
		case RULES -> "rules";
		case PAUSED -> "menu";
		case OVER -> "over";
		case PLAYING -> playing();
		};
	}

	private String playing() {
		if (shown != null) {
			return "trick";
		}
		return death == null ? switch (parley.phase()) {
		case BUILDING -> "build:" + parley.round();
		case BIDDING -> "bid:" + parley.round();
		case LEADING, ANSWERING -> "play:" + parley.round();
		case ROUND_OVER -> "told:" + parley.round();
		case LEVEL, OVER -> "end";
		} : death.tag();
	}

	public boolean animating() {
		return mode != Mode.PLAYING || phaseFor < 1 || shown != null || death != null || thinking != null;
	}
}
