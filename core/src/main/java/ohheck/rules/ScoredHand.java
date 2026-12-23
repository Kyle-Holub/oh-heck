package ohheck.rules;

/* How a finished hand went: what each seat bid, took and scored. */
record ScoredHand(int[] bids, int[] tricks, int[] points) {

	int highestMadeBid(int dealer) {
		int players = bids.length, highest = Match.NO_SEAT;
		for (int place = 1; place <= players; place++) {
			int seat = (dealer + place) % players;
			boolean made = bids[seat] == tricks[seat];
			if (made && (highest == Match.NO_SEAT || bids[seat] > bids[highest])) {
				highest = seat;
			}
		}
		return highest;
	}
}
