package ohheck.lwjgl3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import ohheck.OhHeckGame;
import ohheck.campaign.Badge;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.Door;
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
import ohheck.rules.Card;
import ohheck.rules.HandOrder;
import ohheck.rules.Match;
import ohheck.rules.Rank;
import ohheck.rules.RuleSet;
import ohheck.rules.Suit;
import ohheck.screens.ChapterView;

/*
 * A seeded game with a bot in your seat at fixed time steps, led through every screen: each step waits for a state,
 * lets it show for a while, then moves on. A popup of news on a notice board can open whenever the board comes into
 * view, so it is tapped away after a second wherever it appears. Autoplay leaves a hand's results after 2.7 seconds,
 * so the steps on hand 7's results are brief, to reach its trick review first.
 */
final class Tour implements Run {

	private static final Integer[] SKIP = { 2, 5, 6 };
	private static final float STEP = 0.1f, SPEED = 2f, NEWS_SHOWN = 1f, BRIEFLY = 0.4f;
	private static final int DUEL_OPENING = 3;
	private static final List<Integer> DUEL_SKIPS = List.of(1, 3);
	private static final String NEWS = "brief:news", LAST = "gameover";
	private static final int ENDING_SHOWN = 20;
	private static final String[] PRACTICE_TIPS = { "welcome", "dealer", "trump", "trick", "ranks" };

	private record Stop(String state, float seconds, Runnable action) {
	}

	private final List<Stop> stops = new ArrayList<Stop>();
	private final OhHeckGame game;
	private int next;
	private float waited, newsFor;
	private boolean leftLastGame;
	private int endingFor;

	Tour(OhHeckGame game) {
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
		then("hall:badges", 1.5f, () -> game.hallOfFame().showCollection());
		then("hall:collection", 2.5f, () -> game.hallOfFame().dealDeck());
		then("hall:deck", 2.5f, () -> game.hallOfFame().liftCard(Card.of(Rank.KING, Suit.HEARTS)));
		then("hall:deck:card", 1.5f, () -> game.showHallOfFame(null));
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
		then("board:2", 1.5f, () -> game.campaignScreen().chapter().turnTo(ChapterView.HALL));
		then("chapter:2", 1.0f, () -> game.campaignScreen().chapter().turnTo(ChapterView.SHOWDOWN));
		then("showdown:shut:2", 1.0f, () -> game.campaignScreen().chapter().open(Chapter.THREE));
		then("board:3", 1.5f, () -> game.campaignScreen().chapter().turnTo(ChapterView.HALL));
		then("chapter:3", 1.0f, () -> game.campaignScreen().chapter().turnTo(ChapterView.SHOWDOWN));
		then("showdown:shut:3", 1.0f, () -> game.campaignScreen().chapter().open(Chapter.FOUR));
		then("board:4", 1.5f, () -> game.campaignScreen().chapter().turnTo(ChapterView.HALL));
		then("chapter:4", 1.0f, () -> game.campaignScreen().chapter().turnTo(ChapterView.SHOWDOWN));
		then("showdown:shut:4", 1.0f, () -> {
			game.campaignScreen().chapter().close();
			game.records().campaign().place(Chapter.ONE, Stage.TABLE, 2);
		});
		then("campaign", 1.5f, () -> game.campaignScreen().enter(Chapter.ONE));
		then("brief:chapter", 1.5f, () -> game.campaignScreen().chapter().go());
		then("board:1", 1.5f, () -> game.campaignScreen().chapter().readChampionsHabit());
		then("board:habit", 1.5f, () -> game.campaignScreen().chapter().foldLetter());
		then("board:1", 0.5f, () -> game.campaignScreen().chapter().turnTo(ChapterView.HALL));
		then("chapter:1", 1.5f, () -> game.campaignScreen().chapter().turnTo(ChapterView.SHOWDOWN));
		then("showdown:shut:1", 1.5f, () -> game.campaignScreen().chapter().openStage(Door.DUEL));
		then("versus", 1.7f, () -> {
			game.options().skipHands.addAll(DUEL_SKIPS);
			for (int skipped = 0; skipped < DUEL_OPENING; skipped++) {
				game.tableInProgress().table().skip();
			}
		});
		then("choose:4", 0.8f, () -> game.tableInProgress().table().keepOrRefuse(true));
		then("chose:4", 1.0f, () -> {
			game.options().skipHands.removeAll(DUEL_SKIPS);
			game.showCampaign();
		});
		then("brief:won", 1.5f, () -> game.campaignScreen().chapter().go());
		then("showdown:shut:1", 1.0f, () -> game.campaignScreen().chapter().tryLocked(Door.DUEL));
		then("brief:locked", 1.5f, () -> game.campaignScreen().chapter().briefPuzzle(TrickShots.of(Chapter.ONE).get(0)));
		then("brief:puzzle", 1.5f, () -> game.campaignScreen().chapter().go());
		then("shot:keep-streak", 3.5f, () -> game.playTrickShot(TrickShots.of(Chapter.TWO).get(0)));
		then("shot:name-trump", 7f, () -> game.playTrickShot(TrickShots.of(Chapter.FOUR).get(0)));
		then("shot:widows-gift", 1.5f, () -> game.trickShotTable().dismissTip());
		then("shot:widows-gift:widow:4", 1.5f, () -> {
			game.records().campaign().winThrough(Chapter.ONE, Stage.TRIO);
			for (TrickShot shot : TrickShots.of(Chapter.ONE)) {
				game.records().campaign().solve(shot.id);
			}
			for (TableChallenge challenge : TableChallenge.values()) {
				game.records().campaign().meet(challenge);
			}
			game.showCampaign();
		});
		then("showdown:open:1", 1.0f, () -> {
			game.records().campaign().winThrough(Chapter.ONE, Stage.DUEL);
			game.showChapterCleared(Chapter.ONE);
		});
		then("cleared", 1.5f, () -> {
			for (Chapter c : Chapter.values()) {
				game.records().campaign().winThrough(c, Stage.DUEL);
			}
			game.showChapterCleared(Chapter.FOUR);
		});
		then("cleared", 0.5f, () -> game.back());
		then("campaign:gauntlet", 1.0f, () -> game.campaignScreen().map().back());
		then("campaign:cleared", 1.0f, () -> toShowdown(Chapter.TWO));
		walkOn(Chapter.TWO, () -> toShowdown(Chapter.THREE));
		walkOn(Chapter.THREE, () -> toShowdown(Chapter.FOUR));
		walkOn(Chapter.FOUR, () -> game.playParley(Chapter.THREE));
		then("parley:over", 3.0f, () -> game.parleyTable().forceLevel());
		then("parley:level:told", 2.0f, () -> game.playCampaign(Chapter.TWO, Stage.SECOND));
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

	private void toShowdown(Chapter c) {
		game.showCampaign();
		game.campaignScreen().chapter().open(c);
		game.campaignScreen().chapter().turnTo(ChapterView.SHOWDOWN);
	}

	private void walkOn(Chapter c, Runnable after) {
		then("showdown:open:" + c.number(), 1.0f, () -> game.campaignScreen().chapter().openStage(Door.DUEL));
		then("corridor:" + c.number(), 1.5f, after);
	}

	private void passNews() {
		newsFor += STEP * SPEED;
		if (newsFor >= NEWS_SHOWN) {
			newsFor = 0;
			game.campaignScreen().chapter().go();
		}
	}

	@Override
	public boolean over() {
		return endingFor >= ENDING_SHOWN;
	}

	String awaited() {
		return done() ? "" : stops.get(next).state();
	}

	boolean done() {
		return next >= stops.size();
	}

	private void then(String state, float seconds, Runnable action) {
		stops.add(new Stop(state, seconds, action));
	}

	@Override
	public void onFrame(String state) {
		if (done() && !leftLastGame) {
			leftLastGame = !state.equals(LAST);
		} else if (done() && state.equals(LAST)) {
			endingFor++;
		}
		if (!done() && state.equals(NEWS) && !awaited().equals(NEWS)) {
			passNews();
			return;
		}
		if (done() || !state.equals(awaited())) {
			return;
		}
		waited += STEP * SPEED;
		if (waited >= stops.get(next).seconds()) {
			waited = 0;
			Repeatable.enter(state);
			stops.get(next++).action().run();
		}
	}

	static GameOptions options(GameOptions.FrameListener listener) {
		GameOptions o = new GameOptions();
		o.seed = 20261201L;
		o.autoplayHuman = true;
		o.persist = false;
		o.speed = SPEED;
		o.fixedStep = STEP;
		o.grain = false;
		o.skipHands.addAll(Arrays.asList(SKIP));
		o.log = someGames();
		o.frameListener = listener;
		return o;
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
				if (m.phase() == Match.Phase.HAND_OVER) {
					m.nextHand();
				} else {
					int s = m.currentSeat();
					m.apply(bots[s].chooseMove(m.view(s)));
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
}
