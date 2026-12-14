package ohheck.table;

import java.util.Random;

import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Rank;
import ohheck.rules.Suit;

/*
 * The draw for the first dealer. Heads-up, at a showdown, it is the coin: it gathers, spins while a light runs round
 * the table, slowing, and stops on the seat that deals. With more players it is high card: a card flies face down to
 * each seat once the table's opening has cleared, they turn one by one round the table (all at once in a fast game), the highest, always the dealer's,
 * rises as the dealer's chip flies off it to the placard, and the cards sweep back to the middle.
 */
final class DealerPick {

	static final float COIN_APPEAR = 0.6f, CHIP_FLIGHT = 0.4f, FLIGHT = 0.35f, FLIP = 0.26f, SWEEP = 0.35f;
	private static final float[] TICKS = { 0, 0.1f, 0.2f, 0.3f, 0.42f, 0.56f, 0.72f, 0.92f, 1.16f, 1.46f };
	private static final float COIN_LANDED = COIN_APPEAR + TICKS[TICKS.length - 1], COIN_HOLD = 1.1f, DEALT_PAUSE = 0.1f;
	private static final Pace STANDARD = new Pace(0.4f, 0.1f, 0.32f, 0.2f, 0.7f), FAST = new Pace(0.2f, 0.03f, 0, 0.1f, 0.45f);

	private record Pace(float gather, float dealEvery, float turnEvery, float reveal, float hold) {
	}

	private Random draw = new Random();
	private Card[] cards = new Card[0];
	private int dealer, players, firstTurned;
	private float opensAt;
	private boolean fast;

	void drawFrom(Random r) {
		draw = r;
	}

	void start(int dealer, int players) {
		this.dealer = dealer;
		this.players = players;
		firstTurned = draw.nextInt(players);
		opensAt = 0;
		drawCards();
	}

	private void drawCards() {
		cards = new Card[players];
		boolean[] rankTaken = new boolean[Rank.values().length], suitTaken = new boolean[Suit.values().length];
		int seat = 0;
		while (seat < players) {
			Card c = Card.ofIndex(draw.nextInt(Card.COUNT));
			if (!rankTaken[c.rank().ordinal()] && !suitTaken[c.suit().ordinal()]) {
				rankTaken[c.rank().ordinal()] = true;
				suitTaken[c.suit().ordinal()] = true;
				cards[seat++] = c;
			}
		}
		int high = 0;
		for (int i = 1; i < players; i++) {
			if (cards[i].rank().outranks(cards[high].rank())) {
				high = i;
			}
		}
		Card dealers = cards[high];
		cards[high] = cards[dealer];
		cards[dealer] = dealers;
	}

	void waitFor(float opening) {
		opensAt = opening;
	}

	float opensAt() {
		return opensAt;
	}

	void fast(boolean on) {
		fast = on;
	}

	boolean coin() {
		return players == Seating.DUEL_SEATS;
	}

	Card card(int seat) {
		return cards[seat];
	}

	int dealer() {
		return dealer;
	}

	int litSeat(float t) {
		if (coin()) {
			return coinLit(t);
		}
		if (landed(t)) {
			return dealer;
		}
		if (pace().turnEvery == 0 || t < turnFrom()) {
			return -1;
		}
		int turned = Math.min(players - 1, (int) ((t - turnFrom()) / pace().turnEvery));
		return (firstTurned + turned) % players;
	}

	private int coinLit(float t) {
		if (t < COIN_APPEAR) {
			return -1;
		}
		int ticks = 0;
		while (ticks < TICKS.length && t >= COIN_APPEAR + TICKS[ticks]) {
			ticks++;
		}
		return Math.floorMod(dealer + ticks - TICKS.length, players);
	}

	float gather() {
		return opensAt + pace().gather;
	}

	float dealtFrom(int seat) {
		return gather() + order(seat) * pace().dealEvery;
	}

	float turnedFrom(int seat) {
		return turnFrom() + order(seat) * pace().turnEvery;
	}

	float dealtBy() {
		return gather() + (players - 1) * pace().dealEvery;
	}

	private int order(int seat) {
		return Math.floorMod(seat - firstTurned, players);
	}

	private float turnFrom() {
		return dealtBy() + FLIGHT + DEALT_PAUSE;
	}

	float landedAt() {
		if (coin()) {
			return COIN_LANDED;
		}
		return turnFrom() + (players - 1) * pace().turnEvery + FLIP + pace().reveal;
	}

	boolean landed(float t) {
		return t >= landedAt();
	}

	boolean settled(float t) {
		return t >= landedAt() + CHIP_FLIGHT;
	}

	float sweepFrom() {
		return length() - SWEEP;
	}

	float length() {
		if (coin()) {
			return COIN_LANDED + COIN_HOLD;
		}
		return landedAt() + CHIP_FLIGHT + pace().hold + SWEEP;
	}

	boolean showsDeck(float t) {
		return coin() && landed(t);
	}

	private Pace pace() {
		return fast ? FAST : STANDARD;
	}
}
