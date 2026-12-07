package ohheck.table;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GameEndTest {

	@Test
	public void aWinIsCardsThenFireworksThenTheScores() {
		GameEnd e = new GameEnd();
		e.start(true);
		assertFalse(e.update(0.5f, false));
		assertFalse(e.resultsShown(0.5f));
		assertTrue("fireworks as the cards go", e.update(2.0f, true));
		assertFalse("fireworks only once", e.update(2.1f, true));
		assertFalse(e.resultsShown(2.0f + GameEnd.FIREWORKS_FIRST - 0.01f));
		assertTrue(e.resultsShown(2.0f + GameEnd.FIREWORKS_FIRST));
	}

	@Test
	public void aLossShowsTheScoresSoonAfterTheCards() {
		GameEnd e = new GameEnd();
		e.start(false);
		assertFalse("no fireworks", e.update(1f, true));
		assertFalse(e.resultsShown(1f));
		assertTrue(e.resultsShown(1f + GameEnd.SCORES_AFTER_CARDS + 0.001f));
	}

	@Test
	public void aTapWhileTheCardsFallSkipsToTheScores() {
		GameEnd e = new GameEnd();
		e.start(false);
		e.update(0.5f, false);
		e.tap(0.6f);
		assertTrue(e.resultsShown(0.6f));
	}

	@Test
	public void nothingShowsBeforeAGameEnds() {
		GameEnd e = new GameEnd();
		assertFalse(e.resultsShown(100f));
		e.start(true);
		e.update(1f, true);
		e.reset();
		assertFalse(e.resultsShown(100f));
	}
}
