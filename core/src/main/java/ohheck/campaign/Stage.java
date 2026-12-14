package ohheck.campaign;

import ohheck.players.Seating;

/*
 * The games of a chapter: its table, the second table played under the champion's rule (chapter 1), the final table
 * where the champion sits in, its three-handed game once last place has left (chapter 1), and the duel.
 */
public enum Stage {
	TABLE("tables", "The table", Seating.SEATS), SECOND("seconds", "Table 2", Seating.SEATS),
	FINAL("finals", "The final table", Seating.SEATS), TRIO("trios", "The final three", Seating.TRIO_SEATS),
	DUEL("duels", "The showdown", Seating.DUEL_SEATS);

	public final String key, title;
	public final int seats;

	Stage(String key, String title, int seats) {
		this.key = key;
		this.title = title;
		this.seats = seats;
	}
}
