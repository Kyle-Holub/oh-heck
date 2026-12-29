package ohheck.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/* What one player can see at the table; all a bot gets. */
public final class TableView {

	private int seat, handIndex, handSize, dealer, numberOfHands;
	private final int players;
	private RuleSet rules = RuleSet.STANDARD;
	private Card trumpCard;
	private Suit pickedTrump;
	private boolean trumpsBroken;
	private boolean pickingTrump, swapping, choosing;
	private Card offered;
	private final List<Card> passed = new ArrayList<Card>();
	private final List<Card> widow = new ArrayList<Card>();
	private final List<Card> hand = new ArrayList<Card>();
	private final int[] bids;
	private final int[] tricksWon, scores;
	private final int[] cardsLeft;
	private final List<Card> trick = new ArrayList<Card>();
	private final List<Integer> trickSeats = new ArrayList<Integer>();
	private final List<Card> history = new ArrayList<Card>();
	private final List<Integer> historySeats = new ArrayList<Integer>();
	private final boolean[] played = new boolean[Card.COUNT];
	private final boolean[][] voids;

	private final List<Card> handView = Collections.unmodifiableList(hand), trickView = Collections.unmodifiableList(trick),
			historyView = Collections.unmodifiableList(history);
	private final List<Integer> trickSeatsView = Collections.unmodifiableList(trickSeats),
			historySeatsView = Collections.unmodifiableList(historySeats);

	private TableView(int players) {
		this.players = players;
		bids = new int[players];
		Arrays.fill(bids, Match.NO_BID);
		tricksWon = new int[players];
		scores = new int[players];
		cardsLeft = new int[players];
		voids = new boolean[players][4];
	}

	public TableView forgetting(int tricksRemembered) {
		int completed = (history.size() - trick.size()) / players, from = Math.max(0, completed - tricksRemembered) * players;
		Builder b = new Builder(players).seat(seat).rules(rules).hand(handIndex, numberOfHands, handSize, dealer).trumpCard(trumpCard)
				.pickedTrump(pickedTrump, pickingTrump).widow(widow, swapping).choosing(offered, choosing).cards(hand).trick(trick, trickSeats)
				.history(history.subList(from, history.size()), historySeats.subList(from, history.size())).trumpsBroken(trumpsBroken);
		for (int s = 0; s < players; s++) {
			b.seatState(s, bids[s], tricksWon[s], scores[s], cardsLeft[s]);
		}
		return b.view();
	}

	public Suit trump() {
		if (pickedTrump != null) {
			return pickedTrump;
		}
		return trumpCard == null ? null : trumpCard.suit();
	}

	public Suit leadSuit() {
		return trick.isEmpty() ? null : trick.get(0).suit();
	}

	public Card winningCard() {
		return trick.get(rules.trickWinner(trick, trump()));
	}

	public int bidsSoFar() {
		int total = 0;
		for (int bid : bids) {
			total += Math.max(0, bid);
		}
		return total;
	}

	public boolean bidding() {
		return !pickingTrump && !swapping && !choosing && !hasBid(seat);
	}

	public boolean pickingTrump() {
		return pickingTrump;
	}

	public Suit pickedTrump() {
		return pickedTrump;
	}

	public boolean swapping() {
		return swapping;
	}

	public List<Card> widow() {
		return Collections.unmodifiableList(widow);
	}

	public boolean choosing() {
		return choosing;
	}

	public Card offered() {
		return offered;
	}

	public List<Card> passed() {
		return Collections.unmodifiableList(passed);
	}

	public boolean hasBid(int seat) {
		return bids[seat] != Match.NO_BID;
	}

	public boolean isLegalBid(int bid) {
		return rules.isLegalBid(bid, handSize, bidsSoFar(), seat == dealer);
	}

	public List<Card> legalPlays() {
		return rules.legalPlays(hand, leadSuit(), trump(), trumpsBroken);
	}

	public boolean trumpsBroken() {
		return trumpsBroken;
	}

	public int need() {
		return (hasBid(seat) ? bids[seat] : 0) - tricksWon[seat];
	}

	public int seat() {
		return seat;
	}

	public int players() {
		return players;
	}

	public int handIndex() {
		return handIndex;
	}

	public int numberOfHands() {
		return numberOfHands;
	}

	public int handSize() {
		return handSize;
	}

	public int dealer() {
		return dealer;
	}

	public RuleSet rules() {
		return rules;
	}

	public Card trumpCard() {
		return trumpCard;
	}

	public List<Card> hand() {
		return handView;
	}

	public int bid(int seat) {
		return bids[seat];
	}

	public int tricksWon(int seat) {
		return tricksWon[seat];
	}

	public int score(int seat) {
		return scores[seat];
	}

	public int cardsLeft(int seat) {
		return cardsLeft[seat];
	}

	public List<Card> trick() {
		return trickView;
	}

	public List<Integer> trickSeats() {
		return trickSeatsView;
	}

	public List<Card> history() {
		return historyView;
	}

	public List<Integer> historySeats() {
		return historySeatsView;
	}

	public boolean played(Card c) {
		return played[c.index()];
	}

	public boolean isVoid(int seat, Suit suit) {
		return voids[seat][suit.ordinal()];
	}

	public boolean played(int index) {
		return played[index];
	}

	public static final class Builder {
		private final TableView v;

		public Builder(int players) {
			v = new TableView(players);
		}

		public TableView view() {
			return v;
		}

		public Builder seat(int seat) {
			v.seat = seat;
			return this;
		}

		public Builder rules(RuleSet rules) {
			v.rules = rules;
			return this;
		}

		public Builder hand(int handIndex, int numberOfHands, int handSize, int dealer) {
			v.handIndex = handIndex;
			v.numberOfHands = numberOfHands;
			v.handSize = handSize;
			v.dealer = dealer;
			return this;
		}

		public Builder trumpCard(Card trumpCard) {
			v.trumpCard = trumpCard;
			return this;
		}

		public Builder pickedTrump(Suit suit, boolean picking) {
			v.pickedTrump = suit;
			v.pickingTrump = picking;
			return this;
		}

		public Builder trumpsBroken(boolean broken) {
			v.trumpsBroken = broken;
			return this;
		}

		public Builder widow(List<Card> cards, boolean swapping) {
			v.widow.clear();
			v.widow.addAll(cards);
			v.swapping = swapping;
			return this;
		}

		public Builder choosing(Card offered, boolean choosing) {
			v.offered = offered;
			v.choosing = choosing;
			return this;
		}

		public Builder passed(List<Card> cards) {
			v.passed.clear();
			v.passed.addAll(cards);
			return this;
		}

		public Builder cards(Collection<Card> cards) {
			v.hand.clear();
			v.hand.addAll(cards);
			return this;
		}

		public Builder addCard(Card c) {
			v.hand.add(c);
			return this;
		}

		public Builder seatState(int seat, int bid, int tricksWon, int score, int cardsLeft) {
			v.bids[seat] = bid;
			v.tricksWon[seat] = tricksWon;
			v.scores[seat] = score;
			v.cardsLeft[seat] = cardsLeft;
			return this;
		}

		public Builder voids(int seat, boolean[] bySuit) {
			System.arraycopy(bySuit, 0, v.voids[seat], 0, 4);
			return this;
		}

		public Builder trick(List<Card> cards, List<Integer> seats) {
			v.trick.clear();
			v.trick.addAll(cards);
			v.trickSeats.clear();
			v.trickSeats.addAll(seats);
			return this;
		}

		public Builder history(List<Card> cards, List<Integer> seats) {
			v.history.clear();
			v.history.addAll(cards);
			v.historySeats.clear();
			v.historySeats.addAll(seats);
			Suit lead = null;
			for (int i = 0; i < cards.size(); i++) {
				Card c = cards.get(i);
				v.played[c.index()] = true;
				if (i % v.players == 0) {
					lead = c.suit();
				} else if (c.suit() != lead) {
					v.voids[seats.get(i)][lead.ordinal()] = true;
				}
			}
			return this;
		}

		public Builder played(boolean[] byIndex) {
			System.arraycopy(byIndex, 0, v.played, 0, Card.COUNT);
			return this;
		}
	}
}
