package ohheck.campaign;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ohheck.campaign.TrickShot.Goal;
import ohheck.players.Seating;
import ohheck.rules.Match;

/* Every trick shot, in the order they are met; TrickShotsTest checks each has a line that works. */
public final class TrickShots {

	private TrickShots() {
	}

	private static final Match.Opening NONE = Match.Opening.NONE;

	private static Match.Opening streaks(int... streaks) {
		return new Match.Opening(streaks, null, -1, List.of(), false);
	}

	private static Match.Opening youPick() {
		return new Match.Opening(null, null, Seating.YOU, List.of(), false);
	}

	private static Match.Opening widow(String cards) {
		return new Match.Opening(null, null, Seating.YOU, TrickShot.cards(cards), false);
	}

	private static Match.Opening suddenDeath(int... scores) {
		return new Match.Opening(null, scores, -1, List.of(), true);
	}

	public static final List<TrickShot> ALL = Collections.unmodifiableList(Arrays.asList(
			new TrickShot("count-trumps", "Count his trumps", Chapter.ONE, Goal.CHOOSE_THE_BID, -1, "JC", 0, new int[] { -1, 1, 2, 1 },
					NONE, "Nathaniel bids one trick for each trump and ace he holds.", "A trump counter's bid is his trump count.",
					"6H 6D 9C 4C", "4D 9H 6C QS", "7S AC 7H KC", "QD KS 4S 5C"),
			new TrickShot("keep-streak", "Keep the streak", Chapter.ONE, Goal.MAKE_IT, -1, "7D", 3, new int[] { 2, 2, 1, 1 },
					streaks(2, 0, 0, 0), "Two bids made running: make this one and it scores double.", "On a streak, play it safe.",
					"9S 6S 8D 5D", "JD 2S KH 4D", "3S JH 3D 6D", "6C 7S 10D 2D"),
			new TrickShot("draw-trumps", "Draw his trumps", Chapter.ONE, Goal.SET_THEM, 2, "JS", 3, new int[] { 1, 0, 1, 1 },
					streaks(0, 0, 2, 0), "Nathaniel is on a streak and counted his trump. Take it away.",
					"Lead trumps to take his tricks away.", "4C JH 3S KD", "AD 4D 9C 2H", "8S 5D 5C JD", "3H QS 6D 4S"),
			new TrickShot("name-trump", "Name the trump", Chapter.TWO, Goal.NAME_THE_TRUMP, -1, "4D", 3, new int[] { 3, 2, 1, 2 },
					youPick(), "You made the top bid last hand, so you name the trump.", "Pick the trump that fits your hand.",
					"6D AC 4C 10S 10D", "2C 7D QS 4H QC", "5D QH 9S 6C 6H", "7C JS 8H 8C KS"),
			new TrickShot("greeds-price", "Greed's price", Chapter.TWO, Goal.SET_THEM, 2, "8D", 3, new int[] { 2, 2, 1, 0 }, NONE,
					"Phillip took the higher bid again. Starve him of tricks.", "Starve a greedy bid.", "2D AH 9C QD", "KS 4S JD 4D",
					"KC 7S KH 2C", "3S 3C 10H 5H"),
			new TrickShot("big-call", "The big call", Chapter.TWO, Goal.CHOOSE_THE_BID, -1, "9D", 0, new int[] { -1, 1, 1, 1 }, NONE,
					"With big bids, a bold bid you can make is worth far more.", "With big bids, bid what you can make.",
					"10C KC 2D 10H 8H", "KD 6H 5S 3H 4H", "6C JC 5D 4C 8S", "7H 2C 6S 5H AS"),
			new TrickShot("behind-curtain", "Behind the curtain", Chapter.THREE, Goal.CHOOSE_THE_BID, -1, "KC", 0,
					new int[] { -1, 1, 1, 1 }, NONE, "Bids are blind: yours must stand on your own cards.", "Blind, bid on your own cards.",
					"4H 2S 8S KH", "5H JD QH AS", "5C 4S 6C 8H", "AC QD AD 7D"),
			new TrickShot("break-trumps", "Break the trumps", Chapter.THREE, Goal.SET_THEM, 2, "2C", 3, new int[] { 2, 0, 1, 0 }, NONE,
					"Your top trumps can't be led until trumps are broken.", "Until trumps break, lead your other suits.",
					"4S AC KC KS", "4D 10H 3C 4H", "7D AH 6S 9D", "3H 2H QH 4C"),
			new TrickShot("sudden-death", "Sudden death", Chapter.THREE, Goal.SUDDEN_DEATH, -1, "AS", 1, new int[] { -1, 1, 0, 1 },
					suddenDeath(7, 5, 7, 4), "A tie for first: one card each, and only a made bid counts.",
					"One card: bid what it's worth.", "QC", "3D", "5C", "8H"),
			new TrickShot("widows-gift", "The widow's gift", Chapter.FOUR, Goal.MEND_THE_HAND, -1, "8S", 1, new int[] { 2, 2, 0, 1 },
					widow("AS 8D"), "You made the top bid last hand: swap a card with the widow.",
					"The widow mends the card that sinks you.", "4D 9D 5S KH", "8H QS AH JD", "2H QD 5D 10H", "6H 2C 6D 9S"),
			new TrickShot("long-count", "The long count", Chapter.FOUR, Goal.MAKE_IT, -1, "QS", 2, new int[] { 2, 1, 1, 3 }, NONE,
					"Six cards each, and Wilfred keeps his trumps back. Count them out.", "Count the trumps out.",
					"9D 5D 8D JS 9S JC", "4D 4C 5C AC JH 2S", "2D KS 6D QD 6H 4H", "8H 4S 3H 2H 7S AS"),
			new TrickShot("the-hook", "The hook", Chapter.FOUR, Goal.SET_THEM, 2, "JH", 0, new int[] { -1, 1, 1, 2 }, NONE,
					"You deal and bid last: the bids can't add up to the tricks.", "Bid last to leave him set.", "KS KD 6D 4D",
					"5C 2D 7C 8H", "7H 3C 3S 9D", "AH JD JS 10C")));

	public static List<TrickShot> of(Chapter c) {
		List<TrickShot> mine = new ArrayList<TrickShot>();
		for (TrickShot s : ALL) {
			if (s.chapter == c) {
				mine.add(s);
			}
		}
		return mine;
	}
}
