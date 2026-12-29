package ohheck.players;

import java.util.ArrayList;
import java.util.List;

import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;
import ohheck.rules.Suit;
import ohheck.rules.TableView;
import ohheck.rules.Trick;

/*
 * One imagined deal played to the end of the hand: the bids still to come and every remaining card, chosen by a
 * policy bot, and the hand's worth to one seat measured at the end.
 */
final class Playout {

	private static final double WIN = 100, WIN_TIEBREAK = 0.1;	private final int players, dealer, handSize, numberOfHands, handIndex;
	private final Card trumpCard;
	private final Suit pickedTrump;
	private final List<Card>[] hands;
	private final int[] bids, tricks, scores;
	private final Trick trick;
	private final boolean[] played = new boolean[Card.COUNT];
	private final boolean[][] voids;
	private int current;
	private boolean trumpsBroken;
	private final TableView.Builder view;
	private final RuleSet rules;

	Playout(TableView v, List<Card>[] deal) {
		rules = v.rules();
		players = v.players();
		dealer = v.dealer();
		handSize = v.handSize();
		numberOfHands = v.numberOfHands();
		handIndex = v.handIndex();
		trumpCard = v.trumpCard();
		pickedTrump = v.pickedTrump();
		hands = copy(deal);
		bids = new int[players];
		tricks = new int[players];
		scores = new int[players];
		voids = new boolean[players][4];
		Suit[] suits = Suit.values();
		for (int s = 0; s < players; s++) {
			bids[s] = v.bid(s);
			tricks[s] = v.tricksWon(s);
			scores[s] = v.score(s);
			for (Suit suit : suits) {
				voids[s][suit.ordinal()] = v.isVoid(s, suit);
			}
		}
		trick = new Trick(players, rules);
		trick.set(v.trick(), v.trickSeats());
		for (int i = 0; i < Card.COUNT; i++) {
			played[i] = v.played(i);
		}
		current = v.seat();
		trumpsBroken = v.trumpsBroken();
		view = new TableView.Builder(players);
	}

	@SuppressWarnings("unchecked")
	private static List<Card>[] copy(List<Card>[] deal) {
		List<Card>[] c = new List[deal.length];
		for (int i = 0; i < deal.length; i++) {
			c[i] = new ArrayList<Card>(deal[i]);
		}
		return c;
	}

	void bid(int seat, int b) {
		bids[seat] = b;
		current = rules.nextSeat(seat, players);
	}

	void finishBidding(Bot policy) {
		int seat = rules.nextSeat(dealer, players);
		for (int n = 0; n < players; n++, seat = rules.nextSeat(seat, players)) {
			if (bids[seat] < 0) {
				bids[seat] = policy.chooseBid(viewFor(seat));
			}
		}
		current = rules.nextSeat(dealer, players);
	}

	void play(int seat, Card c) {
		if (trick.revealsVoid(c)) {
			voids[seat][trick.leadSuit().ordinal()] = true;
		}
		hands[seat].remove(c);
		played[c.index()] = true;
		Suit trump = trump();
		trumpsBroken |= RuleSet.breaksTrumps(c, trick.leadSuit(), trump);
		int winner = trick.add(seat, c, trump);
		if (winner == Match.NO_SEAT) {
			current = rules.nextSeat(seat, players);
			return;
		}
		tricks[winner]++;
		trick.clear();
		current = winner;
	}

	void playOut(Bot policy) {
		while (!hands[current].isEmpty()) {
			play(current, policy.choosePlay(viewFor(current)));
		}
	}

	double value(int me, int rival, double spoil) {
		double mine = rules.worth(bids[me], tricks[me]);
		if (handIndex == numberOfHands - 1) {
			double total = scores[me] + mine;
			int tied = 1;
			for (int s = 0; s < players; s++) {
				if (s == me) {
					continue;
				}
				double theirs = scores[s] + rules.worth(bids[s], tricks[s]);
				if (theirs > total) {
					return mine * WIN_TIEBREAK;
				}
				if (theirs == total) {
					tied++;
				}
			}
			return WIN / tied + mine * WIN_TIEBREAK;
		}
		return rival < 0 ? mine : mine - spoil * rules.worth(bids[rival], tricks[rival]);
	}

	private TableView viewFor(int seat) {
		TableView.Builder v = view;
		v.seat(seat).rules(rules).hand(handIndex, numberOfHands, handSize, dealer).trumpCard(trumpCard).pickedTrump(pickedTrump, false).cards(hands[seat]);
		for (int s = 0; s < players; s++) {
			v.seatState(s, bids[s], tricks[s], scores[s], hands[s].size()).voids(s, voids[s]);
		}
		return v.trick(trick.cards(), trick.seats()).played(played).trumpsBroken(trumpsBroken).view();
	}

	private Suit trump() {
		if (pickedTrump != null) {
			return pickedTrump;
		}
		return trumpCard == null ? null : trumpCard.suit();
	}
}
