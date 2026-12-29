package ohheck.records;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.Test;

import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.players.Bot;
import ohheck.players.Difficulty;
import ohheck.players.Player;
import ohheck.players.Seating;
import ohheck.rules.GameMode;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;

public class GameLogTest {

	static LoggedGame custom(int score, Difficulty level) {
		return new LoggedGame("2026-12-10", null, null, RuleSet.STANDARD, level, Seating.of(0, 1, 3), new int[] { score, 40, 30, 20 },
				new int[] { 1, 0 }, new int[] { 1, 1 });
	}

	static LoggedGame campaign(Stage stage, int score, int rival) {
		Seating rivals = stage == Stage.DUEL ? Seating.of(2) : Seating.of(0, 1, 3);
		int[] scores = stage == Stage.DUEL ? new int[] { score, rival } : new int[] { score, rival, 0, 0 };
		return new LoggedGame("2026-12-11", Chapter.ONE, stage, Chapter.ONE.rules(stage), Difficulty.NORMAL, rivals, scores,
				new int[] { 2, 0, 1 }, new int[] { 2, 1, 0 });
	}

	@Test
	public void aRivalIsBeatenOnlyByAGameWonAtTheirTable() {
		GameLog log = new GameLog();
		log.add(custom(10, Difficulty.EASY));
		assertEquals(0, log.winsAgainst(Player.byId(0)));
		log.add(custom(50, Difficulty.EASY));
		assertEquals(1, log.winsAgainst(Player.byId(0)));
		assertEquals(1, log.winsAgainst(Player.byId(3)));
		assertEquals(0, log.winsAgainst(Player.byId(2)));
	}

	@Test
	public void winsAgainstARivalCountOnlyGamesWonAtTheirTable() {
		GameLog log = new GameLog();
		log.add(custom(50, Difficulty.EASY));
		log.add(custom(10, Difficulty.EASY));
		log.add(custom(50, Difficulty.EASY));
		assertEquals(2, log.winsAgainst(Player.byId(0)));
		assertEquals(0, log.winsAgainst(Player.byId(2)));
	}

	@Test
	public void readsBackWhatItWrites() {
		GameLog log = new GameLog();
		log.add(custom(55, Difficulty.HARD));
		log.add(campaign(Stage.DUEL, 30, 12));
		log.add(new LoggedGame("2026-12-12", null, null, RuleSet.STANDARD, Difficulty.EASY, Seating.of(4, 5, 6), new int[] { 0, 0, 0, 0 },
				new int[0], new int[0]));
		GameLog back = GameLog.decode(log.encode());
		assertEquals(log.encode(), back.encode());
		LoggedGame duel = back.games().get(1);
		assertEquals(Chapter.ONE, duel.chapter());
		assertEquals(Stage.DUEL, duel.stage());
		assertArrayEquals(new int[] { 2, 0, 1 }, duel.bids());
		assertArrayEquals(new int[] { 30, 12 }, duel.scores());
	}

	@Test
	public void anotherFormatIsRefusedAndADamagedLineSkipped() {
		try {
			GameLog.decode("stats.format=2\nall.games=1\n");
			throw new AssertionError("read another format");
		} catch (IllegalArgumentException expected) {
		}
		GameLog log = new GameLog();
		log.add(custom(55, Difficulty.HARD));
		String text = log.encode() + "2026-12-10 nonsense\n" + custom(60, Difficulty.EASY).encode() + "\n";
		assertEquals(2, GameLog.decode(text).games().size());
	}

	@Test
	public void campaignTablesShareAListDuelsAnotherAndEachLevelItsOwn() {
		GameLog log = new GameLog();
		LoggedGame table = campaign(Stage.TABLE, 90, 10), duel = campaign(Stage.DUEL, 20, 10);
		LoggedGame hard = custom(40, Difficulty.HARD), easy = custom(80, Difficulty.EASY);
		for (LoggedGame g : List.of(table, duel, hard, easy)) {
			log.add(g);
		}
		for (LoggedGame g : List.of(table, duel, hard, easy)) {
			assertTrue(log.firstInItsList(g));
		}
		LoggedGame finalTable = campaign(Stage.FINAL, 50, 60);
		log.add(finalTable);
		assertFalse(log.firstInItsList(finalTable));
		LoggedGame lowerHard = custom(30, Difficulty.HARD), tiedHard = custom(40, Difficulty.HARD);
		log.add(lowerHard);
		log.add(tiedHard);
		assertFalse(log.firstInItsList(lowerHard));
		assertFalse(log.firstInItsList(tiedHard));
		assertEquals(3, log.best(g -> !g.campaign() && g.mode() == GameMode.CLASSIC && g.level() == Difficulty.HARD).size());
		assertEquals(List.of(easy, hard, tiedHard, lowerHard), log.best(g -> !g.campaign()));
		LoggedGame bigBidsHard = new LoggedGame("2026-12-10", null, null, RuleSet.STANDARD.with(RuleSet.Flag.BIG, true), Difficulty.HARD,
				Seating.of(0, 1, 3), new int[] { 45, 40, 30, 20 }, new int[] { 1 }, new int[] { 1 });
		log.add(bigBidsHard);
		assertTrue(log.firstInItsList(bigBidsHard));
		assertFalse(log.firstInItsList(hard));
	}

	@Test
	public void aGameWithSomeoneOffTheRosterIsSetAside() {
		String line = campaign(Stage.TABLE, 90, 10).encode().replace(" 0,1,3 ", " 0,1,999 ");
		assertEquals(0, GameLog.decode(new GameLog().encode() + line + "\n").games().size());
	}

	@Test
	public void onlyTheTenBestAreListed() {
		GameLog log = new GameLog();
		for (int i = 0; i < 15; i++) {
			log.add(custom(i, Difficulty.NORMAL));
		}
		List<LoggedGame> best = log.best(g -> true);
		assertEquals(GameLog.TOP, best.size());
		assertEquals(14, best.get(0).score());
		assertEquals(5, best.get(9).score());
	}

	@Test
	public void duelsCountApartFromTablesAndBiddingCountsEveryHand() {
		Summary s = Summary.of(List.of(campaign(Stage.TABLE, 90, 10), campaign(Stage.FINAL, 5, 60), campaign(Stage.DUEL, 20, 10),
				campaign(Stage.DUEL, 5, 10)));
		assertEquals(2, s.games);
		assertEquals(1, s.wins);
		assertArrayEquals(new int[] { 1, 1 }, s.duels.get(Chapter.ONE));
		assertEquals(12, s.hands);
		assertEquals(4, s.made);
		assertEquals(4, s.over);
		assertEquals(4, s.under);
		assertEquals(4, s.zeroBids);
		assertEquals(0, s.zeroMade);
		assertEquals(95, s.points);
		assertEquals(90, s.bestGame);
	}

	@Test
	public void aGameSavedAndResumedKeepsEveryHand() {
		Random rng = new Random(3);
		Bot bot = Bot.of(Difficulty.NORMAL, rng);
		Match m = Match.random(4, rng, RuleSet.STANDARD);
		while (m.handsScored() < 3) {
			step(m, bot);
		}
		Match resumed = Match.load(m.save(), new Random(4));
		while (resumed.phase() != Match.Phase.GAME_OVER) {
			step(resumed, bot);
		}
		assertEquals(RuleSet.STANDARD.numberOfHands(), resumed.handsScored());
		assertEquals(m.bidInHand(Seating.YOU, 2), resumed.bidInHand(Seating.YOU, 2));
		assertEquals(m.tricksInHand(Seating.YOU, 0), resumed.tricksInHand(Seating.YOU, 0));
	}

	private static void step(Match m, Bot bot) {
		int s = m.currentSeat();
		if (m.phase() == Match.Phase.BIDDING) {
			m.placeBid(s, bot.chooseBid(m.view(s)));
		} else if (m.phase() == Match.Phase.PLAYING) {
			m.playCard(s, bot.choosePlay(m.view(s)));
		} else {
			m.nextHand();
		}
	}
}
