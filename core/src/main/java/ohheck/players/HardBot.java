package ohheck.players;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ohheck.rules.Card;
import ohheck.rules.TableView;

/*
 * Monte Carlo search: each option is played out (Playout) on many imagined deals of the unseen cards (DealSampler),
 * weighted by how well they explain the bids, with everyone playing as NormalBot. It scores
 * its own points less half a rival's, and in the last hand plays to win. The tuning constants
 * were measured in the arena.
 */
final class HardBot implements Bot {

	static final double WIN = 100, WIN_TIEBREAK = 0.1;
	static final double SPOIL = 0.5;
	private final double spoil;

	private final NormalBot policy = new NormalBot();
	private final DealSampler sampler;

	private final double effort;
	private final boolean playToWin;

	HardBot(Random rng) {
		this(rng, SPOIL);
	}

	HardBot(Random rng, double spoil) {
		this(rng, spoil, 1, true);
	}

	HardBot(Random rng, double spoil, double effort, boolean playToWin) {
		this.sampler = new DealSampler(rng, policy);
		this.spoil = spoil;
		this.effort = effort;
		this.playToWin = playToWin;
	}

	@Override
	public int chooseBid(TableView v) {
		final List<Integer> bids = new ArrayList<Integer>();
		for (int b = 0; b <= v.handSize(); b++) {
			if (v.isLegalBid(b)) {
				bids.add(b);
			}
		}
		if (bids.size() == 1) {
			return bids.get(0);
		}
		final TableView view = v;
		final int rival = rival(v);
		int pick = pick(v, bids.size(), budget(BID_DEALS_BASE + BID_DEALS_PER_CARD * v.handSize(), bids.size()), new Outcome() {
			@Override
			public double of(int option, List<Card>[] deal) {
				Playout s = new Playout(view, deal);
				s.bid(view.seat(), bids.get(option));
				s.finishBidding(policy);
				s.playOut(policy);
				return s.value(view.seat(), rival, spoil, playToWin);
			}
		});
		return Bot.neverZeroWithAStrongTrump(v, bids.get(pick));
	}

	@Override
	public Card choosePlay(TableView v) {
		final List<Card> legal = v.legalPlays();
		if (legal.size() == 1) {
			return legal.get(0);
		}
		final TableView view = v;
		final int rival = rival(v);
		int deals = deals(legal.size(), v.hand().size());
		int pick = pick(v, legal.size(), budget(deals, legal.size()), new Outcome() {
			@Override
			public double of(int option, List<Card>[] deal) {
				Playout s = new Playout(view, deal);
				s.play(view.seat(), legal.get(option));
				s.playOut(policy);
				return s.value(view.seat(), rival, spoil, playToWin);
			}
		});
		return legal.get(pick);
	}

	static final int BID_DEALS_BASE = 24, BID_DEALS_PER_CARD = 8, MANY_DEALS = 80, SOME_DEALS = 48, FEW_DEALS = 24;
	static final int BATCH = 8, MIN_DEALS = 16;
	static final double CLEAR = 2.5;
	static final int MAX_PLAYOUTS = 480;

	private int budget(int deals, int options) {
		int capped = Math.min(deals, MAX_PLAYOUTS / options);
		return Math.max(MIN_DEALS, (int) Math.round(capped * effort));
	}

	private interface Outcome {
		double of(int option, List<Card>[] deal);
	}

	private int pick(TableView v, int options, int budget, Outcome outcome) {
		List<List<Card>[]> deals = sampler.deals(v, budget);
		double[][] value = new double[options][budget];
		double[] total = new double[options];
		int used = 0;
		while (used < budget) {
			int end = Math.min(budget, used + BATCH);
			for (int o = 0; o < options; o++) {
				for (int d = used; d < end; d++) {
					value[o][d] = outcome.of(o, deals.get(d));
					total[o] += value[o][d];
				}
			}
			used = end;
			if (used >= MIN_DEALS && clearlyBest(value, total, used)) {
				break;
			}
		}
		int best = 0;
		for (int o = 1; o < options; o++) {
			if (total[o] > total[best]) {
				best = o;
			}
		}
		return best;
	}

	private static boolean clearlyBest(double[][] value, double[] total, int n) {
		int best = 0, second = -1;
		for (int o = 1; o < total.length; o++) {
			if (total[o] > total[best]) {
				second = best;
				best = o;
			} else if (second < 0 || total[o] > total[second]) {
				second = o;
			}
		}
		double sum = 0, sumSq = 0;
		for (int d = 0; d < n; d++) {
			double diff = value[best][d] - value[second][d];
			sum += diff;
			sumSq += diff * diff;
		}
		double mean = sum / n, variance = Math.max(0, sumSq / n - mean * mean);
		return mean > CLEAR * Math.sqrt(variance / n) + 1e-9;
	}

	static int rival(TableView v) {
		int rival = -1;
		for (int s = 0; s < v.players(); s++) {
			if (s != v.seat() && (rival < 0 || v.score(s) > v.score(rival))) {
				rival = s;
			}
		}
		return rival;
	}

	private static int deals(int choices, int cardsInHand) {
		if (choices <= 2) {
			return FEW_DEALS;
		}
		return cardsInHand >= 5 ? MANY_DEALS : SOME_DEALS;
	}
}
