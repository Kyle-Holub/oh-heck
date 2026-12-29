package ohheck.campaign;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ohheck.campaign.TrickShot.Goal;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Opening;
import ohheck.rules.RuleSet;

/* Every trick shot and Flourish, in the order they are met; TrickShotsTest checks each has a line that works. */
public final class TrickShots {

	private TrickShots() {
	}

	private static final Opening NONE = Opening.NONE;

	private static Opening streaks(int... streaks) {
		return new Opening(streaks, null, null, Match.NO_SEAT, List.of(), false);
	}

	private static Opening youPick() {
		return new Opening(null, new int[] { 21, 14, 17, 12 }, null, Seating.YOU, List.of(), false);
	}

	private static Opening widow(String cards) {
		return new Opening(null, null, null, Seating.YOU, Card.list(cards), false);
	}

	private static Opening bags(int... bags) {
		return new Opening(null, new int[] { 41, 38, 44, 35 }, bags, Match.NO_SEAT, List.of(), false);
	}

	private static Opening suddenDeath(int... scores) {
		return new Opening(null, scores, null, Match.NO_SEAT, List.of(), true);
	}

	public static final List<TrickShot> ALL = Collections.unmodifiableList(Arrays.asList(
			new TrickShot("keep-streak", "Keep the streak", Chapter.ONE, Goal.MAKE_IT)
					.dealt("7D", 3, new int[] { 2, 2, 1, 1 }, streaks(2, 0, 0, 0), "9S 6S 8D 5D", "JD 2S KH 4D", "3S JH 3D 6D", "6C 7S 10D 2D")
					.teaching("You've made your last two bids, so make this one and it scores double."),
			new TrickShot("count-trumps", "Count trumps", Chapter.ONE, Goal.CHOOSE_THE_BID)
					.dealt("JC", 0, new int[] { -1, 1, 2, 1 }, NONE, "6H 6D 9C 4C", "4D 9H 6C QS", "7S AC 7H KC", "QD KS 4S 5C")
					.teaching("Count a trick for each trump and ace you hold, and bid that."),
			new TrickShot("draw-trumps", "Draw trumps", Chapter.ONE, Goal.SET_THEM).against(2)
					.dealt("JS", 3, new int[] { 1, 0, 1, 1 }, streaks(0, 0, 2, 0), "4C JH 3S KD", "AD 4D 9C 2H", "8S 5D 5C JD", "3H QS 6D 4S")
					.teaching("Nathaniel has made two bids running, so his next made bid scores double. He bid 1 on his only trump. Set him."),
			new TrickShot("last-to-bid", "Last to bid", Chapter.ONE, Goal.CHOOSE_THE_BID)
					.dealt("KH", 0, new int[] { -1, 1, 1, 0 }, NONE, "8H JH 6D JS", "KD JC 4C JD", "9D 4H 8C 9C", "8S 6C 4D KS")
					.teaching("You deal, so you bid last, and your bid can't make the bids add up to the tricks. Pick the best bid allowed."),
			new TrickShot("name-trump", "Name the trump", Chapter.TWO, Goal.NAME_THE_TRUMP)
					.dealt("4D", 0, new int[] { 3, 2, 1, 2 }, youPick(), "6D AC 4C 10S 10D", "2C 7D QS 4H QC", "5D QH 9S 6C 6H", "7C JS 8H 8C KS")
					.teaching("You deal, so you name the trump suit. Pick the one that makes your bid of 3."),
			new TrickShot("greeds-price", "Greed's price", Chapter.TWO, Goal.SET_THEM).against(2)
					.dealt("8D", 3, new int[] { 2, 2, 1, 0 }, NONE, "2D AH 9C QD", "KS 4S JD 4D", "KC 7S KH 2C", "3S 3C 10H 5H")
					.teaching("Phillip bid high again. Keep him from taking a single trick."),
			new TrickShot("big-call", "The big call", Chapter.TWO, Goal.CHOOSE_THE_BID)
					.dealt("9D", 0, new int[] { -1, 1, 1, 1 }, NONE, "10C KC 2D 10H 8H", "KD 6H 5S 3H 4H", "6C JC 5D 4C 8S", "7H 2C 6S 5H AS")
					.teaching("Each trick you bid doubles the bonus, so bid as high as you can still make."),
			new TrickShot("dealers-choice", "Dealer's choice", Chapter.TWO, Goal.NAME_THE_TRUMP)
					.dealt("4S", 0, new int[] { -1, 1, 1, 2 }, youPick(), "8S JS 5H KC", "QC 10H 2C JD", "2H 6H 7H 9S", "QS 4C AC KD")
					.teaching("You name the trump and choose your bid. Pick a suit and a bid your hand can make."),
			new TrickShot("behind-curtain", "Behind the curtain", Chapter.THREE, Goal.CHOOSE_THE_BID)
					.dealt("6D", 0, new int[] { -1, 1, 0, 1 }, NONE, "8S JS 6C QD", "JH 2D KC AC", "QC KH QH 6H", "10D 3H 3C 9C")
					.teaching("No one sees the other bids, so bid on your own cards alone."),
			new TrickShot("break-trumps", "Break the trumps", Chapter.THREE, Goal.SET_THEM).against(2)
					.dealt("2C", 3, new int[] { 2, 0, 1, 0 }, NONE, "4S AC KC KS", "4D 10H 3C 4H", "7D AH 6S 9D", "3H 2H QH 4C")
					.teaching("You can't lead a trump until one is played on another suit. Set Mortimer anyway."),
			new TrickShot("sudden-death", "Sudden death", Chapter.THREE, Goal.SUDDEN_DEATH)
					.dealt("AS", 1, new int[] { -1, 1, 0, 1 }, suddenDeath(7, 5, 7, 4), "QC", "3D", "5C", "8H")
					.teaching("You're tied for first, so you play on with one card each. Only a made bid scores."),
			new TrickShot("blind-zero", "Hold the queen", Chapter.THREE, Goal.MAKE_IT)
					.dealt("3S", 3, new int[] { 1, 1, 2, 1 }, NONE, "4D QH 9H 7D", "JH QS 2H JC", "6D 3C JD AS", "6C 8S 10H 3H")
					.teaching("You bid 1. Your queen of hearts can win it, but not while someone out of hearts can still trump her."),
			new TrickShot("widows-gift", "The widow's gift", Chapter.FOUR, Goal.MEND_THE_HAND)
					.dealt("8S", 1, new int[] { 2, 2, 0, 1 }, widow("AS 8D"), "4D 9D 5S KH", "8H QS AH JD", "2H QD 5D 10H", "6H 2C 6D 9S")
					.teaching("You made the highest bid last hand, so swap a card with the widow, then make your 2."),
			new TrickShot("long-count", "The long count", Chapter.FOUR, Goal.MAKE_IT)
					.dealt("QS", 2, new int[] { 2, 1, 1, 3 }, NONE, "9D 5D 8D JS 9S JC", "4D 4C 5C AC JH 2S", "2D KS 6D QD 6H 4H", "8H 4S 3H 2H 7S AS")
					.teaching("Six cards each, and Wilfred holds his trumps back. Count the trumps played to know what's left."),
			new TrickShot("the-hook", "The hook", Chapter.FOUR, Goal.SET_THEM).against(2)
					.dealt("JH", 0, new int[] { -1, 1, 1, 2 }, NONE, "KS KD 6D 4D", "5C 2D 7C 8H", "7H 3C 3S 9D", "AH JD JS 10C")
					.teaching("You bid last and can't bid 0. Pick the bid that leaves Wilfred set."),
			new TrickShot("over-the-line", "Over the line", Chapter.FOUR, Goal.MAKE_IT)
					.dealt("7S", 3, new int[] { 1, 2, 2, 1 }, bags(9, 4, 6, 2), "4H 7D 2D JC JS", "7H AS 4C 9S AH", "5D 9C 9D KS 10S",
							"8D 6H QC 5C 7C")
					.teaching("You have " + (RuleSet.BAG_LIMIT - 1) + " bags, so one more costs " + RuleSet.STANDARD.bagPenalty()
							+ ". Take your one trick and no more.")));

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
