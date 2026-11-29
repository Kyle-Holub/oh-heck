package ohheck.table;

import ohheck.players.Seating;

/*
 * Who is at the table and what to call them: the players' names, or in the practice round just where each sits
 * (left, across, right), with the computer players' placards left blank. It also says whether this is practice or a
 * campaign table.
 */
final class TableCast {

	private static final String[] POSITIONS = { "You", "Left", "Across", "Right" };

	private final Seating players;
	private final boolean practice, campaign;

	TableCast(Seating players, boolean practice, boolean campaign) {
		this.players = players;
		this.practice = practice;
		this.campaign = campaign;
	}

	String name(int seat) {
		if (practice) {
			return POSITIONS[seat];
		}
		return seat == Seating.YOU ? "You" : players.at(seat).name;
	}

	String placardName(int seat) {
		return practice && seat != Seating.YOU ? "" : name(seat);
	}

	boolean practice() {
		return practice;
	}

	boolean campaign() {
		return campaign;
	}
}
