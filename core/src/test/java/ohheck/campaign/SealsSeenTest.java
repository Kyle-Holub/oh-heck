package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Set;

import org.junit.Test;

public class SealsSeenTest {

	@Test
	public void aNewSealIsStampedOnceAndTheLooksItUnlocksAreHandedOverOnce() {
		Campaign progress = new Campaign();
		SealsSeen seen = new SealsSeen();
		seen.look(progress, Chapter.ONE);
		assertEquals(-1, seen.stampNew(progress, Chapter.ONE));
		progress.win(Chapter.ONE, Stage.TABLE);
		assertEquals(0, seen.stampNew(progress, Chapter.ONE));
		assertEquals(-1, seen.stampNew(progress, Chapter.ONE));
		progress.solve(TrickShots.of(Chapter.ONE).get(0).id);
		assertEquals(1, seen.stampNew(progress, Chapter.ONE));
		assertTrue(seen.takeUnlocked().isEmpty());
		progress.win(Chapter.ONE, Stage.DUEL);
		assertEquals(TrickShots.of(Chapter.ONE).size() + 1, seen.stampNew(progress, Chapter.ONE));
		assertEquals(Set.of(Cosmetic.Part.FELT, Cosmetic.Part.BACK), seen.takeUnlocked());
		assertTrue("handed over once", seen.takeUnlocked().isEmpty());
	}

	@Test
	public void aChapterNeverLookedAtCountsItsSealsAsSeen() {
		Campaign progress = new Campaign();
		progress.win(Chapter.TWO, Stage.TABLE);
		SealsSeen seen = new SealsSeen();
		assertEquals(-1, seen.stampNew(progress, Chapter.TWO));
		seen.lookFirstTime(progress, Chapter.TWO);
		progress.win(Chapter.TWO, Stage.FINAL);
		assertEquals(TrickShots.of(Chapter.TWO).size() + 1, seen.stampNew(progress, Chapter.TWO));
	}
}
