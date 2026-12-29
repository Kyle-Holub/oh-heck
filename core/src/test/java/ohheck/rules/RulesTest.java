package ohheck.rules;

import static ohheck.rules.TestCards.c;
import static ohheck.rules.TestCards.cards;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.Test;

import ohheck.players.Bot;
import ohheck.players.Difficulty;

public class RulesTest {

	@Test
	public void deckHas52DistinctCards() {
		Deck d = Deck.shuffled(new Random(1), RuleSet.STANDARD);
		Set<Card> seen = new HashSet<Card>();
		while (d.size() > 0) {
			seen.add(d.deal());
		}
		assertEquals(52, seen.size());
	}

	@Test
	public void sameSeedSameDeal() {
		assertEquals(Deck.shuffled(new Random(42), RuleSet.STANDARD).deal(10), Deck.shuffled(new Random(42), RuleSet.STANDARD).deal(10));
	}

	@Test(expected = IllegalStateException.class)
	public void dealingFromEmptyDeckFails() {
		Deck d = new Deck();
		d.deal(53);
	}

	@Test
	public void cardsAreCanonical() {
		assertTrue(Card.of(Rank.ACE, Suit.SPADES) == Card.of(Rank.ACE, Suit.SPADES));
		assertEquals("ACE of SPADES", c("AS").toString());
	}

	@Test
	public void eightHandsOfOneToEightCardsEitherWay() {
		assertEquals(8, RuleSet.STANDARD.numberOfHands());
		for (int i = 0; i < 8; i++) {
			assertEquals(i + 1, HandOrder.UP.handSize(i, 8));
			assertEquals(8 - i, HandOrder.DOWN.handSize(i, 8));
		}
	}

	@Test
	public void highestOfLeadSuitWins() {
		assertEquals(2, RuleSet.STANDARD.trickWinner(cards("5H 9H KH 2H"), Suit.CLUBS));
	}

	@Test
	public void aceIsHigh() {
		assertEquals(1, RuleSet.STANDARD.trickWinner(cards("KH AH"), Suit.CLUBS));
	}

	@Test
	public void offSuitCardNeverWins() {
		assertEquals(0, RuleSet.STANDARD.trickWinner(cards("2H AS AD AC"), Suit.HEARTS));
		assertEquals(0, RuleSet.STANDARD.trickWinner(cards("2H AS AD"), Suit.CLUBS));
	}

	@Test
	public void trumpBeatsLeadSuit() {
		assertEquals(3, RuleSet.STANDARD.trickWinner(cards("AH KH QH 2C"), Suit.CLUBS));
	}

	@Test
	public void higherTrumpBeatsLowerTrump() {
		assertEquals(2, RuleSet.STANDARD.trickWinner(cards("AH 3C 9C 4C"), Suit.CLUBS));
	}

	@Test
	public void trumpLeadIsJustTheLeadSuit() {
		assertEquals(1, RuleSet.STANDARD.trickWinner(cards("5C 7C AH"), Suit.CLUBS));
	}

	@Test
	public void mustFollowSuitWhenAble() {
		List<Card> hand = cards("2H KS 9H 4D");
		assertEquals(cards("2H 9H"), RuleSet.STANDARD.legalPlays(hand, Suit.HEARTS, Suit.SPADES, false));
		assertFalse(RuleSet.STANDARD.isLegalPlay(hand, c("KS"), Suit.HEARTS, Suit.SPADES, false));
	}

	@Test
	public void anyCardWhenVoidInLeadSuit() {
		List<Card> hand = cards("2H KS 4D");
		assertEquals(hand, RuleSet.STANDARD.legalPlays(hand, Suit.CLUBS, Suit.SPADES, false));
	}

	@Test
	public void anyCardWhenLeading() {
		List<Card> hand = cards("2H KS 4D");
		assertEquals(hand, RuleSet.STANDARD.legalPlays(hand, null, Suit.SPADES, false));
	}

	@Test
	public void cardNotInHandIsNeverLegal() {
		assertFalse(RuleSet.STANDARD.isLegalPlay(cards("2H"), c("3H"), null, Suit.SPADES, false));
	}

	@Test
	public void dealerCannotMakeTotalEqualTricks() {
		assertFalse(RuleSet.STANDARD.isLegalBid(2, 5, 3, true));
		assertTrue(RuleSet.STANDARD.isLegalBid(1, 5, 3, true));
		assertTrue(RuleSet.STANDARD.isLegalBid(3, 5, 3, true));
	}

	@Test
	public void nonDealerMayBidAnythingInRange() {
		for (int b = 0; b <= 5; b++) {
			assertTrue(RuleSet.STANDARD.isLegalBid(b, 5, 3, false));
		}
		assertFalse(RuleSet.STANDARD.isLegalBid(6, 5, 0, false));
		assertFalse(RuleSet.STANDARD.isLegalBid(-1, 5, 0, false));
	}

	@Test
	public void dealerUnrestrictedWhenOthersOverbid() {
		assertEquals(-2, RuleSet.STANDARD.forbiddenDealerBid(3, 5));
		for (int b = 0; b <= 3; b++) {
			assertTrue(RuleSet.STANDARD.isLegalBid(b, 3, 5, true));
		}
	}

	@Test
	public void makingBidScoresTenPlusTwoPerTrick() {
		assertEquals(10, RuleSet.STANDARD.score(0, 0));
		assertEquals(16, RuleSet.STANDARD.score(3, 3));
		assertEquals(26, RuleSet.STANDARD.score(8, 8));
	}

	@Test
	public void missingBidLosesFivePerTrickOff() {
		assertEquals(-5, RuleSet.STANDARD.score(2, 3));
		assertEquals(-5, RuleSet.STANDARD.score(2, 1));
		assertEquals(-15, RuleSet.STANDARD.score(0, 3));
	}

	@Test
	public void cardListHelperWorks() {
		assertEquals(Arrays.asList(c("10H"), c("JC")), cards("10H JC"));
	}

	@Test
	public void everyModePlaysToTheEnd() {
		Bot bot = Bot.of(Difficulty.NORMAL, new Random(1));
		for (GameMode mode : GameMode.values()) {
			RuleSet rules = mode.rules(RuleSet.STANDARD.withOrder(HandOrder.DOWN));
			Match m = Match.random(4, new Random(4), rules);
			int hands = 0;
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (m.phase() == Match.Phase.BIDDING) {
					assertEquals(rules.handSize(hands), m.handSize());
					assertEquals(m.handSize() == 13, m.trumpCard() == null);
					m.placeBid(m.currentSeat(), bot.chooseBid(m.view(m.currentSeat())));
				} else if (m.phase() == Match.Phase.PLAYING) {
					m.playCard(m.currentSeat(), bot.choosePlay(m.view(m.currentSeat())));
				} else {
					hands++;
					m.nextHand();
				}
			}
			assertEquals(mode.label, rules.numberOfHands(), hands);
		}
	}

	@Test
	public void theModesDealTheirHands() {
		assertEquals(8, GameMode.CLASSIC.rules(null).numberOfHands());
		RuleSet marathon = GameMode.MARATHON.rules(null);
		assertEquals(25, marathon.numberOfHands());
		assertEquals(1, marathon.handSize(0));
		assertEquals(13, marathon.handSize(12));
		assertEquals(12, marathon.handSize(13));
		assertEquals(1, marathon.handSize(24));
		assertEquals("1 to 13 to 1", marathon.order.label(13));
		assertEquals("8 to 1", HandOrder.DOWN.label(8));
	}

	@Test
	public void bigBidsDoubleWithEachTrick() {
		RuleSet big = GameMode.HIGH_STAKES.rules(null);
		int[] made = { 8, 12, 16, 24, 40, 72 };
		for (int b = 0; b < made.length; b++) {
			assertEquals("bid " + b, made[b], big.score(b, b));
		}
		assertEquals(-5, big.score(2, 3));
		assertEquals(-10, big.score(0, 2));
	}

	@Test
	public void customRulesAreNamedByTheirCode() {
		RuleSet r = new RuleSet(HandOrder.UP_AND_DOWN, 8, RuleSet.Flag.BIG, RuleSet.Flag.BLIND);
		assertEquals(r, RuleSet.parse(r.code()));
		assertEquals(GameMode.CUSTOM, GameMode.of(r));
		assertEquals(GameMode.MARATHON, GameMode.of(RuleSet.parse("UP_AND_DOWN/13/bags")));
		assertEquals(GameMode.CLASSIC, GameMode.of(RuleSet.STANDARD));
		assertEquals(GameMode.POKER_FACE, GameMode.of(RuleSet.parse("UP/8/blind")));
		assertEquals("UP/8/big/blind", RuleSet.STANDARD.with(RuleSet.Flag.BLIND, true).with(RuleSet.Flag.BIG, true).code());
		for (String bad : new String[] { "UP/8/blind/big", "UP/8/big/big", "UP/8/huge", "UP" }) {
			try {
				RuleSet.parse(bad);
				fail(bad);
			} catch (IllegalArgumentException expected) {
			}
		}
	}

	@Test
	public void trumpsMayNotBeLedUntilBroken() {
		RuleSet r = RuleSet.STANDARD.with(RuleSet.Flag.BROKEN, true);
		List<Card> hand = cards("AS KS 2H");
		assertEquals(cards("2H"), r.legalPlays(hand, null, Suit.SPADES, false));
		assertEquals(hand, r.legalPlays(hand, null, Suit.SPADES, true));
		assertEquals(hand, RuleSet.STANDARD.legalPlays(hand, null, Suit.SPADES, false));
		assertEquals(cards("AS KS"), r.legalPlays(cards("AS KS"), null, Suit.SPADES, false));
		assertEquals(cards("2H"), r.legalPlays(hand, Suit.HEARTS, Suit.SPADES, false));
		assertEquals(cards("AS KS 2H"), r.legalPlays(hand, Suit.CLUBS, Suit.SPADES, false));
	}

	@Test
	public void aTrumpOnAnotherSuitBreaksTrumps() {
		assertTrue(RuleSet.breaksTrumps(c("2S"), Suit.HEARTS, Suit.SPADES));
		assertFalse(RuleSet.breaksTrumps(c("2S"), Suit.SPADES, Suit.SPADES));
		assertFalse(RuleSet.breaksTrumps(c("2S"), null, Suit.SPADES));
		assertFalse(RuleSet.breaksTrumps(c("2H"), Suit.CLUBS, Suit.SPADES));
		assertFalse(RuleSet.breaksTrumps(c("2S"), Suit.HEARTS, null));
	}

	@Test
	public void brokenTrumpsHaveACode() {
		RuleSet r = RuleSet.STANDARD.with(RuleSet.Flag.BLIND, true).with(RuleSet.Flag.BROKEN, true);
		assertEquals("UP/8/blind/broken", r.code());
		assertEquals(r, RuleSet.parse(r.code()));
	}

	@Test
	public void withBagsATrickOverTheBidCostsNothingThatHand() {
		RuleSet r = RuleSet.STANDARD.with(RuleSet.Flag.BAGS, true);
		assertEquals(0, r.score(2, 5));
		assertEquals(3, r.bagsFor(2, 5));
		assertEquals(-10, r.score(3, 1));
		assertEquals(0, r.bagsFor(3, 1));
		assertEquals(r.made() + 2 * r.perTrickBid(), r.score(2, 2));
		assertEquals(-15, RuleSet.STANDARD.score(2, 5));
		assertEquals(0, RuleSet.STANDARD.bagsFor(2, 5));
		assertEquals(10 * r.perTrickOff(), r.bagPenalty());
		assertEquals("UP/8/broken/bags", RuleSet.STANDARD.with(RuleSet.Flag.BAGS, true).with(RuleSet.Flag.BROKEN, true).code());
		assertEquals(r, RuleSet.parse(r.code()));
	}

	@Test
	public void bidPlusOneScoresAMadeBidOneMoreThanItselfAndAMissNothing() {
		RuleSet plusOne = RuleSet.STANDARD.with(RuleSet.Flag.PLUS_ONE, true);
		assertEquals(6, plusOne.score(5, 5));
		assertEquals(4, plusOne.score(3, 3));
		assertEquals(1, plusOne.score(0, 0));
		assertEquals(2, plusOne.score(1, 1));
		assertEquals(0, plusOne.score(0, 1));
		assertEquals(0, plusOne.score(5, 4));
		assertEquals(0, plusOne.score(2, 3));
	}
}
