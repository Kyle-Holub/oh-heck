package ohheck.table;

import java.util.Arrays;

import ohheck.players.Seating;
import ohheck.rules.Match;

/*
 * How many tricks each placard shows, and when the newest landed there: a trick counts on its winner's placard only once its
 * cards arrive. A game taken up part way starts with its tricks already in place.
 */
final class TricksShown {

	private static final float LONG_AGO = -99;

	private final int[] shown = new int[Seating.SEATS];
	private final float[] landedAt = new float[Seating.SEATS];
	private final boolean[] landing = new boolean[Seating.SEATS];
	private Match of;

	TricksShown() {
		Arrays.fill(landedAt, LONG_AGO);
	}

	void update(TableFlow flow, float time) {
		Match m = flow.match();
		boolean sameGame = m == of;
		of = m;
		boolean onItsWay = flow.state() == TableState.TRICK && flow.stateTime() < TrickView.TRICK_PAUSE;
		for (int seat = 0; seat < m.players(); seat++) {
			int now = m.tricksWon(seat) - (onItsWay && m.lastTrickWinner() == seat ? 1 : 0);
			landing[seat] = sameGame && now > shown[seat];
			if (landing[seat]) {
				landedAt[seat] = time;
			}
			shown[seat] = now;
		}
	}

	int by(int seat) {
		return shown[seat];
	}

	boolean landing(int seat) {
		return landing[seat];
	}

	float since(int seat, float time) {
		return time - landedAt[seat];
	}
}
