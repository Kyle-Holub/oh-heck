package ohheck.lwjgl3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.ScreenUtils;

import ohheck.OhHeckGame;
import ohheck.campaign.Badge;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.Stage;
import ohheck.campaign.TableChallenge;
import ohheck.campaign.TrickShot;
import ohheck.campaign.TrickShots;
import ohheck.platform.GameOptions;
import ohheck.players.Bot;
import ohheck.players.Difficulty;
import ohheck.players.Player;
import ohheck.players.Seating;
import ohheck.records.GameLog;
import ohheck.records.LoggedGame;
import ohheck.rules.HandOrder;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;

/*
 * Plays a seeded game with a bot in your seat at fixed time steps, saving a screenshot the
 * first time each wanted state appears. CI runs it under Xvfb. Its arguments: the output folder, the
 * states to keep (all if blank) and the window size (1560x720 if left out; 1920x1080 for the store).
 * To run quickly it draws only the frames it captures and every fourth frame besides: Autoplay taps buttons
 * whose places the table finds while drawing, so they must not go stale. The PNGs are written on other threads,
 * without the film grain, which would double their size. A popup of news on a notice board can open whenever the
 * board comes into view, so the walk taps it away after a second wherever it appears, the first one kept as brief:news.
 * Autoplay leaves a hand's results after 2.2 seconds, so the steps on hand 7's results are brief, to reach its trick
 * review first. The run fails if any wanted picture was never taken.
 */
public class ScreenshotLauncher {

	private static final String[] WANTED = { "intro", "title", "zooming", "play", "ask", "skipped", "setup", "hall:collection", "hall:badges", "hall:badges:badge", "hall:scores", "hall:scores:game", "hall:statistics", "hall:rivals", "options", "options:credits", "pitching", "unfolding", "campaign", "map:welcome", "entering", "brief:chapter", "board:1", "board:habit", "turning", "chapter:1", "board:2", "brief:news", "board:3", "board:4", "door", "corridor", "brief:duel", "versus", "brief:won", "brief:puzzle", "shot:keep-streak", "shot:name-trump", "shot:widows-gift", "shot:widows-gift:widow", "cleared", "unveiling", "campaign:gauntlet", "handover:1", "challenge:handover:1", "tip:welcome", "tip:trump", "tip:bid", "tip:scoring", "tip:set", "picking", "shuffle:1", "deal:3", "bid:3",
			"trick:4", "collect:4", "trickwon:", "handend:4", "handover:4", "deal:4", "deal:7", "bidding:7", "menu:7", "resume", "watch:", "bigwatch:", "tricks:7", "tricks:7:", "play:8:",
			"tossing", "gameover", "halfway" };

	private static String[] only(String[] prefixes) {
		java.util.List<String> kept = new java.util.ArrayList<String>();
		for (String w : WANTED) {
			for (String p : prefixes) {
				if (!p.trim().isEmpty() && w.startsWith(p.trim())) {
					kept.add(w);
					break;
				}
			}
		}
		return kept.toArray(new String[0]);
	}

	private static final Integer[] SKIP = { 2, 5, 6 };

	private static final float STEP = 0.1f, SPEED = 2f, NEWS_SHOWN = 1f, BRIEFLY = 0.4f;
	private static final String NEWS = "brief:news";

	private static int settleFrames(String state) {
		if (state.equals("play")) {
			return 4;
		}
		if (state.equals("board:habit")) {
			return 5;
		}
		return switch (state.split(":")[0]) {
		case "intro", "title" -> 10;
		case "ask", "skipped" -> 3;
		case "corridor" -> 7;
		case "entering" -> 6;
		case "pitching" -> 3;
		case "handover", "unfolding" -> 6;
		case "picking" -> 15;
		case "shuffle" -> 5;
		case "tossing", "deal", "zooming", "door" -> 4;
		case "tip" -> 3;
		case "versus" -> 8;
		case "gameover" -> 3;
		case "unveiling" -> 21;
		case "halfway" -> 23;
		case "resume" -> 5;
		default -> 2;
		};
	}

	public static void main(String[] args) {
		String outDir = args.length > 0 ? args[0] : "screenshots";
		String[] list = args.length > 1 && !args[1].trim().isEmpty() ? only(args[1].split(",")) : WANTED;
		if (list.length == 0) {
			System.err.println("No screenshot states start with \"" + args[1] + "\". They are: " + Arrays.toString(WANTED));
			System.exit(1);
		}
		String[] size = (args.length > 2 ? args[2] : "1560x720").split("x");
		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
		config.setTitle("Oh Heck!");
		config.setWindowedMode(Integer.parseInt(size[0]), Integer.parseInt(size[1]));
		config.disableAudio(true);
		config.useVsync(false);
		config.setForegroundFPS(0);
		Capture capture = new Capture(outDir, list);
		OhHeckGame game = new OhHeckGame(scriptedRun(capture));
		capture.walk = new Walk(game);
		new Lwjgl3Application(game, config);
		if (!capture.wanted.isEmpty()) {
			System.err.println("Missing screenshots, never reached or never settled: " + capture.wanted);
			System.exit(1);
		}
	}

	private static GameOptions scriptedRun(GameOptions.FrameListener capture) {
		GameOptions o = new GameOptions();
		o.seed = 20261201L;
		o.autoplayHuman = true;
		o.persist = false;
		o.speed = SPEED;
		o.fixedStep = STEP;
		o.grain = false;
		o.skipHands.addAll(Arrays.asList(SKIP));
		o.log = someGames();
		o.frameListener = capture;
		return o;
	}

	private static final class Capture implements GameOptions.FrameListener {
		private static final int MAX_FRAMES = 20000, DRAW_EVERY = 4;

		private final String outDir;
		private final String[] list;
		private final Set<String> wanted;
		private final long start = System.nanoTime();
		private int frames, framesInState, walkDoneAt = -1;
		private String state = "";
		Walk walk;

		Capture(String outDir, String[] list) {
			this.outDir = outDir;
			this.list = list;
			this.wanted = new HashSet<String>(Arrays.asList(list));
		}

		@Override
		public void onFrame(String now) {
			walk.onFrame(now, STEP * SPEED);
			frames++;
			if (walk.done() && walkDoneAt < 0) {
				walkDoneAt = frames;
			}
			if (!now.equals(state)) {
				state = now;
				framesInState = 0;
			}
			framesInState++;
			if (framesInState == settleFrames(state)) {
				captureIfWanted();
			}
			boolean finished = wanted.isEmpty()
					|| (state.equals("gameover") && framesInState > settleFrames(state) && walkDoneAt >= 0 && frames - framesInState >= walkDoneAt);
			if (finished || frames > MAX_FRAMES) {
				System.out.printf("Screenshots: %d frames in %.1f s, %d states not seen: %s%n", frames,
						(System.nanoTime() - start) / 1e9, wanted.size(), wanted);
				finishSaving();
				Gdx.app.exit();
			}
		}

		@Override
		public boolean drawsNextFrame() {
			if (frames % DRAW_EVERY == 0) {
				return true;
			}
			if (framesInState + 1 != settleFrames(state)) {
				return false;
			}
			for (String w : list) {
				if (state.startsWith(w) && wanted.contains(w)) {
					return true;
				}
			}
			return false;
		}

		private void captureIfWanted() {
			for (String w : list) {
				if (state.startsWith(w) && wanted.remove(w)) {
					save(outDir + "/" + String.format("%02d-", list.length - wanted.size()) + state.replace(':', '-') + ".png");
					return;
				}
			}
		}
	}

	private static GameLog someGames() {
		GameLog log = new GameLog();
		Random rng = new Random(7);
		for (int g = 0; g < 16; g++) {
			Difficulty level = Difficulty.values()[g % 3];
			Seating players = Player.draw(level, rng);
			Bot[] bots = { Bot.of(Difficulty.NORMAL, rng), players.at(1).bot(rng), players.at(2).bot(rng),
					players.at(3).bot(rng) };
			Match m = new Match(4, rng, rng.nextInt(4), RuleSet.STANDARD);
			while (m.phase() != Match.Phase.GAME_OVER) {
				int s = m.currentSeat();
				if (m.phase() == Match.Phase.BIDDING) {
					m.placeBid(s, bots[s].chooseBid(m.view(s)));
				} else if (m.phase() == Match.Phase.PLAYING) {
					m.playCard(s, bots[s].choosePlay(m.view(s)));
				} else {
					m.nextHand();
				}
			}
			log.add(logged(m, level, players, g));
		}
		return log;
	}

	private static LoggedGame logged(Match m, Difficulty level, Seating players, int game) {
		int[] scores = new int[4], bids = new int[m.handsScored()], tricks = new int[m.handsScored()];
		for (int s = 0; s < 4; s++) {
			scores[s] = m.score(s);
		}
		for (int h = 0; h < bids.length; h++) {
			bids[h] = m.bidInHand(Seating.YOU, h);
			tricks[h] = m.tricksInHand(Seating.YOU, h);
		}
		boolean campaign = game % 2 == 0;
		Chapter chapter = campaign ? Chapter.values()[game / 2 % Chapter.values().length] : null;
		Stage stage = null;
		if (campaign) {
			stage = game % 4 == 0 ? Stage.TABLE : Stage.FINAL;
		}
		return new LoggedGame("2026-12-" + (10 + game), chapter, stage, m.rules(), level, players, scores, bids, tricks);
	}

	private static final ExecutorService ENCODER = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

	private static void finishSaving() {
		ENCODER.shutdown();
		try {
			ENCODER.awaitTermination(5, TimeUnit.MINUTES);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private static void save(String path) {
		int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
		byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true);
		for (int i = 4; i <= pixels.length; i += 4) {
			pixels[i - 1] = (byte) 255;
		}
		Pixmap p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
		BufferUtils.copy(pixels, 0, p.getPixels(), pixels.length);
		ENCODER.execute(() -> {
			PixmapIO.writePNG(new FileHandle(path), p);
			p.dispose();
			System.out.println("Saved " + path);
		});
	}

	private static final class Walk {
		private static final String[] PRACTICE_TIPS = { "welcome", "dealer", "trump", "trick", "ranks" };

		private final List<String> states = new ArrayList<String>();
		private final List<Float> waits = new ArrayList<Float>();
		private final List<Runnable> actions = new ArrayList<Runnable>();
		private final OhHeckGame game;
		private int next;
		private float waited, newsFor;

		Walk(OhHeckGame game) {
			this.game = game;
			then("title", 3.5f, () -> game.title().play());
			then("play", 1.5f, () -> game.playMenu().askForHelp());
			then("ask", 1.5f, () -> game.playMenu().skipTutorial());
			then("skipped", 1.5f, () -> game.showGameSetup());
			then("setup", 1.5f, () -> {
				for (Badge b : List.of(Badge.CLEAN_SWEEP, Badge.BIG_SPENDER, Badge.MARATHONER)) {
					game.records().campaign().earn(b);
				}
				game.showHallOfFame(null);
			});
			then("hall:collection", 1.5f, () -> game.hallOfFame().showPage("Badges"));
			then("hall:badges", 1.5f, () -> game.hallOfFame().showBadge(Chapter.values().length + Badge.CLEAN_SWEEP.ordinal()));
			then("hall:badges:badge", 1.5f, () -> game.hallOfFame().showPage("High scores"));
			then("hall:scores", 1.5f, () -> game.hallOfFame().showScoreDetails(0));
			then("hall:scores:game", 1.5f, () -> game.hallOfFame().showPage("Statistics"));
			then("hall:statistics", 1.5f, () -> game.hallOfFame().showPage("Rivals"));
			then("hall:rivals", 1.5f, () -> game.showOptions());
			then("options", 1.5f, () -> game.optionsScreen().showPage("Credits"));
			then("options:credits", 1.5f, () -> game.showPlayMenu());
			then("play", 1.0f, () -> game.playMenu().pitchIntoCampaign());
			then("campaign", 1.0f, () -> game.campaignScreen().map().introduce());
			then("map:welcome", 1.0f, () -> game.campaignScreen().map().endIntro());
			then("campaign", 1.0f, () -> game.campaignScreen().chapter().open(Chapter.TWO));
			then("board:2", 1.5f, () -> game.campaignScreen().chapter().open(Chapter.THREE));
			then("board:3", 1.5f, () -> game.campaignScreen().chapter().open(Chapter.FOUR));
			then("board:4", 1.5f, () -> {
				game.campaignScreen().chapter().close();
				game.records().campaign().place(Chapter.ONE, Stage.TABLE, 2);
			});
			then("campaign", 1.5f, () -> game.campaignScreen().enter(Chapter.ONE));
			then("brief:chapter", 1.5f, () -> game.campaignScreen().chapter().go());
			then("board:1", 1.5f, () -> game.campaignScreen().chapter().readChampionsHabit());
			then("board:habit", 1.5f, () -> game.campaignScreen().chapter().foldLetter());
			then("board:1", 0.5f, () -> game.campaignScreen().chapter().turnTo(true));
			then("chapter:1", 1.5f, () -> game.campaignScreen().chapter().openStage(3));
			then("brief:duel", 1.0f, () -> game.campaignScreen().chapter().go());
			then("versus", 1.7f, () -> game.showCampaign());
			then("brief:won", 1.5f, () -> game.campaignScreen().chapter().go());
			then("chapter:1", 1.0f, () -> game.campaignScreen().chapter().briefPuzzle(TrickShots.of(Chapter.ONE).get(0)));
			then("brief:puzzle", 1.5f, () -> game.campaignScreen().chapter().go());
			then("shot:keep-streak", 3.5f, () -> game.playTrickShot(TrickShots.of(Chapter.TWO).get(0)));
			then("shot:name-trump", 7f, () -> game.playTrickShot(TrickShots.of(Chapter.FOUR).get(0)));
			then("shot:widows-gift", 1.5f, () -> game.trickShotTable().dismissTip());
			then("shot:widows-gift:widow:4", 1.5f, () -> {
				game.records().campaign().winThrough(Chapter.ONE, Stage.DUEL);
				for (TrickShot shot : TrickShots.of(Chapter.ONE)) {
					game.records().campaign().solve(shot.id);
				}
				for (TableChallenge challenge : TableChallenge.values()) {
					game.records().campaign().meet(challenge);
				}
				game.showChapterCleared(Chapter.ONE);
			});
			then("cleared", 1.5f, () -> {
				for (Chapter c : Chapter.values()) {
					game.records().campaign().winThrough(c, Stage.DUEL);
				}
				game.showChapterCleared(Chapter.FOUR);
			});
			then("cleared", 0.5f, () -> game.back());
			then("campaign:gauntlet", 1.0f, () -> game.playCampaign(Chapter.TWO, Stage.SECOND));
			then("handover:1", 0.6f, () -> game.tableInProgress().table().pressChallenge());
			then("challenge:handover:1", 1.0f, () -> {
				game.settings().setCardBack(Cosmetic.CLASSIC);
				game.settings().setCardFaces(Cosmetic.CLASSIC);
				game.settings().setFelt(Cosmetic.CLASSIC);
				game.assets().dress(Cosmetic.CLASSIC);
				game.playPractice(false);
			});
			for (String tip : PRACTICE_TIPS) {
				then("tip:" + tip, 0.8f, () -> game.practiceTable().dismissTip());
			}
			then("tip:bid", 0.8f, () -> game.practiceTable().dismissTip());
			then("tip:tracker", 0.3f, () -> game.practiceTable().dismissTip());
			then("tip:play", 0.3f, () -> game.practiceTable().dismissTip());
			then("tip:scoring", 0.8f, () -> game.practiceTable().dismissTip());
			then("tip:set", 0.8f, () -> game.newGame());
			then("handover:7", BRIEFLY, () -> game.showPlayMenu());
			then("play", 0.5f, () -> game.playMenu().openResume());
			then("resume", 1.0f, () -> game.playMenu().playOn());
			then("handover:7", BRIEFLY, () -> game.tableInProgress().table().pressStopwatch());
			then("watch:handover:7", BRIEFLY, () -> game.tableInProgress().table().pressStopwatch());
			then("bigwatch:handover:7", BRIEFLY, () -> {
				game.tableInProgress().table().tapStopwatch(0, 0);
				game.tableInProgress().table().reviewTricks(-1);
			});
			then("tricks:7", 0.6f, () -> game.tableInProgress().table().reviewTricks(1));
			then("tricks:7:2", 0.6f, () -> game.tableInProgress().table().reviewTricks(-2));
			then("gameover", 1.0f, () -> {
				game.settings().customize(r -> r.withOrder(HandOrder.UP_AND_DOWN).withMostCards(2));
				game.options().skipHands.clear();
				game.newGame();
			});
		}

		private void passNews(float elapsed) {
			newsFor += elapsed;
			if (newsFor >= NEWS_SHOWN) {
				newsFor = 0;
				game.campaignScreen().chapter().go();
			}
		}

		boolean done() {
			return next >= actions.size();
		}

		private void then(String state, float seconds, Runnable action) {
			states.add(state);
			waits.add(seconds);
			actions.add(action);
		}

		void onFrame(String state, float elapsed) {
			if (state.equals(NEWS) && next < actions.size() && !NEWS.equals(states.get(next))) {
				passNews(elapsed);
				return;
			}
			if (next >= actions.size() || !state.equals(states.get(next))) {
				return;
			}
			waited += elapsed;
			if (waited >= waits.get(next)) {
				waited = 0;
				actions.get(next++).run();
			}
		}
	}
}
