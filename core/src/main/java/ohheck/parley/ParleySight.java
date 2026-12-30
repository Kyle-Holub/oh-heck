package ohheck.parley;

import ohheck.rules.Card;
import ohheck.rules.Suit;

/*
 * What the other player at a parley may fairly know: his own hand as far as it is built, the house's cards, the cards you have
 * played, the suits you have shown you are out of, and both sides' bids. Never a card still in your hand. Cards are
 * numbers (Card.index), -1 where unknown.
 */
record ParleySight(int trump, int[] his, int[] yoursPlayed, int[] house, int hisLeft, int yoursLeft, int houseLeft, int hisBidsLeft, int yourBidsLeft,
		int hisBid, int yourBid, int hisTricks, int yourTricks, boolean heLeads, int houseCard, int ledCard, int voids) {

	static ParleySight of(Parley p) {
		int[] his = new int[Parley.HAND], played = new int[Parley.HAND], house = new int[Parley.HAND];
		for (int i = 0; i < Parley.HAND; i++) {
			his[i] = number(p.hands[Parley.HIM][i]);
			played[i] = (p.left[Parley.YOU] >> i & 1) == 0 ? number(p.hands[Parley.YOU][i]) : -1;
			house[i] = number(p.house[i]);
		}
		boolean hisTurn = p.turn == Parley.HIM;
		int led = p.ledCard < 0 ? -1 : number(p.hands[1 - p.turn][p.ledCard]);
		return new ParleySight(p.trump.ordinal(), his, played, house, p.left[Parley.HIM], p.left[Parley.YOU], p.houseLeft, p.bidsLeft[Parley.HIM],
				p.bidsLeft[Parley.YOU], p.bids[Parley.HIM], p.bids[Parley.YOU], p.taken[Parley.HIM], p.taken[Parley.YOU], hisTurn == (p.ledCard < 0),
				p.houseCard, led, p.voids);
	}

	private static int number(Card c) {
		return c == null ? -1 : c.index();
	}

	static int suit(int card) {
		return card / (Card.COUNT / Suit.values().length);
	}

	static int strength(int card) {
		return card % (Card.COUNT / Suit.values().length);
	}
}
