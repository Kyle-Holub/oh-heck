package ohheck.campaign;

import ohheck.players.Seating;
import ohheck.rules.Match;

/*
 * Who leaves a chapter's final table and who plays on three-handed: the lowest score leaves. Tied for last, a
 * computer player leaves before you, so you go out only when you finish last alone. A forced win sends out the
 * lowest computer player. Playing on is set aside for now: while PLAYED is off, the final table ends the sitting.
 */
public final class FinalThree {

	public static final boolean PLAYED = false;

	private FinalThree() {
	}

	public static int leaving(Match m) {
		int rival = lowestRival(m);
		return m.score(Seating.YOU) < m.score(rival) ? Seating.YOU : rival;
	}

	public static int lowestRival(Match m) {
		int out = Seating.YOU + 1;
		for (int s = out + 1; s < m.players(); s++) {
			if (m.score(s) < m.score(out)) {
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
