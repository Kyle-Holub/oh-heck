package ohheck.parley;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import ohheck.rules.Card;
import ohheck.rules.Suit;

/*
 * One parley: you against one other over four rounds, bidding 0, 1, 2 and 3 once each. A round lays four of the house's
 * cards face up, then each of you builds a hand of four, card by card, by keeping the one you are shown or taking the
 * hidden one instead. Both bid at once. In each of three tricks the leader picks a house card and plays to it, the
 * other answers, both following its suit if they can, and the best of the three cards takes it, so the house can. The
 * card left in each hand, and the house's, carry over; the rest are shuffled afresh. More bids made wins; if level, a
 * card each is drawn, the house's first, and the better card to it wins, a level draw being drawn again. The first
 * lead changes hands each round; a trick's winner leads the next, or whoever answered if the house took it. A play
 * out of turn or against the rules is refused with an exception.
 */
public final class Parley {

	public static final int YOU = 0, HIM = 1, ROUNDS = 4, HAND = 4, TRICKS = 3, NOBODY = -1;
	static final int ALL = (1 << HAND) - 1;

	public enum Phase {
		BUILDING, BIDDING, LEADING, ANSWERING, ROUND_OVER, LEVEL, OVER
	}

	final Suit trump;
	private final Random rng;
	final Card[][] hands = new Card[2][HAND];
	final Card[] house = new Card[HAND];
	final int[] left = { ALL, ALL }, bidsLeft = { ALL, ALL }, taken = { 0, 0 }, bids = { -1, -1 };
	private final boolean[][] made = new boolean[2][ROUNDS];
	int houseLeft = ALL, turn, houseCard = -1, ledCard = -1, voids;
	private List<Card> deck = new ArrayList<Card>();
	private Phase phase = Phase.BUILDING;
	private int round, firstLead, built, builder, winner = NOBODY;
	private final Card[] drawn = new Card[3];

	public Parley(Suit trump, Random rng) {
		this.trump = trump;
		this.rng = rng;
		firstLead = rng.nextInt(2);
		deal();
	}

	Parley(Suit trump, Random rng, ParleySave saved) {
		this.trump = trump;
		this.rng = rng;
		restore(saved);
	}

	private void deal() {
		int carried = round == 0 ? 0 : 1;
		List<Card> kept = new ArrayList<Card>();
		if (carried > 0) {
			for (int seat = YOU; seat <= HIM; seat++) {
				hands[seat][0] = hands[seat][Integer.numberOfTrailingZeros(left[seat])];
				kept.add(hands[seat][0]);
			}
			house[0] = house[Integer.numberOfTrailingZeros(houseLeft)];
			kept.add(house[0]);
		}
		deck = shuffled(kept);
		for (int i = carried; i < HAND; i++) {
			house[i] = draw();
			hands[YOU][i] = null;
			hands[HIM][i] = null;
		}
		Arrays.fill(left, ALL);
		Arrays.fill(taken, 0);
		Arrays.fill(bids, -1);
		houseLeft = ALL;
		houseCard = -1;
		ledCard = -1;
		voids = 0;
		built = carried;
		builder = YOU;
		turn = (firstLead + round) % 2;
		phase = Phase.BUILDING;
	}

	private List<Card> shuffled(List<Card> without) {
		List<Card> cards = new ArrayList<Card>();
		for (int i = 0; i < Card.COUNT; i++) {
			if (!without.contains(Card.ofIndex(i))) {
				cards.add(Card.ofIndex(i));
			}
		}
		Collections.shuffle(cards, rng);
		return cards;
	}

	private Card draw() {
		return deck.remove(deck.size() - 1);
	}

	private void in(Phase... allowed) {
		if (!Arrays.asList(allowed).contains(phase)) {
			throw new IllegalStateException("Not while " + phase);
		}
	}

	public Card offered() {
		in(Phase.BUILDING);
		return deck.get(deck.size() - 1);
	}

	public void choose(int seat, boolean keep) {
		in(Phase.BUILDING);
		if (seat != builder) {
			throw new IllegalStateException("Not seat " + seat + "'s card to choose");
		}
		Card shown = draw(), hidden = draw();
		hands[seat][built] = keep ? shown : hidden;
		builder = 1 - seat;
		if (seat == HIM && ++built == HAND) {
			phase = Phase.BIDDING;
		}
	}

	public void bid(int yours, int his) {
		in(Phase.BIDDING);
		if (!canBid(YOU, yours) || !canBid(HIM, his)) {
			throw new IllegalArgumentException("Each bid is made once: " + yours + ", " + his);
		}
		bids[YOU] = yours;
		bids[HIM] = his;
		phase = Phase.LEADING;
	}

	public boolean canBid(int seat, int bid) {
		return bid >= 0 && bid < ROUNDS && (bidsLeft[seat] >> bid & 1) == 1;
	}

	public boolean canPlay(int seat, int card, int toHouseCard) {
		if ((left[seat] >> card & 1) == 0 || (houseLeft >> toHouseCard & 1) == 0 && toHouseCard != houseCard) {
			return false;
		}
		Suit asked = house[toHouseCard].suit();
		return hands[seat][card].suit() == asked || !holds(seat, asked);
	}

	private boolean holds(int seat, Suit suit) {
		for (int i = 0; i < HAND; i++) {
			if ((left[seat] >> i & 1) == 1 && hands[seat][i].suit() == suit) {
				return true;
			}
		}
		return false;
	}

	public void lead(int card, int toHouseCard) {
		in(Phase.LEADING);
		check(card, toHouseCard);
		houseCard = toHouseCard;
		houseLeft ^= 1 << toHouseCard;
		ledCard = card;
		noteVoid(card);
		left[turn] ^= 1 << card;
		turn = 1 - turn;
		phase = Phase.ANSWERING;
	}

	private void check(int card, int toHouseCard) {
		if (!canPlay(turn, card, toHouseCard)) {
			throw new IllegalArgumentException("Card " + card + " can't be played to house card " + toHouseCard);
		}
	}

	private void noteVoid(int card) {
		Suit asked = house[houseCard].suit();
		if (turn == YOU && hands[YOU][card].suit() != asked) {
			voids |= 1 << asked.ordinal();
		}
	}

	public Trick answer(int card) {
		in(Phase.ANSWERING);
		check(card, houseCard);
		noteVoid(card);
		left[turn] ^= 1 << card;
		int leader = 1 - turn;
		Card fought = house[houseCard], led = hands[leader][ledCard], answered = hands[turn][card];
		int took = NOBODY;
		Card best = fought;
		if (beats(led, best, trump)) {
			best = led;
			took = leader;
		}
		if (beats(answered, best, trump)) {
			took = turn;
		}
		if (took != NOBODY) {
			taken[took]++;
		}
		turn = took == NOBODY ? turn : took;
		houseCard = -1;
		ledCard = -1;
		phase = Phase.LEADING;
		if (Integer.bitCount(left[YOU]) == 1) {
			endRound();
		}
		return new Trick(fought, leader == YOU ? led : answered, leader == YOU ? answered : led, leader, took);
	}

	static boolean beats(Card c, Card best, Suit trump) {
		return c.suit() == best.suit() ? c.rank().outranks(best.rank()) : c.suit() == trump;
	}

	private void endRound() {
		for (int seat = YOU; seat <= HIM; seat++) {
			made[seat][bids[seat]] = taken[seat] == bids[seat];
			bidsLeft[seat] ^= 1 << bids[seat];
		}
		phase = Phase.ROUND_OVER;
	}

	public void nextRound() {
		in(Phase.ROUND_OVER);
		if (++round < ROUNDS) {
			deal();
		} else if (made(YOU) == made(HIM)) {
			deck = shuffled(List.of());
			phase = Phase.LEVEL;
		} else {
			end(made(YOU) > made(HIM) ? YOU : HIM);
		}
	}

	private void end(int by) {
		winner = by;
		phase = Phase.OVER;
	}

	public List<Card> suddenDeath() {
		in(Phase.LEVEL);
		if (deck.size() < drawn.length) {
			deck = shuffled(List.of());
		}
		for (int i = 0; i < drawn.length; i++) {
			drawn[i] = draw();
		}
		int yours = worth(drawn[1]), his = worth(drawn[2]);
		if (yours != his) {
			end(yours > his ? YOU : HIM);
		}
		return List.of(drawn);
	}

	public int cardsLeft() {
		return deck.size() + 1;
	}

	public int winningCards() {
		int his = worth(drawn[2]), winning = worth(drawn[1]) > his ? 1 : 0;
		for (Card c : deck) {
			winning += worth(c) > his ? 1 : 0;
		}
		return winning;
	}

	public void forceWin() {
		Arrays.fill(made[YOU], true);
		end(YOU);
	}

	public void forceLevel() {
		made[HIM] = made[YOU].clone();
		deck = shuffled(List.of());
		phase = Phase.LEVEL;
	}

	private int worth(Card c) {
		return (c.suit() == drawn[0].suit() ? Card.COUNT : 0) + c.rank().strength();
	}

	public Phase phase() {
		return phase;
	}

	public int round() {
		return round + 1;
	}

	public int turn() {
		return turn;
	}

	public int builder() {
		return builder;
	}

	public int built() {
		return built;
	}

	public Suit trump() {
		return trump;
	}

	public Card inHand(int seat, int i) {
		return hands[seat][i];
	}

	public boolean holding(int seat, int i) {
		return hands[seat][i] != null && (left[seat] >> i & 1) == 1;
	}

	public Card houseCard(int i) {
		return house[i];
	}

	public boolean houseHas(int i) {
		return (houseLeft >> i & 1) == 1;
	}

	public int foughtOver() {
		return houseCard;
	}

	public int led() {
		return ledCard;
	}

	public int bid(int seat) {
		return bids[seat];
	}

	public int taken(int seat) {
		return taken[seat];
	}

	public boolean spent(int seat, int bid) {
		return !canBid(seat, bid);
	}

	public boolean madeBid(int seat, int bid) {
		return made[seat][bid];
	}

	public int made(int seat) {
		int n = 0;
		for (boolean one : made[seat]) {
			n += one ? 1 : 0;
		}
		return n;
	}

	public int winner() {
		return winner;
	}

	public String save() {
		return ParleySave.of(this).encode();
	}

	public static Parley load(String saved, Random rng) {
		ParleySave s = ParleySave.decode(saved);
		return new Parley(s.trump(), rng, s);
	}

	ParleySave snapshot() {
		int[] numbers = { phase.ordinal(), round, firstLead, built, builder, turn, houseCard, ledCard, voids, houseLeft, left[YOU], left[HIM],
				bidsLeft[YOU], bidsLeft[HIM], bids[YOU], bids[HIM], taken[YOU], taken[HIM], winner, mask(made[YOU]), mask(made[HIM]) };
		return new ParleySave(trump, numbers, Arrays.asList(hands[YOU]), Arrays.asList(hands[HIM]), Arrays.asList(house), deck);
	}

	private void restore(ParleySave s) {
		int[] n = s.numbers();
		phase = Phase.values()[n[0]];
		round = n[1];
		firstLead = n[2];
		built = n[3];
		builder = n[4];
		turn = n[5];
		houseCard = n[6];
		ledCard = n[7];
		voids = n[8];
		houseLeft = n[9];
		winner = n[18];
		for (int seat = YOU; seat <= HIM; seat++) {
			left[seat] = n[10 + seat];
			bidsLeft[seat] = n[12 + seat];
			bids[seat] = n[14 + seat];
			taken[seat] = n[16 + seat];
			for (int bid = 0; bid < ROUNDS; bid++) {
				made[seat][bid] = (n[19 + seat] >> bid & 1) == 1;
			}
		}
		s.yours().toArray(hands[YOU]);
		s.his().toArray(hands[HIM]);
		s.house().toArray(house);
		deck = new ArrayList<Card>(s.deck());
	}

	private static int mask(boolean[] set) {
		int mask = 0;
		for (int i = 0; i < set.length; i++) {
			mask |= set[i] ? 1 << i : 0;
		}
		return mask;
	}
}
