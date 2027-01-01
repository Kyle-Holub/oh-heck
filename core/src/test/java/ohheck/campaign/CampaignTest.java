package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import org.junit.Test;

import ohheck.players.Bot;
import ohheck.players.BotGame;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;

public class CampaignTest {

	@Test
	public void everyChaptersDoorsWaitForTheGameBefore() {
		Campaign c = new Campaign();
		c.winThrough(Chapter.ONE, Stage.DUEL);
		assertTrue(c.ready(Chapter.TWO, Door.FIRST));
		assertFalse(c.ready(Chapter.TWO, Door.SECOND) || c.puzzleOpen(Chapter.TWO, 0));
		c.place(Chapter.TWO, Stage.TABLE, 4);
		assertTrue(c.ready(Chapter.TWO, Door.SECOND) && c.puzzleOpen(Chapter.TWO, 0));
		c.place(Chapter.TWO, Stage.SECOND, 1);
		c.place(Chapter.TWO, Stage.FINAL, 1);
		assertFalse("six seals leave the showdown shut", c.ready(Chapter.TWO, Door.DUEL));
		c.meet(TableChallenge.BIG_BID);
		c.meet(TableChallenge.CLEAN_SWEEP);
		c.meet(TableChallenge.OUTBID);
		c.solve(TrickShots.of(Chapter.TWO).get(0).id);
		c.parley(Chapter.TWO, 2, true);
		assertTrue(c.ready(Chapter.TWO, Door.DUEL));
		c.win(Chapter.TWO, Stage.DUEL);
		assertTrue(c.cleared(Chapter.TWO));
	}

	@Test
	public void chapterOnesDoorsWaitForAnyFinishAtTheTableBefore() {
		Campaign c = new Campaign();
		assertTrue(c.ready(Chapter.ONE, Door.FIRST));
		assertFalse(c.ready(Chapter.ONE, Door.SECOND) || c.puzzleOpen(Chapter.ONE, 0));
		c.place(Chapter.ONE, Stage.TABLE, 4);
		assertTrue("last place still opens the next door", c.ready(Chapter.ONE, Door.SECOND));
		assertTrue(c.puzzleOpen(Chapter.ONE, 0));
		assertFalse(c.ready(Chapter.ONE, Door.SITTING));
		c.place(Chapter.ONE, Stage.SECOND, 3);
		assertTrue(c.ready(Chapter.ONE, Door.PARLEY));
		assertFalse(c.ready(Chapter.ONE, Door.SITTING));
	}

	@Test
	public void flourishesOpenTwoAfterEachOfTheFirstTwoTables() {
		Campaign c = new Campaign();
		c.place(Chapter.ONE, Stage.TABLE, 4);
		assertTrue(c.puzzleOpen(Chapter.ONE, 0) && c.puzzleOpen(Chapter.ONE, 1));
		assertFalse(c.puzzleOpen(Chapter.ONE, 2) || c.puzzleOpen(Chapter.ONE, 3));
		c.place(Chapter.ONE, Stage.SECOND, 4);
		assertTrue("all four are open before the final table", c.puzzleOpen(Chapter.ONE, 2) && c.puzzleOpen(Chapter.ONE, 3));
		assertFalse(c.ready(Chapter.ONE, Door.SITTING));
	}

	@Test
	public void threeWinsAloneLeaveTheShowdownShut() {
		Campaign c = new Campaign();
		c.place(Chapter.ONE, Stage.TABLE, 1);
		c.place(Chapter.ONE, Stage.SECOND, 1);
		c.place(Chapter.ONE, Stage.FINAL, 1);
		assertEquals(9, c.seals(Chapter.ONE));
		assertFalse(c.ready(Chapter.ONE, Door.DUEL));
		c.parley(Chapter.ONE, 3, true);
		assertEquals(12, c.seals(Chapter.ONE));
		assertTrue(c.ready(Chapter.ONE, Door.DUEL));
	}

	@Test
	public void theShowdownWaitsForTheFinalTableHoweverManySeals() {
		Campaign c = new Campaign();
		c.place(Chapter.ONE, Stage.TABLE, 1);
		c.place(Chapter.ONE, Stage.SECOND, 1);
		for (TrickShot shot : TrickShots.of(Chapter.ONE)) {
			c.solve(shot.id);
		}
		c.parley(Chapter.ONE, 2, true);
		assertEquals(12, c.seals(Chapter.ONE));
		assertFalse(c.ready(Chapter.ONE, Door.DUEL));
		c.place(Chapter.ONE, Stage.FINAL, 4);
		assertTrue("the final table alone ends the sitting", c.ready(Chapter.ONE, Door.DUEL));
	}

	@Test
	public void aChapterIsCompleteWithEverySealAndItsChampionBeaten() {
		Campaign c = new Campaign();
		for (Stage s : new Stage[] { Stage.TABLE, Stage.SECOND, Stage.FINAL }) {
			c.place(Chapter.ONE, s, 1);
			c.meet(TableChallenge.at(Chapter.ONE, s));
		}
		for (TrickShot shot : TrickShots.of(Chapter.ONE)) {
			c.solve(shot.id);
		}
		c.parley(Chapter.ONE, Campaign.PARLEY_SEALS, true);
		assertEquals(Campaign.maxSeals(Chapter.ONE), c.seals(Chapter.ONE));
		assertFalse("the showdown is still to win", c.complete(Chapter.ONE));
		c.win(Chapter.ONE, Stage.DUEL);
		assertTrue(c.complete(Chapter.ONE));
		c.winThrough(Chapter.TWO, Stage.DUEL);
		assertFalse("won, but short of seals", c.complete(Chapter.TWO));
	}

	@Test
	public void aChallengeMetOrAPuzzleSolvedCountsOnce() {
		Campaign c = new Campaign();
		c.place(Chapter.ONE, Stage.TABLE, 2);
		c.place(Chapter.ONE, Stage.SECOND, 2);
		c.place(Chapter.ONE, Stage.FINAL, 3);
		c.place(Chapter.ONE, Stage.TRIO, 1);
		c.meet(TableChallenge.DOUBLED_BID);
		c.meet(TableChallenge.DOUBLED_BID);
		c.place(Chapter.ONE, Stage.FINAL, 4);
		assertEquals("a replay keeps the best finish", 6, c.seals(Chapter.ONE));
		c.meet(TableChallenge.ONLY_ONE);
		c.solve(TrickShots.of(Chapter.ONE).get(1).id);
		c.solve(TrickShots.of(Chapter.ONE).get(1).id);
		c.meet(TableChallenge.BIDS_MADE);
		assertFalse(c.ready(Chapter.ONE, Door.DUEL));
		c.solve(TrickShots.of(Chapter.ONE).get(2).id);
		c.parley(Chapter.ONE, 2, true);
		assertTrue(c.ready(Chapter.ONE, Door.DUEL));
	}

	@Test
	public void placesGiveSealsByTheScorecard() {
		assertEquals(3, Campaign.placeSeals(1, 4));
		assertEquals(2, Campaign.placeSeals(2, 4));
		assertEquals(1, Campaign.placeSeals(3, 4));
		assertEquals(0, Campaign.placeSeals(4, 4));
		assertEquals(3, Campaign.placeSeals(1, 3));
		assertEquals(0, Campaign.placeSeals(3, 3));
		assertEquals(0, Campaign.placeSeals(0, 4));
	}

	@Test
	public void theGauntletWaitsForEveryChapter() {
		Campaign c = new Campaign();
		for (Chapter chapter : Chapter.values()) {
			assertFalse(c.allCleared());
			c.winThrough(chapter, Stage.DUEL);
		}
		assertTrue(c.allCleared());
	}

	@Test
	public void theFinalTableSeatsTheChampionUnderMomentum() {
		assertTrue(Chapter.ONE.seating(Stage.FINAL).at(2) == Chapter.ONE.champion());
		assertTrue(Chapter.ONE.rules(Stage.FINAL).momentum);
		assertFalse(Chapter.ONE.rules(Stage.TABLE).momentum);
	}

	@Test
	public void eachChapterOpensWhenTheOneBeforeIsCleared() {
		Campaign c = new Campaign();
		for (Chapter ch : Chapter.values()) {
			assertTrue(ch.name(), c.open(ch));
			if (ch.next() != null) {
				assertFalse(ch.next().name(), c.open(ch.next()));
			}
			c.winThrough(ch, Stage.DUEL);
		}
	}

	@Test
	public void theMapShowsOnlyTheNextLockedChapter() {
		Campaign c = new Campaign();
		assertTrue(c.onMap(Chapter.TWO));
		assertFalse(c.onMap(Chapter.THREE));
		c.winThrough(Chapter.ONE, Stage.DUEL);
		assertTrue(c.onMap(Chapter.THREE));
		assertFalse(c.onMap(Chapter.FOUR));
	}

	@Test
	public void progressReadsBackWhatItWrites() {
		Campaign c = new Campaign();
		c.win(Chapter.ONE, Stage.FINAL);
		c.place(Chapter.ONE, Stage.TRIO, 2);
		c.meet(TableChallenge.BIDS_MADE);
		c.solve("make-the-ace");
		c.solve("duck-twice");
		Campaign back = Campaign.decode(c.encode());
		assertEquals(c.encode(), back.encode());
		assertTrue(back.won(Chapter.ONE, Stage.FINAL) && !back.cleared(Chapter.ONE));
		assertEquals(2, back.best(Chapter.ONE, Stage.TRIO));
		assertTrue(back.solved("duck-twice"));
		assertTrue(back.met(TableChallenge.BIDS_MADE) && !back.met(TableChallenge.DOUBLED_BID));
	}

	@Test
	public void unreadableProgressStartsAfresh() {
		assertEquals(new Campaign().encode(), Campaign.decode("nonsense\ntables=ZERO").encode());
	}

	@Test
	public void badgesAreSavedWithTheProgress() {
		Campaign c = new Campaign();
		assertTrue(c.earn(Badge.CLEAN_SWEEP));
		assertFalse(c.earn(Badge.CLEAN_SWEEP));
		assertTrue(Campaign.decode(c.encode()).has(Badge.CLEAN_SWEEP));
		assertFalse(Campaign.decode(c.encode()).has(Badge.MARATHONER));
	}

	@Test
	public void laterChaptersCountSealsAsChapterOneDoes() {
		Campaign c = new Campaign();
		assertEquals(3 * Campaign.PLACE_SEALS + 3 + Campaign.PARLEY_SEALS + TrickShots.of(Chapter.TWO).size(), Campaign.maxSeals(Chapter.TWO));
		c.place(Chapter.TWO, Stage.TABLE, 2);
		assertEquals(2, c.seals(Chapter.TWO));
		c.meet(TableChallenge.BIG_BID);
		assertEquals(3, c.seals(Chapter.TWO));
		assertTrue(c.sealWon(Chapter.TWO, 3) && !c.sealWon(Chapter.TWO, 2));
		String shot = TrickShots.of(Chapter.TWO).get(0).id;
		c.solve(shot);
		c.solve(shot);
		assertEquals(4, c.seals(Chapter.TWO));
		assertTrue(c.sealWon(Chapter.TWO, c.firstPuzzleSeal(Chapter.TWO)));
		assertEquals(0, c.seals(Chapter.THREE));
	}

	@Test
	public void chapterOneLightsThreeSealsATableThenItsChallengeThenThePuzzles() {
		Campaign c = new Campaign();
		assertEquals(20, Campaign.maxSeals(Chapter.ONE));
		assertEquals(8, c.firstSeal(Chapter.ONE, Door.PARLEY));
		assertEquals(12, c.firstSeal(Chapter.ONE, Door.SITTING));
		assertEquals(4, Campaign.slots(Chapter.ONE, Door.SITTING));
		assertEquals(0, Campaign.slots(Chapter.ONE, Door.DUEL));
		c.place(Chapter.ONE, Stage.TABLE, 2);
		c.meet(TableChallenge.BIDS_MADE);
		assertTrue(c.sealWon(Chapter.ONE, 1) && !c.sealWon(Chapter.ONE, 2) && c.sealWon(Chapter.ONE, 3));
		c.solve(TrickShots.of(Chapter.ONE).get(3).id);
		assertTrue(c.sealWon(Chapter.ONE, 19) && !c.sealWon(Chapter.ONE, 16));
		assertEquals(4, c.seals(Chapter.ONE));
	}

	@Test
	public void aChaptersLookWaitsForItsShowdown() {
		Campaign c = new Campaign();
		for (Cosmetic.Part part : Cosmetic.Part.values()) {
			assertTrue(Cosmetic.CLASSIC.owned(part, c));
			assertFalse(Cosmetic.MIDNIGHT.owned(part, c));
		}
		c.winThrough(Chapter.ONE, Stage.DUEL);
		c.winThrough(Chapter.TWO, Stage.FINAL);
		assertEquals(13, c.seals(Chapter.TWO));
		assertFalse(Cosmetic.MIDNIGHT.owned(Cosmetic.Part.FELT, c));
		c.win(Chapter.TWO, Stage.DUEL);
		assertTrue(Cosmetic.MIDNIGHT.owned(Cosmetic.Part.FELT, c));
		assertFalse(Cosmetic.MIDNIGHT.owned(Cosmetic.Part.BACK, c));
		assertFalse(Cosmetic.AMETHYST.owned(Cosmetic.Part.FELT, c));
	}

	@Test
	public void chapterOnesLookComesAtTwelveSixteenAndTwentySeals() {
		Campaign c = new Campaign();
		c.winThrough(Chapter.ONE, Stage.DUEL);
		assertEquals(13, c.seals(Chapter.ONE));
		assertTrue(Cosmetic.EMERALD.owned(Cosmetic.Part.FELT, c));
		assertFalse(Cosmetic.EMERALD.owned(Cosmetic.Part.BACK, c));
		for (Door d : Door.IN_ORDER) {
			if (TableChallenge.on(Chapter.ONE, d) != null) {
				c.meet(TableChallenge.on(Chapter.ONE, d));
			}
		}
		assertTrue(Cosmetic.EMERALD.owned(Cosmetic.Part.BACK, c));
		assertFalse(Cosmetic.EMERALD.owned(Cosmetic.Part.FACES, c));
		for (TrickShot s : TrickShots.of(Chapter.ONE)) {
			c.solve(s.id);
		}
		assertTrue(Cosmetic.EMERALD.owned(Cosmetic.Part.FACES, c));
	}

	@Test
	public void lastPlaceLeavesTheFinalTableAndYouGoOnlyAlone() {
		Match m = Match.random(4, new Random(2), RuleSet.STANDARD);
		Bot bot = Bot.of(Difficulty.NORMAL, new Random(1));
		BotGame.finish(m, bot);
		int out = FinalThree.leaving(m);
		for (int s = 0; s < 4; s++) {
			assertTrue(m.score(out) <= m.score(s));
			assertFalse(s != 0 && out == 0 && m.score(s) == m.score(0));
		}
		int rival = FinalThree.lowestRival(m);
		assertTrue(rival != Seating.YOU);
		for (int s = 1; s < 4; s++) {
			assertTrue(m.score(rival) <= m.score(s));
		}
		Seating four = Chapter.ONE.seating(Stage.FINAL), three = FinalThree.staying(four, 2);
		assertEquals(Seating.TRIO_SEATS, three.players());
		assertFalse(three.seats(Chapter.ONE.champion()));
		assertEquals(four.at(1), three.at(1));
		assertEquals(four.at(3), three.at(2));
	}

	@Test
	public void featsCountOnlyGamesSeenWhole() {
		Match m = Match.random(2, new Random(4), RuleSet.DUEL);
		Feats seen = new Feats(), late = new Feats();
		seen.startGame();
		late.startGame();
		Bot bot = Bot.of(Difficulty.HARD, new Random(1));
		boolean missed = false;
		while (m.phase() != Match.Phase.GAME_OVER) {
			if (m.phase() == Match.Phase.HAND_OVER) {
				seen.handEnded(m);
				if (m.handIndex() > 0) {
					late.handEnded(m);
				}
				missed |= !m.madeBid(0);
				m.nextHand();
			} else {
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
			}
		}
		assertEquals(!missed, seen.gameEnded(m).contains(Badge.CLEAN_SWEEP));
		assertFalse(late.gameEnded(m).contains(Badge.CLEAN_SWEEP));
		assertEquals(m.leaders().equals(List.of(0)), seen.gameEnded(m).contains(Badge.FIRST_DUEL));
	}

	@Test
	public void theBestParleyCountsAndOneWonOpensTheFinalTable() {
		Campaign c = new Campaign();
		c.place(Chapter.ONE, Stage.TABLE, 4);
		assertFalse(c.ready(Chapter.ONE, Door.PARLEY));
		c.place(Chapter.ONE, Stage.SECOND, 4);
		assertTrue(c.ready(Chapter.ONE, Door.PARLEY));
		c.parley(Chapter.ONE, 3, false);
		assertEquals(3, c.seals(Chapter.ONE));
		assertFalse("three seals from a parley lost still leave it to win", c.ready(Chapter.ONE, Door.SITTING));
		c.parley(Chapter.ONE, 1, true);
		assertEquals("a worse parley takes nothing back", 3, c.seals(Chapter.ONE));
		assertTrue(c.ready(Chapter.ONE, Door.SITTING));
		Campaign back = Campaign.decode(c.encode());
		assertEquals(3, back.bestParley(Chapter.ONE));
		assertTrue(back.wonParley(Chapter.ONE));
	}

	@Test
	public void progressSavedBeforeTheParleyKeepsItsPlaces() {
		Campaign c = new Campaign();
		c.winThrough(Chapter.ONE, Stage.DUEL);
		String before = c.encode().lines().filter(line -> !line.startsWith("parley")).collect(Collectors.joining("\n"));
		Campaign back = Campaign.decode(before);
		assertTrue(back.cleared(Chapter.ONE) && back.open(Chapter.TWO));
		assertEquals(9, back.seals(Chapter.ONE));
		assertFalse(back.wonParley(Chapter.ONE));
	}

	@Test
	public void aDoorAlreadyGoneThroughIsNotLockedAgain() {
		Campaign c = new Campaign();
		for (Stage s : List.of(Stage.TABLE, Stage.SECOND, Stage.FINAL)) {
			c.place(Chapter.TWO, s, 1);
		}
		c.win(Chapter.ONE, Stage.DUEL);
		c.win(Chapter.TWO, Stage.DUEL);
		assertTrue(c.ready(Chapter.TWO, Door.SITTING) && c.ready(Chapter.TWO, Door.DUEL));
		assertFalse(c.wonParley(Chapter.TWO) || c.enoughSeals(Chapter.TWO));
	}

	@Test
	public void everyChapterHasAParleyAndAsksForTwelveOfTwentySeals() {
		for (Chapter c : Chapter.values()) {
			assertEquals(20, Campaign.maxSeals(c));
			assertEquals(12, c.showdownSeals);
		}
	}

	@Test
	public void aSealFromTheOldFinalTablesDareIsKept() {
		Campaign c = new Campaign();
		c.meet(TableChallenge.ONLY_ONE);
		assertTrue(Campaign.decode(c.encode().replace("ONLY_ONE", "CHAMPION_SET")).met(TableChallenge.ONLY_ONE));
	}

	@Test
	public void championsBringTheirDecksToTheFinalTable() {
		assertEquals(Cosmetic.CLASSIC, Cosmetic.at(Chapter.TWO, Stage.SECOND));
		assertEquals(Cosmetic.UPPERCLASS, Cosmetic.at(Chapter.THREE, Stage.TABLE));
		for (Chapter c : Chapter.values()) {
			for (Stage s : List.of(Stage.FINAL, Stage.TRIO, Stage.DUEL)) {
				assertEquals(Cosmetic.of(c), Cosmetic.at(c, s));
			}
		}
	}

	@Test
	public void theUpperclassLookComesWithChapterThree() {
		Campaign c = new Campaign();
		c.winThrough(Chapter.ONE, Stage.DUEL);
		assertFalse(Cosmetic.UPPERCLASS.owned(Cosmetic.Part.FACES, c));
		assertEquals("Reach Chapter III", Cosmetic.UPPERCLASS.needs(Cosmetic.Part.FACES));
		c.winThrough(Chapter.TWO, Stage.DUEL);
		assertTrue(Cosmetic.UPPERCLASS.owned(Cosmetic.Part.FACES, c));
	}
}
