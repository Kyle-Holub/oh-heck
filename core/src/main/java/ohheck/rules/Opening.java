package ohheck.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/*
 * Where a game picks up when it starts from a dealt hand partway through, as a trick shot does: each seat's streak
 * and score (null for none), who picks trump or sees the widow (-1 for nobody), the widow's cards, and whether the
 * hand is a sudden-death one.
 */
public record Opening(int[] streaks, int[] scores, int picker, List<Card> widow, boolean suddenDeath) {

	public static final Opening NONE = new Opening(null, null, -1, List.of(), false);

	public Match start(RuleSet rules, int dealer, List<List<Card>> hands, Card trumpCard) {
		Match m = new Match(hands.size(), new Random(0), rules);
		int size = hands.get(0).size();
		while (m.handIndex < rules.numberOfHands() - 1 && rules.handSize(m.handIndex) != size) {
			m.handIndex++;
		}
		if (suddenDeath) {
			m.handIndex = rules.numberOfHands();
		}
		for (int s = 0; s < hands.size(); s++) {
			m.streaks[s] = streaks == null ? 0 : streaks[s];
			m.scores[s] = scores == null ? 0 : scores[s];
		}
		for (int s = 0; s < hands.size(); s++) {
			m.hands.set(s, new ArrayList<Card>(hands.get(s)));
		}
		m.trumpCard = trumpCard;
		m.dealer = dealer;
		m.phase = Match.Phase.BIDDING;
		m.current = m.next(dealer);
		m.widow.addAll(widow);
		if (picker >= 0 && rules.pickTrump) {
			m.phase = Match.Phase.PICKING_TRUMP;
			m.current = picker;
		} else if (picker >= 0 && !m.widow.isEmpty()) {
			m.phase = Match.Phase.SWAPPING;
			m.current = picker;
		}
		if (m.handSize() != size) {
			throw new IllegalArgumentException("No hand of " + size + " in " + rules.code());
		}
		MatchCodec.check(m);
		return m;
	}
}
