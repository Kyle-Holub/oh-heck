package ohheck.parley;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.Test;

import ohheck.rules.Card;
import ohheck.rules.Suit;

public class ParleyTest {

	private static final int MANY = 300;

	private static Parley fresh(long seed) {
		return new Parley(Suit.SPADES, new Random(seed));
	}

	private static void build(Parley p, Random r) {
		while (p.phase() == Parley.Phase.BUILDING) {
			p.choose(p.builder(), r.nextBoolean());
		}
	}

	private static int anyBid(Parley p, int seat, Random r) {
		int bid = r.nextInt(Parley.ROUNDS);
		while (!p.canBid(seat, bid)) {
			bid = r.nextInt(Parley.ROUNDS);
		}
		return bid;
	}

	private static Trick anyMove(Parley p, Random r) {
		boolean leading = p.phase() == Parley.Phase.LEADING;
		while (true) {
			int card = r.nextInt(Parley.HAND), house = leading ? r.nextInt(Parley.HAND) : p.foughtOver();
			if (!p.canPlay(p.turn(), card, house)) {
				continue;
			}
			if (leading) {
				p.lead(card, house);
				return null;
			}
			return p.answer(card);
		}
	}

	private static void step(Parley p, Random r) {
		switch (p.phase()) {
		case BUILDING -> p.choose(p.builder(), r.nextBoolean());
		case BIDDING -> p.bid(anyBid(p, Parley.YOU, r), anyBid(p, Parley.HIM, r));
		case LEADING, ANSWERING -> anyMove(p, r);
		case ROUND_OVER -> p.nextRound();
		case LEVEL -> p.suddenDeath();
		case OVER -> throw new IllegalStateException();
		}
	}

	@Test
	public void everyBidIsMadeOnceAndSomebodyWins() {
		for (int seed = 0; seed < MANY; seed++) {
			Random r = new Random(seed);
			Parley p = fresh(seed);
			while (p.phase() != Parley.Phase.OVER) {
				step(p, r);
			}
			for (int bid = 0; bid < Parley.ROUNDS; bid++) {
				assertTrue(p.spent(Parley.YOU, bid) && p.spent(Parley.HIM, bid));
			}
			assertNotEquals(Parley.NOBODY, p.winner());
			if (p.made(Parley.YOU) != p.made(Parley.HIM)) {
				assertEquals(p.made(Parley.YOU) > p.made(Parley.HIM) ? Parley.YOU : Parley.HIM, p.winner());
			}
		}
	}

	@Test
	public void aRoundIsThreeTricksOverDifferentCardsAndLeavesOneEach() {
		for (int seed = 0; seed < MANY; seed++) {
			Random r = new Random(seed);
			Parley p = fresh(seed);
			build(p, r);
			p.bid(1, 2);
			Set<Card> seen = new HashSet<Card>();
			int byPlayers = 0;
			for (int i = 0; i < Parley.TRICKS; i++) {
				anyMove(p, r);
				Trick t = anyMove(p, r);
				seen.addAll(List.of(t.house(), t.yours(), t.his()));
				byPlayers += t.taker() == Parley.NOBODY ? 0 : 1;
			}
			assertEquals(3 * Parley.TRICKS, seen.size());
			assertEquals(byPlayers, p.taken(Parley.YOU) + p.taken(Parley.HIM));
			assertEquals(Parley.Phase.ROUND_OVER, p.phase());
			assertEquals(p.taken(Parley.YOU) == 1, p.madeBid(Parley.YOU, 1));
			assertEquals(p.taken(Parley.HIM) == 2, p.madeBid(Parley.HIM, 2));
		}
	}

	@Test
	public void theCardLeftInEachHandCarriesOver() {
		Random r = new Random(5);
		Parley p = fresh(5);
		while (p.phase() != Parley.Phase.ROUND_OVER) {
			step(p, r);
		}
		Card yours = null, his = null, house = null;
		for (int i = 0; i < Parley.HAND; i++) {
			yours = p.holding(Parley.YOU, i) ? p.inHand(Parley.YOU, i) : yours;
			his = p.holding(Parley.HIM, i) ? p.inHand(Parley.HIM, i) : his;
			house = p.houseHas(i) ? p.houseCard(i) : house;
		}
		p.nextRound();
		assertEquals(yours, p.inHand(Parley.YOU, 0));
		assertEquals(his, p.inHand(Parley.HIM, 0));
		assertEquals(house, p.houseCard(0));
		assertEquals(1, p.built());
	}

	@Test
	public void theFirstLeadChangesHandsEachRound() {
		Random r = new Random(9);
		Parley p = fresh(9);
		int before = p.turn();
		for (int round = 2; round <= Parley.ROUNDS; round++) {
			while (p.phase() != Parley.Phase.ROUND_OVER) {
				step(p, r);
			}
			p.nextRound();
			assertEquals(1 - before, p.turn());
			before = p.turn();
		}
	}

	@Test
	public void theWinnerLeadsNextOrWhoeverAnsweredTheHouse() {
		int houseTook = 0;
		for (int seed = 0; seed < MANY; seed++) {
			Random r = new Random(seed);
			Parley p = fresh(seed);
			build(p, r);
			p.bid(0, 0);
			anyMove(p, r);
			Trick t = anyMove(p, r);
			houseTook += t.taker() == Parley.NOBODY ? 1 : 0;
			assertEquals(t.taker() == Parley.NOBODY ? 1 - t.leader() : t.taker(), p.turn());
		}
		assertTrue(houseTook > 0);
	}

	@Test
	public void theBestCardOfTheHousesSuitWinsUnlessTrumped() {
		Suit spades = Suit.SPADES;
		assertTrue(Parley.beats(Card.parse("9H"), Card.parse("8H"), spades));
		assertFalse(Parley.beats(Card.parse("AD"), Card.parse("2H"), spades));
		assertTrue(Parley.beats(Card.parse("2S"), Card.parse("AH"), spades));
		assertFalse(Parley.beats(Card.parse("2S"), Card.parse("3S"), spades));
	}

	@Test
	public void aCardOutOfSuitIsRefusedWhileYouCanFollow() {
		int refused = 0;
		for (int seed = 0; seed < MANY; seed++) {
			Parley p = fresh(seed);
			build(p, new Random(seed));
			p.bid(0, 0);
			for (int i = 0; i < Parley.HAND; i++) {
				if (!p.canPlay(p.turn(), i, 0)) {
					int card = i;
					assertThrows(IllegalArgumentException.class, () -> p.lead(card, 0));
					refused++;
				}
			}
		}
		assertTrue(refused > 0);
	}

	@Test
	public void suddenDeathFollowsTheHousesSuitThenTheValue() {
		int again = 0;
		for (int seed = 0; seed < 40 * MANY; seed++) {
			Random r = new Random(seed);
			Parley p = fresh(seed);
			while (p.phase() != Parley.Phase.LEVEL && p.phase() != Parley.Phase.OVER) {
				step(p, r);
			}
			if (p.phase() == Parley.Phase.OVER) {
				continue;
			}
			List<Card> three = p.suddenDeath();
			boolean youFollow = three.get(1).suit() == three.get(0).suit(), heFollows = three.get(2).suit() == three.get(0).suit();
			int byValue = three.get(1).rank().strength() - three.get(2).rank().strength();
			if (youFollow != heFollows) {
				assertEquals(youFollow ? Parley.YOU : Parley.HIM, p.winner());
			} else if (byValue != 0) {
				assertEquals(byValue > 0 ? Parley.YOU : Parley.HIM, p.winner());
			} else {
				assertEquals(Parley.Phase.LEVEL, p.phase());
				again++;
			}
		}
		assertTrue(again > 0);
	}

	@Test
	public void theOddsToldAreTheCardsThatWouldWin() {
		for (int seed = 0; seed < MANY; seed++) {
			Parley p = fresh(seed);
			p.forceLevel();
			List<Card> three = p.suddenDeath();
			Card house = three.get(0), his = three.get(2);
			int winning = 0;
			for (int i = 0; i < Card.COUNT; i++) {
				Card c = Card.ofIndex(i);
				boolean follows = c.suit() == house.suit(), heFollows = his.suit() == house.suit();
				boolean wins = follows == heFollows ? c.rank().outranks(his.rank()) : follows;
				winning += wins && c != house && c != his ? 1 : 0;
			}
			assertEquals(Card.COUNT - 2, p.cardsLeft());
			assertEquals(winning, p.winningCards());
		}
	}

	@Test
	public void aForcedWinIsYoursWithEverySeal() {
		Parley p = fresh(1);
		p.forceWin();
		assertEquals(Parley.Phase.OVER, p.phase());
		assertEquals(Parley.YOU, p.winner());
		assertEquals(Parley.ROUNDS, p.made(Parley.YOU));
	}

	@Test
	public void aCarelessBotStillPlaysByTheRules() {
		Random r = new Random(8);
		ParleyBot bot = new ParleyBot(0, r);
		for (int seed = 0; seed < MANY; seed++) {
			Parley p = fresh(seed);
			build(p, r);
			int bid = bot.bid(p);
			assertTrue(p.canBid(Parley.HIM, bid));
			p.bid(0, bid);
			if (p.turn() == Parley.YOU) {
				anyMove(p, r);
			}
			ParleyBot.Play play = bot.play(p);
			assertTrue(p.canPlay(Parley.HIM, play.card(), play.houseCard()));
		}
	}

	@Test
	public void aSavedParleyPlaysOnExactlyAsItWas() {
		for (int seed = 0; seed < 60; seed++) {
			Random r = new Random(seed);
			Parley p = fresh(seed);
			while (p.phase() != Parley.Phase.OVER) {
				String saved = p.save();
				Parley back = Parley.load(saved, new Random(1));
				assertEquals(saved, back.save());
				if (p.phase() == Parley.Phase.BUILDING) {
					assertEquals(p.offered(), back.offered());
				}
				step(p, r);
			}
			assertEquals(p.winner(), Parley.load(p.save(), new Random(1)).winner());
		}
	}

	@Test
	public void anythingElseIsNotAParley() {
		assertThrows(IllegalArgumentException.class, () -> Parley.load("", new Random()));
		assertThrows(IllegalArgumentException.class, () -> Parley.load("oh-heck-parley-0\nSPADES", new Random()));
	}

	@Test
	public void theBotOnlyMakesLegalMovesAndSeesNothingOfYourHand() {
		Parley p = fresh(3);
		ParleyBot bot = new ParleyBot(1, new Random(4));
		Random r = new Random(6);
		while (p.phase() != Parley.Phase.OVER) {
			ParleySight sight = ParleySight.of(p);
			for (int i = 0; i < Parley.HAND; i++) {
				assertTrue(sight.yoursPlayed()[i] < 0 || !p.holding(Parley.YOU, i));
			}
			boolean his = p.turn() == Parley.HIM;
			switch (p.phase()) {
			case BUILDING -> p.choose(p.builder(), p.builder() == Parley.HIM ? bot.keeps(p) : r.nextBoolean());
			case BIDDING -> p.bid(anyBid(p, Parley.YOU, r), bot.bid(p));
			case LEADING, ANSWERING -> {
				if (his) {
					ParleyBot.Play play = bot.play(p);
					assertNotNull(play);
					if (p.phase() == Parley.Phase.LEADING) {
						p.lead(play.card(), play.houseCard());
					} else {
						p.answer(play.card());
					}
				} else {
					anyMove(p, r);
				}
			}
			default -> step(p, r);
			}
		}
	}
}
