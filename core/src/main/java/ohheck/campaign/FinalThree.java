package ohheck.campaign;

import ohheck.players.Seating;
import ohheck.rules.Match;

/*
 * Who leaves chapter 1's final table and who plays on three-handed: the lowest score leaves. Tied for last, a
 * computer player leaves before you, so you go out only when you finish last alone.
 */
public final class FinalThree {

	private FinalThree() {
	}

	public static int leaving(Match m) {
		int out = Seating.YOU;
		for (int s = 1; s < m.players(); s++) {
			if (m.score(s) < m.score(out) || out == Seating.YOU && m.score(s) == m.score(out)) {
				out = s;
			}
		}
		return out;
	}

	public static Seating staying(Seating four, int out) {
		int[] ids = new int[Seating.TRIO_SEATS - 1];
		int at = 0;
		for (int s = 1; s < four.players(); s++) {
			if (s != out) {
				ids[at++] = four.idAt(s);
			}
		}
		return Seating.of(ids);
	}
}
