package ohheck.parley;

/*
 * Plays out a round of a parley to its end with every card known, for ParleyBot to weigh its guesses with. Side 0 is you and
 * side 1 is him; values are from your side, so he wants them low. A round is worth its bids made, a higher one more, and
 * what the bids and cards left over are worth in the rounds to come (ParleyOdds).
 */
final class ParleySearch {

	private static final int[] WORTH = { 1, 2, 3, 4 };
	private static final int ROUNDS_OF_PLAY = 200, LOW = 5, HIGH = 9;
	private static final double FAR = 99;

	final int[][] hands = new int[2][Parley.HAND];
	final int[] house = new int[Parley.HAND];
	private final int trump, yourBidsLeft, hisBidsLeft;
	private int yourBid, hisBid;

	ParleySearch(ParleySight s) {
		trump = s.trump();
		yourBidsLeft = s.yourBidsLeft();
		hisBidsLeft = s.hisBidsLeft();
	}

	record Table(int yours, int his, int house, int yourTricks, int hisTricks) {
		int left(int side) {
			return side == 0 ? yours : his;
		}

		Table without(int side, int card) {
			return side == 0 ? new Table(yours ^ 1 << card, his, house, yourTricks, hisTricks) : new Table(yours, his ^ 1 << card, house, yourTricks, hisTricks);
		}

		Table fighting(int houseCard) {
			return new Table(yours, his, house ^ 1 << houseCard, yourTricks, hisTricks);
		}

		Table taken(int side) {
			return new Table(yours, his, house, yourTricks + (side == 0 ? 1 : 0), hisTricks + (side == 1 ? 1 : 0));
		}
	}

	static final Table FRESH = new Table(Parley.ALL, Parley.ALL, Parley.ALL, 0, 0);

	void bids(int yours, int his) {
		yourBid = yours;
		hisBid = his;
	}

	boolean beats(int card, int best) {
		int suit = ParleySight.suit(card);
		return suit == ParleySight.suit(best) ? card > best : suit == trump;
	}

	boolean mayPlay(int side, int left, int card, int houseCard) {
		if ((left >> card & 1) == 0) {
			return false;
		}
		int asked = ParleySight.suit(houseCard);
		if (ParleySight.suit(hands[side][card]) == asked) {
			return true;
		}
		for (int i = 0; i < Parley.HAND; i++) {
			if ((left >> i & 1) == 1 && ParleySight.suit(hands[side][i]) == asked) {
				return false;
			}
		}
		return true;
	}

	record Fight(int side, int houseCard, int led) {
	}

	private static final class Choice {
		final int side;
		double low, high, best;

		Choice(int side, double low, double high) {
			this.side = side;
			this.low = low;
			this.high = high;
			best = side == 1 ? FAR : -FAR;
		}

		void hear(double value) {
			if (side == 1) {
				best = Math.min(best, value);
				high = Math.min(high, best);
			} else {
				best = Math.max(best, value);
				low = Math.max(low, best);
			}
		}

		boolean settled() {
			return high <= low;
		}
	}

	double lead(Table t, int side) {
		return lead(t, new Choice(side, -FAR, FAR));
	}

	private double lead(Table t, Choice c) {
		if (Integer.bitCount(t.yours) == 1 && Integer.bitCount(t.his) == 1) {
			return ending(t);
		}
		for (int j = 0; j < Parley.HAND && !c.settled(); j++) {
			if ((t.house >> j & 1) == 1) {
				leadTo(t, j, c);
			}
		}
		return c.best;
	}

	private void leadTo(Table t, int j, Choice c) {
		for (int i = 0; i < Parley.HAND && !c.settled(); i++) {
			if (mayPlay(c.side, t.left(c.side), i, house[j])) {
				Fight fight = new Fight(1 - c.side, house[j], hands[c.side][i]);
				c.hear(answer(t.without(c.side, i).fighting(j), fight, new Choice(fight.side, c.low, c.high)));
			}
		}
	}

	double answered(Table t, Fight f) {
		return answer(t, f, new Choice(f.side, -FAR, FAR));
	}

	private double answer(Table t, Fight f, Choice c) {
		for (int i = 0; i < Parley.HAND && !c.settled(); i++) {
			if (mayPlay(f.side, t.left(f.side), i, f.houseCard)) {
				c.hear(settled(t, f, i, c));
			}
		}
		return c.best;
	}

	double settled(Table t, Fight f, int card) {
		return settled(t, f, card, new Choice(f.side, -FAR, FAR));
	}

	private double settled(Table t, Fight f, int card, Choice c) {
		int best = f.houseCard, taker = Parley.NOBODY;
		if (beats(f.led, best)) {
			best = f.led;
			taker = 1 - f.side;
		}
		if (beats(hands[f.side][card], best)) {
			taker = f.side;
		}
		Table after = t.without(f.side, card);
		return lead(taker < 0 ? after : after.taken(taker), new Choice(taker < 0 ? f.side : taker, c.low, c.high));
	}

	private double ending(Table t) {
		double v = (t.yourTricks == yourBid ? WORTH[yourBid] : 0) - (t.hisTricks == hisBid ? WORTH[hisBid] : 0);
		int yoursAfter = yourBidsLeft ^ 1 << yourBid, hisAfter = hisBidsLeft ^ 1 << hisBid;
		if (yoursAfter == 0) {
			return v;
		}
		int yours = hands[0][Integer.numberOfTrailingZeros(t.yours)], his = hands[1][Integer.numberOfTrailingZeros(t.his)];
		return v + ParleyOdds.ahead(yoursAfter, hisAfter, kind(yours), kind(his));
	}

	private int kind(int card) {
		int strength = ParleySight.strength(card), third = strength < LOW ? 0 : 1;
		return (ParleySight.suit(card) == trump ? 3 : 0) + (strength < HIGH ? third : 2);
	}

	void addTo(double[][] byBids, int leader) {
		for (int x = 0; x < Parley.ROUNDS; x++) {
			for (int y = 0; y < Parley.ROUNDS; y++) {
				if ((yourBidsLeft >> x & 1) == 1 && (hisBidsLeft >> y & 1) == 1) {
					bids(x, y);
					byBids[x][y] += lead(FRESH, leader);
				}
			}
		}
	}

	record Balance(double value, double[] hisMix) {
	}

	Balance balance(double[][] byBids) {
		double[] yourSum = new double[Parley.ROUNDS], hisSum = new double[Parley.ROUNDS], yours = new double[Parley.ROUNDS], his = new double[Parley.ROUNDS];
		int x = Integer.numberOfTrailingZeros(yourBidsLeft), y = Integer.numberOfTrailingZeros(hisBidsLeft);
		for (int t = 0; t < ROUNDS_OF_PLAY; t++) {
			yours[x] += 1.0 / ROUNDS_OF_PLAY;
			his[y] += 1.0 / ROUNDS_OF_PLAY;
			for (int k = 0; k < Parley.ROUNDS; k++) {
				yourSum[k] += byBids[k][y];
				hisSum[k] -= byBids[x][k];
			}
			x = best(yourSum, yourBidsLeft);
			y = best(hisSum, hisBidsLeft);
		}
		double value = 0;
		for (int a = 0; a < Parley.ROUNDS; a++) {
			for (int b = 0; b < Parley.ROUNDS; b++) {
				value += yours[a] * his[b] * byBids[a][b];
			}
		}
		return new Balance(value, his);
	}

	private static int best(double[] sums, int allowed) {
		int best = -1;
		for (int k = 0; k < sums.length; k++) {
			if ((allowed >> k & 1) == 1 && (best < 0 || sums[k] > sums[best])) {
				best = k;
			}
		}
		return best;
	}
}
