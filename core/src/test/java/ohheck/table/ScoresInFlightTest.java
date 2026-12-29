package ohheck.table;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.Test;

import ohheck.players.Bot;
import ohheck.players.BotGame;
import ohheck.players.Difficulty;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;

public class ScoresInFlightTest {

	@Test
	public void aScoreRollsUpByItsPointsOnceTheyLand() {
		for (int seat = 0; seat < 4; seat++) {
			assertEquals(5, PointsFlight.shown(20, 15, seat, PointsFlight.landsAt(seat)));
			assertEquals(20, PointsFlight.shown(20, 15, seat, PointsFlight.landsAt(seat) + 1));
			assertEquals("points lost roll down", 25, PointsFlight.shown(20, -5, seat, PointsFlight.landsAt(seat)));
		}
	}

	@Test
	public void theCrownMovesWhenSomeoneNewLeads() {
		Bot bot = Bot.of(Difficulty.NORMAL, new Random(1));
		int moved = 0, stayed = 0;
		for (long seed = 0; seed < 20; seed++) {
			Match m = Match.random(4, new Random(seed), RuleSet.STANDARD);
			List<Integer> before = List.of();
			while (BotGame.playHand(m, bot)) {
				boolean someoneNew = !before.containsAll(m.leaders());
				assertEquals(someoneNew, LeaderCrown.moves(m));
				moved += someoneNew ? 1 : 0;
				stayed += someoneNew ? 0 : 1;
				before = List.copyOf(m.leaders());
			}
		}
		assertTrue(moved > 0 && stayed > 0);
	}
}
