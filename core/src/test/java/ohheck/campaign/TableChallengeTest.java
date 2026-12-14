package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.util.Random;

import org.junit.Test;

import ohheck.players.Bot;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.rules.Match;

public class TableChallengeTest {

	@Test
	public void eachCountAgreesWithTheScoringHandByHand() {
		for (int seed = 0; seed < 20; seed++) {
			Match m = Match.random(Seating.SEATS, new Random(seed), Chapter.ONE.rules(Stage.SECOND));
			Bot bot = Bot.of(Difficulty.NORMAL, new Random(seed));
			int made = 0, doubled = 0, championSet = 0;
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (m.phase() == Match.Phase.HAND_OVER) {
					m.nextHand();
					continue;
				}
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
				if (m.phase() == Match.Phase.HAND_OVER || m.phase() == Match.Phase.GAME_OVER) {
					made += m.madeBid(Seating.YOU) ? 1 : 0;
					doubled += m.doubledLastHand(Seating.YOU) ? 1 : 0;
					championSet += m.madeBid(Chapter.CHAMPION_SEAT) ? 0 : 1;
				}
			}
			assertEquals(made, TableChallenge.BIDS_MADE.count(m));
			assertEquals(doubled, TableChallenge.DOUBLED_BID.count(m));
			assertEquals(championSet, TableChallenge.CHAMPION_SET.count(m));
			assertEquals(made >= TableChallenge.BIDS_MADE.needed, TableChallenge.BIDS_MADE.met(m));
		}
	}

	@Test
	public void onlyChapterOnesTablesSetChallenges() {
		assertSame(TableChallenge.BIDS_MADE, TableChallenge.on(Chapter.ONE, Door.FIRST));
		assertSame(TableChallenge.CHAMPION_SET, TableChallenge.on(Chapter.ONE, Door.SITTING));
		assertNull(TableChallenge.on(Chapter.ONE, Door.DUEL));
		assertNull(TableChallenge.on(Chapter.TWO, Door.TABLE));
		assertEquals("Set Nathaniel", TableChallenge.CHAMPION_SET.goal(Chapter.ONE));
	}
}
