package ohheck.players;

import ohheck.rules.Match;

/* Plays a game on with bots: one for every seat, or one shared by them all. */
public final class BotGame {

	private BotGame() {
	}

	public static void step(Match m, Bot... bots) {
		if (m.phase() == Match.Phase.HAND_OVER) {
			m.nextHand();
		} else {
			int s = m.currentSeat();
			m.apply(bots[s % bots.length].chooseMove(m.view(s)));
		}
	}

	public static boolean playHand(Match m, Bot... bots) {
		if (m.phase() == Match.Phase.HAND_OVER) {
			m.nextHand();
		}
		while (m.phase() != Match.Phase.HAND_OVER && m.phase() != Match.Phase.GAME_OVER) {
			step(m, bots);
		}
		return m.phase() == Match.Phase.HAND_OVER;
	}

	public static void finish(Match m, Bot... bots) {
		while (m.phase() != Match.Phase.GAME_OVER) {
			step(m, bots);
		}
	}
}
