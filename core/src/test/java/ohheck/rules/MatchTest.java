package ohheck.rules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.Test;

import ohheck.players.Bot;
import ohheck.players.Difficulty;

public class MatchTest {

	private final Bot bot = Bot.of(Difficulty.NORMAL, new Random(1));

	@Test
	public void thousandsOfBotGamesFinishAndObeyTheRules() {
		for (long seed = 0; seed < 3000; seed++) {
			playWholeGame(new Random(seed));
		}
	}

	private void playWholeGame(Random rng) {
		Match m = Match.random(4, rng, RuleSet.STANDARD);
		int[] expectedScores = new int[4];
		int expectedDealer = m.dealer();

		for (int hand = 0; hand < 8; hand++) {
			assertEquals(hand, m.handIndex());
			assertEquals(Match.Phase.BIDDING, m.phase());
			assertEquals("deal moves clockwise", expectedDealer, m.dealer());

			Set<Card> seen = new HashSet<Card>();
			for (int s = 0; s < 4; s++) {
				assertEquals(hand + 1, m.hand(s).size());
				seen.addAll(m.hand(s));
				assertFalse(m.hasBid(s));
			}
			assertTrue(seen.add(m.trumpCard()));
			assertEquals(4 * (hand + 1) + 1, seen.size());

			for (int i = 1; i <= 4; i++) {
				int seat = (m.dealer() + i) % 4;
				assertEquals(seat, m.currentSeat());
				int b = bot.chooseBid(m.view(seat));
				assertTrue(m.isLegalBid(b));
				m.placeBid(seat, b);
			}
			assertTrue("dealer can't make bids add up", m.bidsSoFar() != hand + 1);
			assertEquals(Match.Phase.PLAYING, m.phase());
			assertEquals("left of dealer leads", (m.dealer() + 1) % 4, m.currentSeat());

			for (int t = 0; t <= hand; t++) {
				int leader = m.currentSeat();
				List<Card> plays = new ArrayList<Card>();
				int winner = -1;
				for (int i = 0; i < 4; i++) {
					int seat = m.currentSeat();
					assertEquals((leader + i) % 4, seat);
					Card c = bot.choosePlay(m.view(seat));
					assertTrue(m.legalPlays(seat).contains(c));
					plays.add(c);
					winner = m.playCard(seat, c);
					assertEquals(i < 3 ? -1 : winner, winner);
				}
				assertEquals(plays, m.lastTrick());
				assertEquals((leader + m.rules().trickWinner(plays, m.trump())) % 4, winner);
				if (t < hand) {
					assertEquals("winner leads next", winner, m.currentSeat());
				}
			}

			assertEquals(Match.Phase.HAND_OVER, m.phase());
			int totalTricks = 0;
			for (int s = 0; s < 4; s++) {
				totalTricks += m.tricksWon(s);
				assertTrue(m.hand(s).isEmpty());
				int pts = m.rules().score(m.bid(s), m.tricksWon(s));
				assertEquals(pts, m.lastHandPoints(s));
				assertEquals(m.bid(s) == m.tricksWon(s), m.madeBid(s));
				expectedScores[s] += pts;
				assertEquals(expectedScores[s], m.score(s));
			}
			assertEquals(hand + 1, totalTricks);

			m.nextHand();
			expectedDealer = (expectedDealer + 1) % 4;
		}
		assertEquals(Match.Phase.GAME_OVER, m.phase());
		assertFalse(m.leaders().isEmpty());
		for (int s : m.leaders()) {
			for (int o = 0; o < 4; o++) {
				assertTrue(m.score(s) >= m.score(o));
			}
		}
	}

	@Test
	public void sameSeedSameGame() {
		assertEquals(transcript(new Random(5)), transcript(new Random(5)));
	}

	private String transcript(Random rng) {
		Match m = Match.random(4, rng, RuleSet.STANDARD);
		StringBuilder sb = new StringBuilder();
		while (m.phase() != Match.Phase.GAME_OVER) {
			int s = m.currentSeat();
			switch (m.phase()) {
			case BIDDING:
				int b = bot.chooseBid(m.view(s));
				m.placeBid(s, b);
				sb.append(s).append(" bids ").append(b).append('\n');
				break;
			case PLAYING:
				Card c = bot.choosePlay(m.view(s));
				m.playCard(s, c);
				sb.append(s).append(" plays ").append(c).append('\n');
				break;
			default:
				m.nextHand();
			}
		}
		return sb.toString();
	}

	@Test
	public void refusesOutOfTurnBid() {
		Match m = new Match(4, new Random(1), 0, RuleSet.STANDARD);
		try {
			m.placeBid(2, 0);
			fail();
		} catch (IllegalStateException expected) {
		}
		assertEquals(1, m.currentSeat());
	}

	@Test
	public void refusesDealerHook() {
		Match m = new Match(4, new Random(1), 0, RuleSet.STANDARD);
		m.placeBid(1, 1);
		m.placeBid(2, 0);
		m.placeBid(3, 0);
		assertEquals(0, m.forbiddenBid());
		assertFalse(m.isLegalBid(0));
		try {
			m.placeBid(0, 0);
			fail();
		} catch (IllegalArgumentException expected) {
		}
		m.placeBid(0, 1);
		assertEquals(Match.Phase.PLAYING, m.phase());
	}

	@Test
	public void refusesCardNotFollowingSuit() {
		for (long seed = 0; seed < 500; seed++) {
			Match m = new Match(4, new Random(seed), 0, RuleSet.STANDARD);
			bidAll(m);
			m.playCard(1, m.hand(1).get(0));
			m.playCard(2, m.hand(2).get(0));
			m.playCard(3, m.hand(3).get(0));
			m.playCard(0, m.hand(0).get(0));
			m.nextHand();
			bidAll(m);
			int leader = m.currentSeat();
			Card lead = m.hand(leader).get(0);
			m.playCard(leader, lead);
			int next = m.currentSeat();
			List<Card> hand = m.hand(next);
			if ((hand.get(0).suit() == lead.suit()) != (hand.get(1).suit() == lead.suit())) {
				Card offSuit = hand.get(0).suit() == lead.suit() ? hand.get(1) : hand.get(0);
				try {
					m.playCard(next, offSuit);
					fail("allowed " + offSuit + " on a " + lead.suit() + " lead with " + hand);
				} catch (IllegalArgumentException expected) {
				}
				assertEquals(2, m.hand(next).size());
				return;
			}
		}
		fail("no suitable deal found");
	}

	@Test
	public void handSizeAndDealerProgress() {
		Match m = new Match(4, new Random(3), 2, RuleSet.STANDARD);
		assertEquals(1, m.handSize());
		assertEquals(3, m.currentSeat());
		bidAll(m);
		for (int i = 0; i < 4; i++) {
			int s = m.currentSeat();
			m.playCard(s, m.legalPlays(s).get(0));
		}
		m.nextHand();
		assertEquals(2, m.handSize());
		assertEquals(3, m.dealer());
		assertEquals(0, m.currentSeat());
	}

	@Test
	public void handsCanCountDownFromEight() {
		Match m = new Match(4, new Random(3), 2, RuleSet.STANDARD.withOrder(HandOrder.DOWN));
		assertEquals(8, m.handSize());
		for (int s = 0; s < 4; s++) {
			assertEquals(8, m.hand(s).size());
		}
		bidAll(m);
		while (m.phase() == Match.Phase.PLAYING) {
			int s = m.currentSeat();
			m.playCard(s, m.legalPlays(s).get(0));
		}
		m.nextHand();
		assertEquals(7, m.handSize());
		assertEquals(7, m.hand(0).size());
	}

	@Test
	public void theHandOrderIsSaved() {
		Match m = new Match(4, new Random(3), 2, RuleSet.STANDARD.withOrder(HandOrder.DOWN));
		Match back = Match.load(m.save(), new Random(1));
		assertEquals(HandOrder.DOWN, back.rules().order);
		assertEquals(8, back.handSize());
	}

	private void bidAll(Match m) {
		while (m.phase() == Match.Phase.BIDDING) {
			int s = m.currentSeat();
			m.placeBid(s, bot.chooseBid(m.view(s)));
		}
	}

	@Test
	public void onlyTheLastHandIsFinal() {
		Match m = new Match(4, new Random(3), 0, RuleSet.STANDARD);
		for (int hand = 0; hand < RuleSet.STANDARD.numberOfHands(); hand++) {
			assertEquals(hand == RuleSet.STANDARD.numberOfHands() - 1, m.finalHand());
			bidAll(m);
			while (m.phase() == Match.Phase.PLAYING) {
				int s = m.currentSeat();
				m.playCard(s, m.legalPlays(s).get(0));
			}
			m.nextHand();
		}
		assertEquals(Match.Phase.GAME_OVER, m.phase());
	}

	@Test
	public void theSecondHalfStartsAfterTheFirstHalfRoundedUp() {
		Match m = new Match(4, new Random(3), 0, RuleSet.STANDARD);
		int hands = RuleSet.STANDARD.numberOfHands(), firstHalf = (hands + 1) / 2;
		for (int hand = 0; hand < hands; hand++) {
			assertEquals(hand >= firstHalf, m.secondHalf());
			bidAll(m);
			while (m.phase() == Match.Phase.PLAYING) {
				int s = m.currentSeat();
				m.playCard(s, m.legalPlays(s).get(0));
			}
			m.nextHand();
		}
	}

	@Test
	public void placesShareOnATie() {
		Match m = new Match(4, new Random(3), 0, RuleSet.STANDARD);
		m.seats[0].score = 30;
		m.seats[1].score = 50;
		m.seats[2].score = 30;
		m.seats[3].score = 10;
		assertEquals(1, m.placeOf(1));
		assertEquals(2, m.placeOf(0));
		assertEquals(2, m.placeOf(2));
		assertEquals(3, m.placeOf(3));
	}

	@Test
	public void blindBidsAreHiddenUntilAllAreInAndTheDealerHasNoHook() {
		Match m = new Match(4, new Random(1), 0, GameMode.POKER_FACE.rules(null));
		m.placeBid(1, 1);
		m.placeBid(2, 0);
		m.placeBid(3, 0);
		assertEquals("no hook", -1, m.forbiddenBid());
		assertTrue("the dealer may make the bids add up", m.isLegalBid(0));
		assertTrue(m.view(0).isLegalBid(0));
		assertFalse(m.view(0).hasBid(1));
		assertEquals(0, m.view(0).bidsSoFar());
		assertEquals(1, m.view(1).bid(1));
		assertEquals(0, m.bidsSeenBy(0));
		m.placeBid(0, 1);
		assertEquals(Match.Phase.PLAYING, m.phase());
		assertEquals(1, m.view(0).bid(1));
		assertEquals(2, m.bidsSeenBy(0));
	}

	@Test
	public void theDealerPicksEveryTrumpBeforeBidding() {
		RuleSet rules = RuleSet.STANDARD.with(RuleSet.Flag.PICK, true);
		for (long seed = 0; seed < 300; seed++) {
			Match m = Match.random(4, new Random(seed), rules);
			int picks = 0;
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (m.pickingTrump()) {
					picks++;
					assertEquals("no trump while it is being picked", null, m.trump());
					int picker = m.currentSeat();
					assertEquals(m.dealer(), picker);
					assertFalse(m.view(picker).bidding());
					Suit other = m.trumpCard() == null || m.trumpCard().suit() != Suit.HEARTS ? Suit.HEARTS : Suit.CLUBS;
					m.pickTrump(picker, other);
					assertEquals(other, m.trump());
					assertEquals(other, m.view(0).trump());
					assertEquals(Match.Phase.BIDDING, m.phase());
					assertEquals((m.dealer() + 1) % 4, m.currentSeat());
				} else if (m.phase() == Match.Phase.HAND_OVER) {
					m.nextHand();
				} else {
					m.apply(bot.chooseMove(m.view(m.currentSeat())));
				}
			}
			assertEquals("a pick every hand", rules.numberOfHands(), picks);
		}
	}

	@Test
	public void aMadeBidScoresItselfPlusOneAndATiePlaysOnInOneCardHands() {
		RuleSet rules = RuleSet.DUEL.with(RuleSet.Flag.PLUS_ONE, true);
		int suddenDeaths = 0;
		for (long seed = 0; seed < 400; seed++) {
			Match m = Match.random(2, new Random(seed), rules);
			int[] expected = new int[2];
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (m.phase() == Match.Phase.HAND_OVER) {
					for (int s = 0; s < 2; s++) {
						int points = m.madeBid(s) ? m.bid(s) + 1 : 0;
						assertTrue(m.lastHandPoints(s) == points || m.doubledLastHand(s) && m.lastHandPoints(s) == 2 * points);
						expected[s] += m.lastHandPoints(s);
						assertEquals(expected[s], m.score(s));
					}
					m.nextHand();
					if (m.phase() != Match.Phase.GAME_OVER && m.suddenDeath()) {
						suddenDeaths++;
						assertEquals(1, m.handSize());
						assertEquals("only a tie plays on", m.score(0), m.score(1));
					}
					continue;
				}
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
			}
			assertEquals("a game of bid plus one always has one winner", 1, m.leaders().size());
			assertEquals(m.save(), Match.load(m.save(), new Random()).save());
		}
		assertTrue("some games went to sudden death", suddenDeaths > 0);
	}

	@Test
	public void momentumPaysOnEveryThirdBidMadeInARow() {
		int[] streak = new int[2];
		for (long seed = 0; seed < 200; seed++) {
			Match m = Match.random(2, new Random(seed), RuleSet.DUEL);
			streak[0] = 0;
			streak[1] = 0;
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (m.phase() == Match.Phase.HAND_OVER) {
					for (int s = 0; s < 2; s++) {
						streak[s] = m.madeBid(s) ? streak[s] + 1 : 0;
						assertEquals(m.madeBid(s) && streak[s] % 3 == 0, m.doubledLastHand(s));
						assertEquals(streak[s] % 3 == 2, m.onMomentum(s));
					}
					m.nextHand();
					continue;
				}
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
			}
		}
	}

	@Test
	public void aMadeBidOnMomentumIsMarkedDoubled() {
		int doubled = 0;
		for (long seed = 0; seed < 200; seed++) {
			Match m = Match.random(2, new Random(seed), RuleSet.DUEL);
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (m.phase() == Match.Phase.HAND_OVER) {
					for (int s = 0; s < 2; s++) {
						int single = m.rules().score(m.bid(s), m.tricksWon(s));
						assertEquals(m.doubledLastHand(s) ? 2 * single : single, m.lastHandPoints(s));
						doubled += m.doubledLastHand(s) ? 1 : 0;
					}
					m.nextHand();
					continue;
				}
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
			}
		}
		assertTrue("some made bids scored double", doubled > 0);
	}

	@Test
	public void tricksOverABidAreBagsAndEveryTenthCostsTenMissedTricks() {
		int paid = 0;
		for (long seed = 0; seed < 40; seed++) {
			Match m = Match.random(4, new Random(seed), GameMode.MARATHON.rules(null));
			int[] bags = new int[4];
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (m.phase() == Match.Phase.HAND_OVER) {
					for (int s = 0; s < 4; s++) {
						int over = Math.max(0, m.tricksWon(s) - m.bid(s)), penalties = (bags[s] + over) / RuleSet.BAG_LIMIT;
						bags[s] = (bags[s] + over) % RuleSet.BAG_LIMIT;
						int expected = (over > 0 ? 0 : m.rules().score(m.bid(s), m.tricksWon(s))) - penalties * 50;
						assertEquals(expected, m.lastHandPoints(s));
						assertEquals(bags[s], m.bags(s));
						assertEquals(penalties > 0, m.paidForBagsLastHand(s));
						paid += penalties;
					}
					Match reloaded = Match.load(m.save(), new Random());
					for (int s = 0; s < 4; s++) {
						assertEquals(m.bags(s), reloaded.bags(s));
						assertEquals(m.paidForBagsLastHand(s), reloaded.paidForBagsLastHand(s));
					}
					m.nextHand();
					continue;
				}
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
			}
		}
		assertTrue("some players paid for their bags", paid > 0);
	}

	@Test
	public void theHighestMadeBidMaySwapWithTheWidow() {
		RuleSet rules = RuleSet.DUEL.withOrder(HandOrder.UP_AND_DOWN).with(RuleSet.Flag.WIDOW, true);
		int swaps = 0;
		for (long seed = 0; seed < 300; seed++) {
			Match m = Match.random(2, new Random(seed), rules);
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (m.phase() == Match.Phase.HAND_OVER) {
					m.nextHand();
					if (m.swapping()) {
						int seat = m.currentSeat();
						assertEquals(2, m.widow().size());
						assertEquals(m.widow(), m.view(seat).widow());
						assertTrue("the other seat can't see the widow", m.view(1 - seat).widow().isEmpty());
						Card give = m.hand(seat).get(0), take = m.widow().get(1);
						m.swapWidow(seat, give, take);
						assertTrue(m.hand(seat).contains(take) && m.widow().contains(give));
						assertEquals(Match.Phase.BIDDING, m.phase());
						swaps++;
					}
					continue;
				}
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
			}
		}
		assertTrue(swaps > 100);
	}

	@Test
	public void aForgettingViewKeepsEverythingButTheOlderTricks() {
		Match m = Match.random(4, new Random(5), RuleSet.STANDARD);
		Bot[] bots = { Bot.of(Difficulty.NORMAL, new Random(1)), Bot.of(Difficulty.NORMAL, new Random(2)), Bot.of(Difficulty.NORMAL, new Random(3)),
				Bot.of(Difficulty.NORMAL, new Random(4)) };
		while (m.phase() != Match.Phase.PLAYING || m.currentTrick().size() != 1 || m.view(m.currentSeat()).history().size() < 9) {
			if (m.phase() == Match.Phase.HAND_OVER) {
				m.nextHand();
			} else {
				m.apply(bots[m.currentSeat()].chooseMove(m.view(m.currentSeat())));
			}
		}
		TableView v = m.view(m.currentSeat()), forgot = v.forgetting(0), kept = v.forgetting(99);
		assertEquals(v.hand(), forgot.hand());
		assertEquals(v.trick(), forgot.trick());
		assertEquals(v.trump(), forgot.trump());
		assertEquals(v.handSize(), forgot.handSize());
		for (int s = 0; s < 4; s++) {
			assertEquals(v.bid(s), forgot.bid(s));
			assertEquals(v.tricksWon(s), forgot.tricksWon(s));
		}
		assertEquals("only the trick being played is remembered", v.trick().size(), forgot.history().size());
		assertEquals(v.history(), kept.history());
	}

	@Test
	public void theClockRunsUntilTheGameIsOver() {
		Match m = Match.random(4, new Random(5), RuleSet.STANDARD);
		m.timePasses(2.5f);
		assertEquals(2.5f, m.clock(), 0);
		while (m.phase() != Match.Phase.GAME_OVER) {
			if (m.phase() == Match.Phase.HAND_OVER) {
				m.nextHand();
			} else {
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
			}
		}
		m.timePasses(10);
		assertEquals(2.5f, m.clock(), 0);
	}

	@Test
	public void aGameThatGoesUpAndDownIsHalfwayOnceAfterItsBiggestHand() {
		Match m = Match.random(4, new Random(3), new RuleSet(HandOrder.UP_AND_DOWN, 4));
		int halfways = 0;
		while (m.phase() != Match.Phase.GAME_OVER) {
			while (m.phase() == Match.Phase.BIDDING) {
				int s = m.currentSeat();
				for (int b = 0; b <= m.handSize(); b++) {
					if (m.view(s).isLegalBid(b)) {
						m.placeBid(s, b);
						break;
					}
				}
			}
			while (m.phase() == Match.Phase.PLAYING) {
				int s = m.currentSeat();
				m.playCard(s, m.legalPlays(s).get(0));
			}
			if (m.halfwayNext()) {
				halfways++;
				assertEquals(4, m.handSize());
			}
			if (m.phase() == Match.Phase.HAND_OVER) {
				m.nextHand();
			}
		}
		assertEquals(1, halfways);
		assertFalse(Match.random(4, new Random(3), RuleSet.STANDARD).halfwayNext());
	}

	@Test
	public void keepOrRefuseBuildsBothHandsACardAtATime() {
		RuleSet rules = RuleSet.DUEL.withOrder(HandOrder.DOWN).with(RuleSet.Flag.SHORT, false).with(RuleSet.Flag.KEEP, true);
		Match m = new Match(2, new Random(3), 0, rules);
		assertTrue(m.choosing() && m.hand(0).isEmpty() && m.hand(1).isEmpty() && m.trump() != null);
		assertEquals(1, m.currentSeat());
		assertNull("the other's card stays secret", m.view(0).offered());
		for (int i = 0; i < 10; i++) {
			int seat = m.currentSeat();
			Card offered = m.offered();
			assertSame(offered, m.view(seat).offered());
			boolean keep = i % 3 == 0;
			m.apply(new Move.Choose(seat, keep));
			assertEquals(keep, m.hand(seat).contains(offered));
			assertEquals(!keep, m.passed(seat).contains(offered));
			assertEquals(m.passed(seat), m.view(seat).passed());
		}
		assertEquals(Match.Phase.BIDDING, m.phase());
		assertTrue(m.hand(0).size() == 5 && m.hand(1).size() == 5 && m.currentSeat() == 1);
	}
}
