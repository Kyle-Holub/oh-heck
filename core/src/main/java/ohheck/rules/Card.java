package ohheck.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/* A playing card; one instance per suit and rank, so == compares. */
public final class Card {

	public static final int COUNT = 52;
	private static final int PER_SUIT = Rank.values().length;

	private static final String[] RANK_CODES = { "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A" };
	private static final String SUIT_CODES = "CDHS";
	private static final Suit[] SUITS_BY_CODE = { Suit.CLUBS, Suit.DIAMONDS, Suit.HEARTS, Suit.SPADES };

	private static final Card[][] ALL = new Card[Suit.values().length][PER_SUIT];
	private static final Card[] BY_INDEX = new Card[COUNT];

	static {
		for (Suit s : Suit.values()) {
			for (Rank r : Rank.values()) {
				Card c = new Card(s, r);
				ALL[s.ordinal()][r.ordinal()] = c;
				BY_INDEX[c.index()] = c;
			}
		}
	}

	private final Suit suit;
	private final Rank rank;

	private Card(Suit suit, Rank rank) {
		this.suit = suit;
		this.rank = rank;
	}

	public static Card of(Rank rank, Suit suit) {
		return ALL[suit.ordinal()][rank.ordinal()];
	}

	public static Card ofIndex(int index) {
		return BY_INDEX[index];
	}

	public static Card parse(String code) {
		int suit = SUIT_CODES.indexOf(code.charAt(code.length() - 1));
		String rank = code.substring(0, code.length() - 1);
		for (Rank r : Rank.values()) {
			if (RANK_CODES[r.strength()].equals(rank) && suit >= 0) {
				return Card.of(r, SUITS_BY_CODE[suit]);
			}
		}
		throw new IllegalArgumentException("Not a card: " + code);
	}

	public static List<Card> list(String codes) {
		List<Card> cards = new ArrayList<Card>();
		if (codes.isBlank()) {
			return cards;
		}
		for (String code : codes.trim().split("\\s+")) {
			cards.add(parse(code));
		}
		return cards;
	}

	public String code() {
		return RANK_CODES[rank.strength()] + SUIT_CODES.charAt(Arrays.asList(SUITS_BY_CODE).indexOf(suit));
	}

	public int index() {
		return suit.ordinal() * PER_SUIT + rank.strength();
	}

	public Suit suit() {
		return suit;
	}

	public Rank rank() {
		return rank;
	}

	public boolean is(Suit s) {
		return suit == s;
	}

	@Override
	public String toString() {
		return rank + " of " + suit;
	}
}
