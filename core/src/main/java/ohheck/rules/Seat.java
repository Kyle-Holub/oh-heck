package ohheck.rules;

import java.util.ArrayList;
import java.util.List;

/*
 * One seat in a Match: this hand's cards, bid and tricks, the cards it passed up while building the hand, and the score, streak and bags it carries from hand to hand.
 * The streak counts bids made in a row, 1, 2, then PAID, which scores double with momentum; the bid after that starts
 * the count again from 1. The points and bag penalties are those of the last hand scored.
 */
final class Seat {

	List<Card> hand = new ArrayList<Card>();
	final List<Card> passed = new ArrayList<Card>();
	int bid = Match.NO_BID, tricks;
	int score, streak, bags;
	int lastHandPoints, bagPenalties;

	void deal(List<Card> cards) {
		hand = cards;
		passed.clear();
		bid = Match.NO_BID;
		tricks = 0;
	}

	boolean hasBid() {
		return bid != Match.NO_BID;
	}

	boolean madeBid() {
		return hasBid() && bid == tricks;
	}

	boolean onMomentum(RuleSet rules) {
		return rules.momentum && streak == Match.PAID - 1;
	}

	void scoreHand(RuleSet rules) {
		int points = rules.score(bid, tricks);
		if (madeBid() && onMomentum(rules)) {
			points *= 2;
		}
		int bagsHeld = bags + rules.bagsFor(bid, tricks);
		bagPenalties = bagsHeld / RuleSet.BAG_LIMIT;
		bags = bagsHeld % RuleSet.BAG_LIMIT;
		lastHandPoints = points - bagPenalties * rules.bagPenalty();
		score += lastHandPoints;
		streak = madeBid() ? streak % Match.PAID + 1 : 0;
	}
}
