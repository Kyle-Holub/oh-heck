package ohheck.table;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.Test;

import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;

public class TricksShownTest {

	private static final float STEP = 1 / 30f;

	private final TableFlow flow = new TableFlow();
	private final TricksShown shown = new TricksShown();
	private final Match m = Match.random(4, new Random(3), RuleSet.STANDARD);

	private void step(float time) {
		flow.update(STEP);
		shown.update(flow, time);
		if (flow.yourTurnToBid()) {
			flow.bid(m.isLegalBid(1) ? 1 : 0);
		} else if (flow.yourTurnToPlay()) {
			flow.play(m.legalPlays(Seating.YOU).get(0));
		}
	}

	private float playToFirstTrick() {
		flow.seat(Seating.of(4, 5, 6), -1, new Random(3));
		flow.start(m);
		float time = 0;
		while (flow.state() != TableState.TRICK) {
			step(time += STEP);
		}
		return time;
	}

	@Test
	public void aTrickShowsOnlyOnceItsCardsArrive() {
		float time = playToFirstTrick();
		int winner = m.lastTrickWinner();
		assertEquals(1, m.tricksWon(winner));
		assertEquals(0, shown.by(winner));
		while (!shown.landing(winner)) {
			assertTrue(flow.state() == TableState.TRICK);
			step(time += STEP);
		}
		assertEquals(1, shown.by(winner));
		assertEquals(0, shown.since(winner, time), 0);
		step(time += STEP);
		assertFalse("lands only once", shown.landing(winner));
	}

	@Test
	public void aGameTakenUpPartWayHasNothingLanding() {
		playToFirstTrick();
		int winner = m.lastTrickWinner();
		TableFlow later = new TableFlow();
		later.seat(Seating.of(4, 5, 6), -1, new Random(3));
		later.resume(m);
		TricksShown fresh = new TricksShown();
		fresh.update(later, 5);
		assertEquals(1, fresh.by(winner));
		assertFalse(fresh.landing(winner));
	}

	@Test
	public void nobodyWearsTheCrownUntilAHandIsScored() {
		playToFirstTrick();
		int crowns = 0;
		for (int seat = 0; seat < m.players(); seat++) {
			crowns += LeaderCrown.leads(m, seat, m.handsScored() > 0) ? 1 : 0;
		}
		assertEquals(0, crowns);
	}
}
