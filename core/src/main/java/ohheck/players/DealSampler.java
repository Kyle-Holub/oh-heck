package ohheck.players;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Rank;
import ohheck.rules.RuleSet;
import ohheck.rules.Suit;
import ohheck.rules.TableView;

/*
 * Imagined deals of the cards a seat can't see, true to every void shown so far. Once others have bid, more deals
 * are drawn than needed and kept in proportion to how well the policy bot's bids on them match the real ones.
 */
final class DealSampler {

	static final int CANDIDATES = 4;
	private static final int DEAL_TRIES = 30;
	static final double BID_SHARPNESS = 1.5;

	private final Random rng;
	private final Bot policy;

	DealSampler(Random rng, Bot policy) {
		this.rng = rng;
		this.policy = policy;
	}

	List<List<Card>[]> deals(TableView v, int samples) {
		List<Card> unseen = unseen(v);
		List<List<Card>[]> deals = new ArrayList<List<Card>[]>();
		if (!anyoneElseBid(v)) {
			for (int i = 0; i < samples; i++) {
				deals.add(deal(v, unseen));
			}
			return deals;
		}
		int n = samples * CANDIDATES;
		List<List<Card>[]> candidates = new ArrayList<List<Card>[]>(n);
		double[] weight = new double[n];
		for (int i = 0; i < n; i++) {
			List<Card>[] d = deal(v, unseen);
			candidates.add(d);
			weight[i] = likelihood(v, d);
		}
		return keepByWeight(candidates, weight, samples);
	}

	static List<Card> unseen(TableView v) {
		List<Card> unseen = new ArrayList<Card>();
		for (Suit s : Suit.values()) {
			for (Rank r : Rank.values()) {
				Card c = Card.of(r, s);
				if (v.rules().inDeck(c) && !v.hand().contains(c) && !v.played(c) && c != v.trumpCard() && c != v.offered() && !v.passed().contains(c)) {
					unseen.add(c);
				}
			}
		}
		return unseen;
	}

	private List<List<Card>[]> keepByWeight(List<List<Card>[]> candidates, double[] weight, int samples) {
		int n = candidates.size();
		double total = 0;
		for (double w : weight) {
			total += w;
		}
		List<List<Card>[]> deals = new ArrayList<List<Card>[]>();
		double step = total / samples, at = rng.nextDouble() * step, run = 0;
		for (int i = 0; i < n && deals.size() < samples; i++) {
			run += weight[i];
			while (run > at && deals.size() < samples) {
				deals.add(candidates.get(i));
				at += step;
			}
		}
		while (deals.size() < samples) {
			deals.add(candidates.get(rng.nextInt(n)));
		}
		return deals;
	}

	private static boolean anyoneElseBid(TableView v) {
		for (int s = 0; s < v.players(); s++) {
			if (s != v.seat() && v.hasBid(s)) {
				return true;
			}
		}
		return false;
	}

	private double likelihood(TableView v, List<Card>[] deal) {
		double w = 1;
		for (int s = 0; s < v.players(); s++) {
			if (s == v.seat() || !v.hasBid(s)) {
				continue;
			}
			TableView then = bidTimeView(v, deal, s);
			int expected = policy.chooseBid(then);
			w *= Math.exp(-BID_SHARPNESS * Math.abs(expected - v.bid(s)));
		}
		return w;
	}

	private static TableView bidTimeView(TableView v, List<Card>[] deal, int s) {
		TableView.Builder t = new TableView.Builder(v.players()).seat(s)
				.rules(v.rules()).hand(v.handIndex(), v.numberOfHands(), v.handSize(), v.dealer()).trumpCard(v.trumpCard())
				.pickedTrump(v.pickedTrump(), false).cards(deal[s]);
		for (int i = 0; i < v.history().size(); i++) {
			if (v.historySeats().get(i) == s) {
				t.addCard(v.history().get(i));
			}
		}
		for (int k = 0; k < v.players(); k++) {
			t.seatState(k, Match.NO_BID, 0, v.score(k), v.handSize());
		}
		RuleSet rules = v.rules();
		for (int k = rules.nextSeat(v.dealer(), v.players()); k != s; k = rules.nextSeat(k, v.players())) {
			t.seatState(k, v.bid(k), 0, v.score(k), v.handSize());
		}
		return t.view();
	}

	private List<Card>[] deal(TableView v, List<Card> unseen) {
		for (int attempt = 0; attempt < DEAL_TRIES; attempt++) {
			List<Card>[] hands = tryDeal(v, unseen, attempt == DEAL_TRIES - 1);
			if (hands != null) {
				return hands;
			}
		}
		throw new IllegalStateException("Couldn't deal the unseen cards");
	}

	@SuppressWarnings("unchecked")
	private List<Card>[] tryDeal(TableView v, List<Card> unseen, boolean ignoreVoids) {
		List<Card> pool = new ArrayList<Card>(unseen);
		Collections.shuffle(pool, rng);
		List<Card>[] hands = new List[v.players()];
		for (int s = 0; s < v.players(); s++) {
			if (s == v.seat()) {
				hands[s] = new ArrayList<Card>(v.hand());
				continue;
			}
			hands[s] = takeFor(v, s, pool, ignoreVoids);
			if (hands[s].size() != v.cardsLeft(s)) {
				return null;
			}
		}
		return hands;
	}

	private static List<Card> takeFor(TableView v, int seat, List<Card> pool, boolean ignoreVoids) {
		List<Card> hand = new ArrayList<Card>();
		Iterator<Card> it = pool.iterator();
		while (it.hasNext() && hand.size() < v.cardsLeft(seat)) {
			Card c = it.next();
			if (ignoreVoids || !v.isVoid(seat, c.suit())) {
				hand.add(c);
				it.remove();
			}
		}
		return hand;
	}
}
