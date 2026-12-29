package ohheck.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/*
 * Where a game picks up when it starts from a dealt hand partway through, as a trick shot does: each seat's streak,
 * score and bags (null for none), who picks trump or sees the widow (NO_SEAT for nobody), the widow's cards, and
 * whether the hand is a sudden-death one.
 */
public record Opening(int[] streaks, int[] scores, int[] bags, int picker, List<Card> widow, boolean suddenDeath) {

	public static final Opening NONE = new Opening(null, null, null, Match.NO_SEAT, List.of(), false);

	public Match start(RuleSet rules, int dealer, List<List<Card>> hands, Card trumpCard) {
		Match m = new Match(hands.size(), new Random(0), rules);
		int size = hands.get(0).size();
		m.handIndex = suddenDeath ? rules.numberOfHands() : handOfSize(rules, size);
		for (int s = 0; s < hands.size(); s++) {
			Seat seat = m.seats[s];
			seat.deal(new ArrayList<Card>(hands.get(s)));
			seat.streak = streaks == null ? 0 : streaks[s];
			seat.score = scores == null ? 0 : scores[s];
			seat.bags = bags == null ? 0 : bags[s];
		}
		m.trumpCard = trumpCard;
		m.dealer = dealer;
		m.widow.addAll(widow);
		m.phase = firstPhase(rules);
		m.current = m.phase == Match.Phase.BIDDING ? m.next(dealer) : picker;
		if (m.handSize() != size) {
			throw new IllegalArgumentException("No hand of " + size + " in " + rules.code());
		}
		MatchCodec.check(m);
		return m;
	}

	private static int handOfSize(RuleSet rules, int size) {
		int hand = 0;
		while (hand < rules.numberOfHands() - 1 && rules.handSize(hand) != size) {
			hand++;
		}
		return hand;
	}

	private Match.Phase firstPhase(RuleSet rules) {
		if (picker != Match.NO_SEAT && rules.pickTrump) {
			return Match.Phase.PICKING_TRUMP;
		}
		if (picker != Match.NO_SEAT && !widow.isEmpty()) {
			return Match.Phase.SWAPPING;
		}
		return Match.Phase.BIDDING;
	}
}
