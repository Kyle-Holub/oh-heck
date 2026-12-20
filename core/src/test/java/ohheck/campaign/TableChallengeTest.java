package ohheck.campaign;

import static org.junit.Assert.assertEquals;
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
	public void laterChaptersCountsAgreeWithEachHandAsPlayed() {
		for (int seed = 0; seed < 12; seed++) {
			int[] two = tally(Chapter.TWO, Stage.TABLE, seed), sweep = tally(Chapter.TWO, Stage.SECOND, seed), three = tally(Chapter.THREE, Stage.TABLE, seed);
			assertEquals(two[0], two[1]);
			assertEquals(sweep[0], sweep[1]);
			assertEquals(three[0], three[1]);
		}
	}

	@Test
	public void theWidowAndTheBellCountWhatTheTableSaw() {
		for (int seed = 0; seed < 4; seed++) {
			Match m = Match.random(Seating.SEATS, new Random(seed), Chapter.FOUR.rules(Stage.SECOND));
			Bot bot = Bot.of(Difficulty.NORMAL, new Random(seed));
			int widows = 0, swapsSeen = -1, atBell = Integer.MIN_VALUE, bestAtBell = Integer.MIN_VALUE;
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (m.halfwayNext()) {
					atBell = m.score(Seating.YOU);
					bestAtBell = Math.max(Math.max(m.score(1), m.score(2)), m.score(3));
				}
				if (m.phase() == Match.Phase.HAND_OVER) {
					m.nextHand();
					continue;
				}
				if (m.swapping() && swapsSeen < m.handIndex()) {
					swapsSeen = m.handIndex();
					widows += m.currentSeat() == Seating.YOU ? 1 : 0;
				}
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
			}
			assertEquals(widows, TableChallenge.WIDOWS.count(m));
			assertEquals(atBell >= bestAtBell ? 1 : 0, TableChallenge.BELL_LEAD.count(m));
		}
	}

	private static int[] tally(Chapter c, Stage s, int seed) {
		TableChallenge t = TableChallenge.at(c, s);
		Match m = Match.random(Seating.SEATS, new Random(seed), c.rules(s));
		Bot bot = Bot.of(Difficulty.NORMAL, new Random(seed));
		int counted = 0;
		while (m.phase() != Match.Phase.GAME_OVER) {
			if (m.phase() == Match.Phase.HAND_OVER) {
				m.nextHand();
				continue;
			}
			m.apply(bot.chooseMove(m.view(m.currentSeat())));
			if (m.phase() == Match.Phase.HAND_OVER || m.phase() == Match.Phase.GAME_OVER) {
				counted += counts(t, m) ? 1 : 0;
			}
		}
		return new int[] { counted, t.count(m) };
	}

	private static boolean counts(TableChallenge t, Match m) {
		int bid = m.bid(Seating.YOU);
		boolean made = m.madeBid(Seating.YOU);
		return switch (t) {
		case BIG_BID -> made && bid >= 4;
		case CLEAN_SWEEP -> made && m.handSize() >= 3 && bid == m.handSize();
		case ZERO_BIDS -> made && bid == 0;
		default -> throw new IllegalArgumentException(t.name());
		};
	}

	@Test
	public void runsAndFinishesCountMadeBidsInOrder() {
		Match m = Match.random(Seating.SEATS, new Random(3), Chapter.THREE.rules(Stage.FINAL));
		Bot bot = Bot.of(Difficulty.NORMAL, new Random(3));
		StringBuilder made = new StringBuilder();
		while (m.phase() != Match.Phase.GAME_OVER) {
			if (m.phase() == Match.Phase.HAND_OVER) {
				m.nextHand();
				continue;
			}
			m.apply(bot.chooseMove(m.view(m.currentSeat())));
			if (m.phase() == Match.Phase.HAND_OVER || m.phase() == Match.Phase.GAME_OVER) {
				made.append(m.madeBid(Seating.YOU) ? 'y' : 'n');
			}
		}
		String run = made.toString();
		int best = 0;
		for (String part : run.split("n")) {
			best = Math.max(best, part.length());
		}
		assertEquals(best, TableChallenge.IN_A_ROW.count(m));
		String last = run.substring(m.rules().numberOfHands() - 3, m.rules().numberOfHands());
		assertEquals(last.equals("yyy") ? 3 : 0, TableChallenge.STRONG_FINISH.count(m));
	}

	@Test
	public void everyTableBeforeTheShowdownSetsAChallenge() {
		for (Chapter c : Chapter.values()) {
			for (Door d : c.doors()) {
				assertEquals(c.name() + " " + d, d != Door.DUEL, TableChallenge.on(c, d) != null);
			}
		}
		assertSame(TableChallenge.BIDS_MADE, TableChallenge.on(Chapter.ONE, Door.FIRST));
		assertSame(TableChallenge.STRONG_FINISH, TableChallenge.on(Chapter.THREE, Door.SITTING));
		assertEquals("Set Nathaniel", TableChallenge.CHAMPION_SET.goal(Chapter.ONE));
		assertEquals("Outbid Phillip", TableChallenge.OUTBID.goal(Chapter.TWO));
		assertEquals("Make the 13-card bid", TableChallenge.SUMMIT.goal(Chapter.FOUR));
		assertEquals("Win the widow twice", TableChallenge.WIDOWS.goal(Chapter.FOUR));
	}
}
