package ohheck.table;

import ohheck.players.Seating;
import ohheck.rules.Match;

/* What making your bid is worth on screen: more sparks, coins and shake the bigger the bid, and the most for winning every trick of a big hand. */
record Payoff(int bid, boolean everyTrick) {

	private static final int BIG_HAND = 5, FEWEST_SPARKS = 45, SPARKS_A_TRICK = 35, SWEEP_SPARKS = 75, TRICKS_A_COIN = 3, MOST_COINS = 4;
	private static final float SHAKE_A_TRICK = 1.4f, MOST_SHAKE = 10, LEAST_FORCE = 0.8f, FORCE_A_TRICK = 0.09f, MOST_FORCE = 1.4f;

	static Payoff of(Match m) {
		int bid = m.bid(Seating.YOU);
		return new Payoff(bid, bid == m.handSize() && bid >= BIG_HAND);
	}

	int sparks() {
		return FEWEST_SPARKS + SPARKS_A_TRICK * Math.max(0, bid - 1) + (everyTrick ? SWEEP_SPARKS : 0);
	}

	float force() {
		return Math.min(MOST_FORCE, LEAST_FORCE + FORCE_A_TRICK * bid);
	}

	float shake() {
		return bid < 2 ? 0 : Math.min(MOST_SHAKE, SHAKE_A_TRICK * bid);
	}

	int coins() {
		return Math.min(MOST_COINS, 1 + bid / TRICKS_A_COIN);
	}
}
