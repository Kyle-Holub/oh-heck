package ohheck.parley;

import java.util.Random;

import ohheck.rules.Card;

/*
 * The other player at a parley. He never sees your hand: he guesses it many times over from the cards he can't rule out,
 * plays each guess to its end, and does what works best on average, mixing his bids so they can't be read. How careful
 * he is, from 0 to 1, is how often he thinks at all: the rest of his cards and bids are picked by chance from those
 * allowed. It is what makes one tavern's players harder than another's.
 */
public final class ParleyBot {

	private static final int GUESSES = 24, GUESSES_BUILDING = 14, OTHER_CARDS = 3, TRIES = 300;

	public record Play(int card, int houseCard) {
	}

	private final double careful;
	private final Random rng;

	public ParleyBot(double careful, Random rng) {
		this.careful = careful;
		this.rng = rng;
	}

	public boolean keeps(Parley p) {
		return thinks() ? likes(ParleySight.of(p), p.built(), p.offered().index()) : rng.nextBoolean();
	}

	private boolean thinks() {
		return rng.nextDouble() < careful;
	}

	private boolean likes(ParleySight s, int built, int shown) {
		double keeping = handWorth(s, built, shown), another = 0;
		for (int k = 0; k < OTHER_CARDS; k++) {
			Unseen unseen = new Unseen();
			unseen.rule(shown);
			unseen.rule(s.his(), built);
			unseen.rule(s.house(), Parley.HAND);
			another += handWorth(s, built, unseen.draw(0)) / OTHER_CARDS;
		}
		return keeping <= another;
	}

	private double handWorth(ParleySight s, int built, int card) {
		int[] his = s.his().clone();
		his[built] = card;
		double sum = 0;
		for (int g = 0; g < GUESSES_BUILDING; g++) {
			double[][] byBids = new double[Parley.ROUNDS][Parley.ROUNDS];
			ParleySearch search = guess(s, his, built + 1);
			search.addTo(byBids, s.heLeads() ? 1 : 0);
			sum += search.balance(byBids).value();
		}
		return sum / GUESSES_BUILDING;
	}

	public int bid(Parley p) {
		ParleySight s = ParleySight.of(p);
		if (Integer.bitCount(s.hisBidsLeft()) == 1) {
			return Integer.numberOfTrailingZeros(s.hisBidsLeft());
		}
		if (!thinks()) {
			return anyOf(s.hisBidsLeft());
		}
		double[][] byBids = new double[Parley.ROUNDS][Parley.ROUNDS];
		ParleySearch search = null;
		for (int g = 0; g < GUESSES; g++) {
			search = guess(s, s.his(), Parley.HAND);
			search.addTo(byBids, s.heLeads() ? 1 : 0);
		}
		return drawFrom(search.balance(byBids).hisMix(), s.hisBidsLeft());
	}

	private int anyOf(int allowed) {
		int bid = rng.nextInt(Parley.ROUNDS);
		while ((allowed >> bid & 1) == 0) {
			bid = rng.nextInt(Parley.ROUNDS);
		}
		return bid;
	}

	private int drawFrom(double[] mix, int allowed) {
		double r = rng.nextDouble();
		for (int k = 0; k < mix.length; k++) {
			r -= mix[k];
			if (r < 0 && mix[k] > 0) {
				return k;
			}
		}
		return Integer.numberOfTrailingZeros(allowed);
	}

	public Play play(Parley p) {
		ParleySight s = ParleySight.of(p);
		boolean leading = p.phase() == Parley.Phase.LEADING;
		return best(p, thinks() ? weighed(s, leading) : byChance(), s, leading);
	}

	private double[][] byChance() {
		double[][] any = new double[Parley.HAND][Parley.HAND];
		for (double[] row : any) {
			for (int j = 0; j < row.length; j++) {
				row[j] = rng.nextDouble();
			}
		}
		return any;
	}

	private double[][] weighed(ParleySight s, boolean leading) {
		double[][] sum = new double[Parley.HAND][Parley.HAND];
		for (int g = 0; g < GUESSES; g++) {
			ParleySearch search = guess(s, s.his(), Parley.HAND);
			search.bids(s.yourBid(), s.hisBid());
			for (int j = 0; j < Parley.HAND; j++) {
				if (leading && (s.houseLeft() >> j & 1) == 1) {
					weighLeads(search, s, j, sum);
				} else if (!leading && j == s.houseCard()) {
					weighAnswers(search, s, sum);
				}
			}
		}
		return sum;
	}

	private static ParleySearch.Table now(ParleySight s) {
		return new ParleySearch.Table(s.yoursLeft(), s.hisLeft(), s.houseLeft(), s.yourTricks(), s.hisTricks());
	}

	private static void weighLeads(ParleySearch search, ParleySight s, int j, double[][] sum) {
		int houseCard = search.house[j];
		for (int i = 0; i < Parley.HAND; i++) {
			if (search.mayPlay(1, s.hisLeft(), i, houseCard)) {
				sum[i][j] += search.answered(now(s).without(1, i).fighting(j), new ParleySearch.Fight(0, houseCard, s.his()[i]));
			}
		}
	}

	private static void weighAnswers(ParleySearch search, ParleySight s, double[][] sum) {
		ParleySearch.Fight fight = new ParleySearch.Fight(1, search.house[s.houseCard()], s.ledCard());
		for (int i = 0; i < Parley.HAND; i++) {
			if (search.mayPlay(1, s.hisLeft(), i, fight.houseCard())) {
				sum[i][s.houseCard()] += search.settled(now(s), fight, i);
			}
		}
	}

	private Play best(Parley p, double[][] sum, ParleySight s, boolean leading) {
		Play best = null;
		for (int i = 0; i < Parley.HAND; i++) {
			for (int j = 0; j < Parley.HAND; j++) {
				boolean open = leading ? p.houseHas(j) : j == s.houseCard();
				if (open && p.canPlay(Parley.HIM, i, j) && (best == null || sum[i][j] < sum[best.card][best.houseCard])) {
					best = new Play(i, j);
				}
			}
		}
		return best;
	}

	private ParleySearch guess(ParleySight s, int[] his, int known) {
		ParleySearch g = new ParleySearch(s);
		Unseen unseen = new Unseen();
		unseen.rule(his, known);
		unseen.rule(s.house(), Parley.HAND);
		unseen.rule(s.yoursPlayed(), Parley.HAND);
		for (int i = 0; i < Parley.HAND; i++) {
			g.house[i] = s.house()[i];
			g.hands[1][i] = i < known ? his[i] : unseen.draw(0);
			g.hands[0][i] = s.yoursPlayed()[i] >= 0 ? s.yoursPlayed()[i] : unseen.draw(s.voids());
		}
		return g;
	}

	private final class Unseen {
		private long gone;

		void rule(int card) {
			gone |= card < 0 ? 0 : 1L << card;
		}

		void rule(int[] cards, int count) {
			for (int i = 0; i < count; i++) {
				rule(cards[i]);
			}
		}

		int draw(int withoutSuits) {
			int card = rng.nextInt(Card.COUNT);
			for (int tries = 0; (gone >> card & 1) == 1 || tries < TRIES && (withoutSuits >> ParleySight.suit(card) & 1) == 1; tries++) {
				card = rng.nextInt(Card.COUNT);
			}
			rule(card);
			return card;
		}
	}
}
