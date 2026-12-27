package ohheck.players;

import java.util.List;
import java.util.Random;

import ohheck.rules.Card;
import ohheck.rules.Move;
import ohheck.rules.Rank;
import ohheck.rules.Suit;
import ohheck.rules.TableView;

/*
 * A computer player. It decides from a TableView, so it knows only what a person in its seat
 * would. Whatever its level or habit, it never bids zero holding a trump that all but surely wins (the ace, or
 * the king or queen in a small hand): every bot's bid passes through neverZeroWithAStrongTrump. A misjudged or habit-leaned bid stays believable:
 * within reach of what the cards are worth, never claiming tricks a hand plainly can't take, or
 * giving up ones it plainly holds. Offered a card to keep or refuse, it
 * keeps one whose fate, to win or to lose, is at least as sure as the average unseen card's: a sure loser makes a bid as well as a sure winner.
 */
public interface Bot {

	int chooseBid(TableView v);

	Card choosePlay(TableView v);

	default Suit chooseTrump(TableView v) {
		return strongestSuit(v.hand());
	}

	default Move chooseMove(TableView v) {
		if (v.pickingTrump()) {
			return new Move.PickTrump(v.seat(), chooseTrump(v));
		}
		if (v.swapping()) {
			return chooseSwap(v);
		}
		if (v.choosing()) {
			return new Move.Choose(v.seat(), keeps(v));
		}
		return v.bidding() ? new Move.Bid(v.seat(), chooseBid(v)) : new Move.Play(v.seat(), choosePlay(v));
	}

	static Bot of(Difficulty d, Random rng) {
		return d.bot(rng);
	}

	default Move.SwapWidow chooseSwap(TableView v) {
		Card take = null, give = null;
		for (Card c : v.widow()) {
			if (take == null || worth(c, v.trump()) > worth(take, v.trump())) {
				take = c;
			}
		}
		for (Card c : v.hand()) {
			if (give == null || worth(c, v.trump()) < worth(give, v.trump())) {
				give = c;
			}
		}
		boolean better = take != null && give != null && worth(take, v.trump()) > worth(give, v.trump());
		return better ? new Move.SwapWidow(v.seat(), give, take) : new Move.SwapWidow(v.seat(), null, null);
	}

	default boolean keeps(TableView v) {
		List<Card> unseen = DealSampler.unseen(v);
		double total = 0;
		for (Card c : unseen) {
			total += sureness(v, c);
		}
		return sureness(v, v.offered()) * unseen.size() >= total;
	}

	private static double sureness(TableView v, Card c) {
		return Math.abs(BidTable.chance(v, c) - 0.5);
	}

	static int worth(Card c, Suit trump) {
		return c.rank().strength() + (c.suit() == trump ? Rank.ACE.strength() + 1 : 0);
	}

	static Suit strongestSuit(List<Card> hand) {
		Suit best = Suit.SPADES;
		int bestWorth = -1;
		for (Suit s : Suit.values()) {
			int worth = 0;
			for (Card c : hand) {
				if (c.suit() == s) {
					worth += 10 + c.rank().strength();
				}
			}
			if (worth > bestWorth) {
				best = s;
				bestWorth = worth;
			}
		}
		return best;
	}

	double BELIEVABLE_REACH = 1.5;

	static boolean believable(TableView v, int bid) {
		double worth = 0;
		for (Card c : v.hand()) {
			worth += BidTable.chance(v, c);
		}
		return Math.abs(bid - worth) < BELIEVABLE_REACH;
	}

	double STRONG_TRUMP = 0.85;

	static boolean holdsAStrongTrump(TableView v) {
		for (Card c : v.hand()) {
			if (c.suit() == v.trump() && BidTable.chance(v, c) >= STRONG_TRUMP) {
				return true;
			}
		}
		return false;
	}

	static int neverZeroWithAStrongTrump(TableView v, int bid) {
		if (bid != 0 || v.trump() == null || !holdsAStrongTrump(v)) {
			return bid;
		}
		for (int b = 1; b <= v.handSize(); b++) {
			if (v.isLegalBid(b)) {
				return b;
			}
		}
		return bid;
	}
}
