package ohheck.records;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import ohheck.players.Seating;
import ohheck.rules.RuleSet;

public class StatsTest {

	@Test
	public void handsCountForWhereTheyArePlayedAndForAll() {
		Stats s = new Stats();
		s.startGame();
		s.countHand(0, true, 1, 1, RuleSet.STANDARD.score(1, 1));
		s.countHand(1, true, 0, 0, RuleSet.STANDARD.score(0, 0));
		s.countHand(2, true, 2, 3, RuleSet.STANDARD.score(2, 3));
		s.countHand(3, true, 3, 1, RuleSet.STANDARD.score(3, 1));
		for (Stats.Kind which : new Stats.Kind[] { Stats.Kind.CAMPAIGN, Stats.Kind.ALL }) {
			Stats.Totals t = s.totals(which);
			assertEquals(4, t.hands);
			assertEquals(2, t.made);
			assertEquals(1, t.zeroBids);
			assertEquals(1, t.zeroMade);
			assertEquals(1, t.over);
			assertEquals(1, t.under);
			assertEquals(5, t.tricks);
			assertEquals(Math.max(RuleSet.STANDARD.score(1, 1), RuleSet.STANDARD.score(0, 0)), t.bestHand);
			assertEquals(Math.min(Math.min(RuleSet.STANDARD.score(1, 1), RuleSet.STANDARD.score(0, 0)), Math.min(RuleSet.STANDARD.score(2, 3), RuleSet.STANDARD.score(3, 1))),
					t.worstHand);
		}
		assertEquals(0, s.totals(Stats.Kind.CUSTOM).hands);
	}

	@Test
	public void aResumedHandIsNotCountedTwice() {
		Stats s = new Stats();
		s.startGame();
		assertTrue(s.countHand(0, false, 1, 1, RuleSet.STANDARD.score(1, 1)));
		Stats back = Stats.decode(s.encode());
		assertFalse(back.countHand(0, false, 1, 1, RuleSet.STANDARD.score(1, 1)));
		assertEquals(1, back.totals(Stats.Kind.ALL).hands);
		assertTrue(back.countHand(1, false, 0, 0, RuleSet.STANDARD.score(0, 0)));
	}

	@Test
	public void gamesWinsStreaksAndNemesis() {
		Stats s = new Stats();
		int[][] games = { { 50, 40, 30, 20 }, { 60, 10, 10, 60 }, { 20, 30, 10, 40 }, { 70, 0, 0, 0 } };
		for (int[] g : games) {
			s.startGame();
			for (int h = 0; h < 8; h++) {
				s.countHand(h, false, 1, 1, RuleSet.STANDARD.score(1, 1));
			}
			assertTrue(s.countGame(false, g, 8, Seating.of(4, 6, 9)));
			assertFalse(s.countGame(false, g, 8, Seating.of(4, 6, 9)));
		}
		Stats.Totals t = s.totals(Stats.Kind.ALL);
		assertEquals(4, t.games);
		assertEquals(3, t.wins);
		assertEquals(1, t.streak);
		assertEquals(2, t.bestStreak);
		assertEquals((1 + 1 + 3 + 1) / 4.0, t.averagePlace(), 1e-9);
		assertEquals(RuleSet.STANDARD.score(1, 1), t.pointsPerHand(), 1e-9);
		assertEquals(4, t.perfect);
		assertEquals(4, t.nemesis());
		assertEquals(4, Stats.decode(s.encode()).totals(Stats.Kind.ALL).nemesis());
	}

	@Test
	public void aMissedBidSpoilsAPerfectGame() {
		Stats s = new Stats();
		s.startGame();
		for (int h = 0; h < 8; h++) {
			s.countHand(h, false, 1, h == 4 ? 0 : 1, RuleSet.STANDARD.score(1, h == 4 ? 0 : 1));
		}
		s.countGame(false, new int[] { 80, 0, 0, 0 }, 8, Seating.of(0, 1, 2));
		assertEquals(0, s.totals(Stats.Kind.ALL).perfect);
	}

	@Test
	public void unreadableStatsStartAfresh() {
		assertEquals(0, Stats.decode("nonsense").totals(Stats.Kind.ALL).games);
		assertEquals(0, Stats.decode("").totals(Stats.Kind.ALL).hands);
		assertEquals("an older format is set aside", 0, Stats.decode("game.handsCounted=0\nall.games=7\n").totals(Stats.Kind.ALL).games);
	}

	@Test
	public void savedByNameAndReadBack() {
		Stats s = new Stats();
		s.startGame();
		s.countHand(0, true, 2, 2, RuleSet.STANDARD.score(2, 2));
		s.countGame(true, new int[] { 10, 30, 0, 0 }, 1, Seating.of(9, 4, 1));
		String saved = s.encode();
		assertTrue(saved.startsWith("stats.format=2\n"));
		assertTrue(saved.contains("campaign.games=1"));
		assertTrue(saved.contains("custom.games=0"));
		assertTrue(saved.contains("all.beatenBy.9=1"));
		Stats back = Stats.decode(saved);
		assertEquals(1, back.totals(Stats.Kind.CAMPAIGN).made);
		assertEquals(9, back.totals(Stats.Kind.ALL).nemesis());
		assertEquals(saved, back.encode());
		assertEquals(1, Stats.decode(saved + "all.someday=5\n").totals(Stats.Kind.ALL).games);
	}

	@Test
	public void everyStatisticIsSavedAndReadBack() throws Exception {
		java.util.List<String> saved = Stats.fieldNames();
		for (java.lang.reflect.Field f : Stats.Totals.class.getDeclaredFields()) {
			if (f.getType() == int.class || f.getType() == long.class) {
				assertTrue(f.getName() + " isn't saved", saved.contains(f.getName()));
			}
		}
		Stats s = new Stats();
		long n = 1;
		for (java.lang.reflect.Field f : Stats.Totals.class.getDeclaredFields()) {
			f.setAccessible(true);
			if (f.getType() == int.class) {
				f.setInt(s.totals(Stats.Kind.CAMPAIGN), (int) n++);
			} else if (f.getType() == long.class) {
				f.setLong(s.totals(Stats.Kind.CAMPAIGN), n++);
			}
		}
		Stats back = Stats.decode(s.encode());
		for (java.lang.reflect.Field f : Stats.Totals.class.getDeclaredFields()) {
			if (f.getType() == int.class || f.getType() == long.class) {
				assertEquals(f.getName(), f.get(s.totals(Stats.Kind.CAMPAIGN)), f.get(back.totals(Stats.Kind.CAMPAIGN)));
			}
		}
	}
}
