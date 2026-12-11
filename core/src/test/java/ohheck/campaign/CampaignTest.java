package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.Test;

import ohheck.players.Bot;
import ohheck.players.Difficulty;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;

public class CampaignTest {

	@Test
	public void eachStageWaitsForTheOneBefore() {
		Campaign c = new Campaign();
		assertTrue(c.open(Chapter.ONE, Stage.TABLE));
		assertFalse(c.open(Chapter.ONE, Stage.FINAL));
		assertFalse(c.shotsOpen(Chapter.ONE));
		c.win(Chapter.ONE, Stage.TABLE);
		assertTrue(c.open(Chapter.ONE, Stage.FINAL) && c.shotsOpen(Chapter.ONE));
		assertFalse(c.open(Chapter.ONE, Stage.DUEL));
		c.win(Chapter.ONE, Stage.FINAL);
		assertTrue(c.open(Chapter.ONE, Stage.DUEL));
		assertFalse(c.cleared(Chapter.ONE));
		c.win(Chapter.ONE, Stage.DUEL);
		assertTrue(c.cleared(Chapter.ONE));
	}

	@Test
	public void theGauntletWaitsForEveryChapter() {
		Campaign c = new Campaign();
		for (Chapter chapter : Chapter.values()) {
			assertFalse(c.allCleared());
			for (Stage s : Stage.values()) {
				c.win(chapter, s);
			}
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
			c.win(ch, Stage.DUEL);
		}
	}

	@Test
	public void theMapShowsOnlyTheNextLockedChapter() {
		Campaign c = new Campaign();
		assertTrue(c.onMap(Chapter.TWO));
		assertFalse(c.onMap(Chapter.THREE));
		c.win(Chapter.ONE, Stage.DUEL);
		assertTrue(c.onMap(Chapter.THREE));
		assertFalse(c.onMap(Chapter.FOUR));
	}

	@Test
	public void progressReadsBackWhatItWrites() {
		Campaign c = new Campaign();
		c.win(Chapter.ONE, Stage.FINAL);
		c.solve("make-the-ace");
		c.solve("duck-twice");
		Campaign back = Campaign.decode(c.encode());
		assertEquals(c.encode(), back.encode());
		assertTrue(back.won(Chapter.ONE, Stage.FINAL) && !back.cleared(Chapter.ONE));
		assertTrue(back.solved("duck-twice"));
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
	public void sealsCountEachStageAndShotOnce() {
		Campaign c = new Campaign();
		assertEquals(0, c.seals(Chapter.ONE));
		c.win(Chapter.ONE, Stage.TABLE);
		c.win(Chapter.ONE, Stage.TABLE);
		assertEquals(1, c.seals(Chapter.ONE));
		String shot = TrickShots.of(Chapter.ONE).get(0).id;
		c.solve(shot);
		c.solve(shot);
		assertEquals(2, c.seals(Chapter.ONE));
		c.win(Chapter.ONE, Stage.DUEL);
		assertEquals(4, c.seals(Chapter.ONE));
		for (TrickShot s : TrickShots.of(Chapter.ONE)) {
			c.solve(s.id);
		}
		assertEquals(6, c.seals(Chapter.ONE));
		assertEquals(0, c.seals(Chapter.TWO));
	}

	@Test
	public void aChaptersLookComesAPartAtATimeWithItsSeals() {
		Campaign c = new Campaign();
		for (Cosmetic.Part part : Cosmetic.Part.values()) {
			assertTrue(Cosmetic.CLASSIC.owned(part, c));
			assertFalse(Cosmetic.EMERALD.owned(part, c));
		}
		c.win(Chapter.ONE, Stage.TABLE);
		c.solve(TrickShots.of(Chapter.ONE).get(0).id);
		c.win(Chapter.ONE, Stage.FINAL);
		assertFalse(Cosmetic.EMERALD.owned(Cosmetic.Part.FELT, c));
		c.win(Chapter.ONE, Stage.DUEL);
		assertTrue(Cosmetic.EMERALD.owned(Cosmetic.Part.FELT, c));
		assertTrue(Cosmetic.EMERALD.owned(Cosmetic.Part.BACK, c));
		assertFalse(Cosmetic.EMERALD.owned(Cosmetic.Part.FACES, c));
		c.solve(TrickShots.of(Chapter.ONE).get(1).id);
		assertFalse(Cosmetic.EMERALD.owned(Cosmetic.Part.FACES, c));
		c.solve(TrickShots.of(Chapter.ONE).get(2).id);
		assertTrue(Cosmetic.EMERALD.owned(Cosmetic.Part.FACES, c));
		assertFalse(Cosmetic.AMETHYST.owned(Cosmetic.Part.FELT, c));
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
}
