package ohheck.parley;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import ohheck.rules.Card;
import ohheck.rules.Suit;

/*
 * A parley written down, with the order the deck is in, so that leaving and coming back changes no card. Lines, in
 * order: the format, the trump suit, the numbers as Parley lists them, your hand, his, the house's and the deck; a card not
 * yet dealt is a dash. The current format only.
 */
record ParleySave(Suit trump, int[] numbers, List<Card> yours, List<Card> his, List<Card> house, List<Card> deck) {

	private static final String FORMAT = "oh-heck-parley-1", NOT_DEALT = "-";
	private static final int LINES = 7, NUMBERS = 21;

	static ParleySave of(Parley p) {
		return p.snapshot();
	}

	String encode() {
		String counts = Arrays.stream(numbers).mapToObj(Integer::toString).collect(Collectors.joining(" "));
		return String.join("\n", FORMAT, trump.name(), counts, codes(yours), codes(his), codes(house), codes(deck));
	}

	private static String codes(List<Card> cards) {
		return cards.stream().map(c -> c == null ? NOT_DEALT : c.code()).collect(Collectors.joining(" "));
	}

	static ParleySave decode(String saved) {
		String[] lines = saved.split("\n", -1);
		if (lines.length != LINES || !lines[0].equals(FORMAT)) {
			throw new IllegalArgumentException("Not a parley");
		}
		int[] numbers = Arrays.stream(lines[2].split(" ")).mapToInt(Integer::parseInt).toArray();
		if (numbers.length != NUMBERS) {
			throw new IllegalArgumentException("A parley has " + NUMBERS + " numbers, not " + numbers.length);
		}
		return new ParleySave(Suit.valueOf(lines[1]), numbers, hand(lines[3]), hand(lines[4]), hand(lines[5]), cards(lines[6]));
	}

	private static List<Card> hand(String codes) {
		List<Card> cards = cards(codes);
		if (cards.size() != Parley.HAND) {
			throw new IllegalArgumentException("A hand of " + cards.size());
		}
		return cards;
	}

	private static List<Card> cards(String codes) {
		List<Card> cards = new ArrayList<Card>();
		for (String code : codes.isEmpty() ? new String[0] : codes.split(" ")) {
			cards.add(code.equals(NOT_DEALT) ? null : Card.parse(code));
		}
		return cards;
	}
}
