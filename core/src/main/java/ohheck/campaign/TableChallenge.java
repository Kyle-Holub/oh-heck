package ohheck.campaign;

import java.util.function.IntPredicate;

import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;

/*
 * A goal set at one of a chapter's tables, worth a seal once met. Each counts from the hands already scored, so the
 * same count shows the goal's progress during the game and decides it at the end. A strong finish counts only the
 * last three hands the game deals before any sudden death; a widow counts only when the next hand deals one.
 */
public enum TableChallenge {
	BIDS_MADE(Chapter.ONE, Stage.TABLE, 5), DOUBLED_BID(Chapter.ONE, Stage.SECOND, 1), ONLY_ONE(Chapter.ONE, Stage.FINAL, 1),
	BIG_BID(Chapter.TWO, Stage.TABLE, 1), CLEAN_SWEEP(Chapter.TWO, Stage.SECOND, 1), OUTBID(Chapter.TWO, Stage.FINAL, 1),
	ZERO_BIDS(Chapter.THREE, Stage.TABLE, 2), IN_A_ROW(Chapter.THREE, Stage.SECOND, 4), STRONG_FINISH(Chapter.THREE, Stage.FINAL, 3),
	SUMMIT(Chapter.FOUR, Stage.TABLE, 1), WIDOWS(Chapter.FOUR, Stage.SECOND, 2), BELL_LEAD(Chapter.FOUR, Stage.FINAL, 1);

	private static final int BIG = 4, SWEEP_CARDS = 3;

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
		return d.stages.isEmpty() ? null : at(c, d.first());
	}

	public String goal() {
		return switch (this) {
		case BIDS_MADE -> "Make " + needed + " bids";
		case DOUBLED_BID -> "Score a doubled bid";
		case ONLY_ONE -> "Be the only one not set";
		case BIG_BID -> "Make a bid of " + BIG + "+";
		case CLEAN_SWEEP -> "Bid and win every trick";
		case OUTBID -> "Outbid " + chapter.champion().name;
		case ZERO_BIDS -> "Make " + needed + " zero bids";
		case IN_A_ROW -> "Make " + needed + " bids in a row";
		case STRONG_FINISH -> "Make the last " + needed + " bids";
		case SUMMIT -> "Make the " + chapter.rules(stage).mostCards + "-card bid";
		case WIDOWS -> "Win the widow " + (needed == 2 ? "twice" : needed + " times");
		case BELL_LEAD -> "Lead after hand " + chapter.rules(stage).mostCards;
		};
	}

	public String counted() {
		return switch (this) {
		case BIDS_MADE -> "Bids made";
		case DOUBLED_BID -> "Doubled bids";
		case ONLY_ONE -> "Only one not set";
		case BIG_BID -> "Big bids made";
		case CLEAN_SWEEP -> "Hands of " + SWEEP_CARDS + "+ cards";
		case OUTBID -> chapter.champion().name + " outbid";
		case ZERO_BIDS -> "Zeros made";
		case IN_A_ROW -> "Best run";
		case STRONG_FINISH -> "Last hands made";
		case SUMMIT -> chapter.rules(stage).mostCards + "-card bid made";
		case WIDOWS -> "Widows won";
		case BELL_LEAD -> "Led after hand " + chapter.rules(stage).mostCards;
		};
	}

	public int count(Match m) {
		return switch (this) {
		case BIDS_MADE -> handsMade(m, hand -> true);
		case DOUBLED_BID -> doubled(m);
		case ONLY_ONE -> handsMade(m, hand -> allOthersSet(m, hand));
		case BIG_BID -> handsMade(m, hand -> m.bidInHand(Seating.YOU, hand) >= BIG);
		case CLEAN_SWEEP -> handsMade(m, hand -> swept(m, hand));
		case OUTBID -> handsMade(m, hand -> m.bidInHand(Seating.YOU, hand) > m.bidInHand(Chapter.CHAMPION_SEAT, hand));
		case ZERO_BIDS -> handsMade(m, hand -> m.bidInHand(Seating.YOU, hand) == 0);
		case IN_A_ROW -> bestRun(m);
		case STRONG_FINISH -> finish(m);
		case SUMMIT -> handsMade(m, hand -> m.rules().handSize(hand) == m.rules().mostCards);
		case WIDOWS -> hands(m, hand -> wonWidow(m, hand));
		case BELL_LEAD -> ledAtBell(m) ? 1 : 0;
		};
	}

	public boolean met(Match m) {
		return count(m) >= needed;
	}

	private static boolean made(Match m, int seat, int hand) {
		return m.bidInHand(seat, hand) == m.tricksInHand(seat, hand);
	}

	private static int hands(Match m, IntPredicate counts) {
		int n = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			n += counts.test(hand) ? 1 : 0;
		}
		return n;
	}

	private static int handsMade(Match m, IntPredicate also) {
		return hands(m, hand -> made(m, Seating.YOU, hand) && also.test(hand));
	}

	private static boolean allOthersSet(Match m, int hand) {
		for (int seat = 0; seat < m.players(); seat++) {
			if (seat != Seating.YOU && made(m, seat, hand)) {
				return false;
			}
		}
		return true;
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

	private static boolean swept(Match m, int hand) {
		int cards = m.rules().handSize(hand);
		return cards >= SWEEP_CARDS && m.bidInHand(Seating.YOU, hand) == cards;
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

	private static boolean wonWidow(Match m, int hand) {
		RuleSet r = m.rules();
		boolean dealt = hand + 1 < Math.min(m.handsScored(), r.numberOfHands())
				&& r.handSize(hand + 1) * m.players() + 1 + RuleSet.WIDOW_CARDS <= r.deckSize();
		return dealt && m.widowTakenAfter(hand) == Seating.YOU;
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
