package ohheck.campaign;

import ohheck.players.Seating;
import ohheck.rules.Match;

/*
 * A goal set at one of chapter 1's tables, worth a seal once met: made bids at Table 1, a bid doubled by momentum at
 * Table 2, and the champion set at the final table. Each counts from the hands already scored, so the same count
 * shows the goal's progress during the game and decides it at the end.
 */
public enum TableChallenge {
	BIDS_MADE(Stage.TABLE, 5), DOUBLED_BID(Stage.SECOND, 1), CHAMPION_SET(Stage.FINAL, 1);

	public final Stage stage;
	public final int needed;

	TableChallenge(Stage stage, int needed) {
		this.stage = stage;
		this.needed = needed;
	}

	public static TableChallenge at(Chapter c, Stage s) {
		if (!c.openHands()) {
			return null;
		}
		for (TableChallenge t : values()) {
			if (t.stage == s) {
				return t;
			}
		}
		return null;
	}

	public static TableChallenge on(Chapter c, Door d) {
		return d.first() == null ? null : at(c, d.first());
	}

	public String goal(Chapter c) {
		return switch (this) {
		case BIDS_MADE -> "Make " + needed + " bids";
		case DOUBLED_BID -> "Score a doubled bid";
		case CHAMPION_SET -> "Set " + c.champion().name;
		};
	}

	public String counted(Chapter c) {
		return switch (this) {
		case BIDS_MADE -> "Bids made";
		case DOUBLED_BID -> "Doubled bids";
		case CHAMPION_SET -> c.champion().name + " set";
		};
	}

	public int count(Match m) {
		return switch (this) {
		case BIDS_MADE -> handsMade(m, Seating.YOU);
		case DOUBLED_BID -> doubled(m);
		case CHAMPION_SET -> m.handsScored() - handsMade(m, Chapter.CHAMPION_SEAT);
		};
	}

	public boolean met(Match m) {
		return count(m) >= needed;
	}

	private static int handsMade(Match m, int seat) {
		int made = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			made += m.bidInHand(seat, hand) == m.tricksInHand(seat, hand) ? 1 : 0;
		}
		return made;
	}

	private static int doubled(Match m) {
		int running = 0, doubled = 0;
		for (int hand = 0; hand < m.handsScored(); hand++) {
			boolean made = m.bidInHand(Seating.YOU, hand) == m.tricksInHand(Seating.YOU, hand);
			doubled += made && running >= 2 ? 1 : 0;
			running = made ? running + 1 : 0;
		}
		return doubled;
	}
}
