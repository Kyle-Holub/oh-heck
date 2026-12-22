package ohheck.campaign;

import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;

/*
 * A goal set at one of a chapter's tables, worth a seal once met. Each counts from the hands already scored, so the
 * same count shows the goal's progress during the game and decides it at the end. A strong finish counts only the
 * last three hands the game deals before any sudden death; a widow counts only when the next hand deals one.
 */
public enum TableChallenge {
	BIDS_MADE(Chapter.ONE, Stage.TABLE, 5), DOUBLED_BID(Chapter.ONE, Stage.SECOND, 1), CHAMPION_SET(Chapter.ONE, Stage.FINAL, 1),
	BIG_BID(Chapter.TWO, Stage.TABLE, 1), CLEAN_SWEEP(Chapter.TWO, Stage.SECOND, 1), OUTBID(Chapter.TWO, Stage.FINAL, 1),
	ZERO_BIDS(Chapter.THREE, Stage.TABLE, 2), IN_A_ROW(Chapter.THREE, Stage.SECOND, 4), STRONG_FINISH(Chapter.THREE, Stage.FINAL, 3),
	SUMMIT(Chapter.FOUR, Stage.TABLE, 1), WIDOWS(Chapter.FOUR, Stage.SECOND, 2), BELL_LEAD(Chapter.FOUR, Stage.FINAL, 1);

	private static final int BIG = 4, SWEEP_CARDS = 3, WIDOW_CARDS = 2;

	public final Chapter chapter;
	public final Stage stage;
	public final int needed;

	TableChallenge(Chapter chapter, Stage stage, int needed) {
		this.chapter = chapter;
		this.stage = stage;
		this.needed = needed;
	}

	public static TableChallenge at(Chapter c, Stage s) {
		for (TableChallenge t : values()) {
			if (t.chapter == c && t.stage == s) {
				return t;
			}
		}
		return null;
	}

	public static TableChallenge on(Chapter c, Door d) {
		return at(c, d.first());
	}

	public String goal(Chapter c) {
		return switch (this) {
		case BIDS_MADE -> "Make " + needed + " bids";
		case DOUBLED_BID -> "Score a doubled bid";
		case CHAMPION_SET -> "Set " + c.champion().name;
		case BIG_BID -> "Make a bid of " + BIG + "+";
		case CLEAN_SWEEP -> "Bid and win every trick";
		case OUTBID -> "Outbid " + c.champion().name;
		case ZERO_BIDS -> "Make " + needed + " zero bids";
		case IN_A_ROW -> "Make " + needed + " bids in a row";
		case STRONG_FINISH -> "Make the last " + needed + " bids";
		case SUMMIT -> "Make the " + c.rules(stage).mostCards + "-card bid";
		case WIDOWS -> "Win the widow " + (needed == 2 ? "twice" : needed + " times");
		case BELL_LEAD -> "Lead after hand " + c.rules(stage).mostCards;
		};
	}

	public String counted(Chapter c) {
		return switch (this) {
		case BIDS_MADE -> "Bids made";
		case DOUBLED_BID -> "Doubled bids";
		case CHAMPION_SET -> c.champion().name + " set";
		case BIG_BID -> "Big bids made";
		case CLEAN_SWEEP -> "Hands of " + SWEEP_CARDS + "+ cards";
		case OUTBID -> c.champion().name + " outbid";
		case ZERO_BIDS -> "Zeros made";
		case IN_A_ROW -> "Best run";
		case STRONG_FINISH -> "Last hands made";
		case SUMMIT -> c.rules(stage).mostCards + "-card bid made";
		case WIDOWS -> "Widows won";
		case BELL_LEAD -> "Led after hand " + c.rules(stage).mostCards;
		};
	}

	public int count(Match m) {
		return switch (this) {
		case BIDS_MADE -> handsMade(m, Seating.YOU);
		case DOUBLED_BID -> doubled(m);
		case CHAMPION_SET -> m.handsScored() - handsMade(m, Chapter.CHAMPION_SEAT);
		case BIG_BID -> madeWith(m, BIG, 0);
		case CLEAN_SWEEP -> sweeps(m);
		case OUTBID -> outbids(m);
		case ZERO_BIDS -> zeros(m);
		case IN_A_ROW -> bestRun(m);
		case STRONG_FINISH -> finish(m);
		case SUMMIT -> madeWith(m, 0, m.rules().mostCards);
		case WIDOWS -> widows(m);
		case BELL_LEAD -> ledAtBell(m) ? 1 : 0;
		};
	}

	public boolean met(Match m) {
		return count(m) >= needed;
	}

	private static boolean made(Match m, int seat, int hand) {
		return m.bidInHand(seat, hand) == m.tricksInHand(seat, hand);
	}

	private static int handsMade(Match m, int seat) {
		int n = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			n += made(m, seat, hand) ? 1 : 0;
		}
		return n;
	}

	private static int doubled(Match m) {
		int running = 0, doubled = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			boolean made = made(m, Seating.YOU, hand);
			running = made ? running % Match.PAID + 1 : 0;
			doubled += running == Match.PAID ? 1 : 0;
		}
		return doubled;
	}

	private static int madeWith(Match m, int leastBid, int cards) {
		int n = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			boolean sized = cards == 0 || m.rules().handSize(hand) == cards;
			n += sized && m.bidInHand(Seating.YOU, hand) >= leastBid && made(m, Seating.YOU, hand) ? 1 : 0;
		}
		return n;
	}

	private static int sweeps(Match m) {
		int n = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			int cards = m.rules().handSize(hand);
			n += cards >= SWEEP_CARDS && m.bidInHand(Seating.YOU, hand) == cards && made(m, Seating.YOU, hand) ? 1 : 0;
		}
		return n;
	}

	private static int outbids(Match m) {
		int n = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			boolean higher = m.bidInHand(Seating.YOU, hand) > m.bidInHand(Chapter.CHAMPION_SEAT, hand);
			n += higher && made(m, Seating.YOU, hand) ? 1 : 0;
		}
		return n;
	}

	private static int zeros(Match m) {
		int n = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			n += m.bidInHand(Seating.YOU, hand) == 0 && made(m, Seating.YOU, hand) ? 1 : 0;
		}
		return n;
	}

	private static int bestRun(Match m) {
		int running = 0, best = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			running = made(m, Seating.YOU, hand) ? running + 1 : 0;
			best = Math.max(best, running);
		}
		return best;
	}

	private int finish(Match m) {
		int last = m.rules().numberOfHands(), n = 0;
		for (int hand = last - needed; hand < Math.min(last, m.handsScored()); hand++) {
			if (!made(m, Seating.YOU, hand)) {
				return 0;
			}
			n++;
		}
		return n;
	}

	private static int widows(Match m) {
		RuleSet r = m.rules();
		int n = 0;
		for (int hand = 0; hand + 1 < Math.min(m.handsScored(), r.numberOfHands()); hand++) {
			boolean dealt = r.handSize(hand + 1) * m.players() + 1 + WIDOW_CARDS <= r.deckSize();
			n += dealt && m.widowTakenAfter(hand) == Seating.YOU ? 1 : 0;
		}
		return n;
	}

	private static boolean ledAtBell(Match m) {
		int bell = m.rules().mostCards - 1;
		if (m.handsScored() <= bell) {
			return false;
		}
		int[] totals = new int[m.players()];
		for (int hand = 0; hand <= bell; hand++) {
			for (int seat = 0; seat < m.players(); seat++) {
				totals[seat] += m.pointsInHand(seat, hand);
			}
		}
		for (int seat = 0; seat < m.players(); seat++) {
			if (totals[seat] > totals[Seating.YOU]) {
				return false;
			}
		}
		return true;
	}
}
