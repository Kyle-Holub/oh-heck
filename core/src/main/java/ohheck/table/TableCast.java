package ohheck.table;

import ohheck.campaign.PracticeRound;
import ohheck.players.Seating;

/*
 * Who is at the table and what to call them: the players' names, or in the practice round just where each sits
 * (left, across, right), with the computer players' placards left blank, or at a trick shot where each sits but the
 * champion, named in brackets. It also says what kind of table this is.
 */
final class TableCast {

	private final Seating players;
	private final TableKind kind;
	private final int championId;
	private int dealsSeat = -1;
	private String deals;

	TableCast(Seating players, TableKind kind, int championId) {
		this.players = players;
		this.kind = kind;
		this.championId = championId;
	}

	String name(int seat) {
		if (kind == TableKind.PRACTICE) {
			return Seating.position(seat);
		}
		if (seat == Seating.YOU) {
			return "You";
		}
		if (kind == TableKind.TRICK_SHOT) {
			return players.at(seat).id == championId ? "(" + players.at(seat).name + ")" : Seating.position(seat);
		}
		return players.at(seat).name;
	}

	String deals(int seat) {
		if (dealsSeat != seat) {
			dealsSeat = seat;
			deals = dealsLine(seat);
		}
		return deals;
	}

	private String dealsLine(int seat) {
		if (seat == Seating.YOU) {
			return "You deal";
		}
		return (practice() ? PracticeRound.position(seat) : name(seat)) + " deals";
	}

	String placardName(int seat) {
		return practice() && seat != Seating.YOU ? "" : name(seat);
	}

	boolean custom() {
		return kind == TableKind.CUSTOM;
	}

	boolean practice() {
		return kind == TableKind.PRACTICE;
	}

	boolean campaign() {
		return kind.campaign();
	}

	boolean trickShot() {
		return kind == TableKind.TRICK_SHOT;
	}
}
