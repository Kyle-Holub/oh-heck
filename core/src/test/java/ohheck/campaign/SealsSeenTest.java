package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Set;

import org.junit.Test;

public class SealsSeenTest {

	@Test
	public void newSealsAreStampedOnceAndTheLooksTheyUnlockAreHandedOverOnce() {
		Campaign progress = new Campaign();
		progress.winThrough(Chapter.ONE, Stage.DUEL);
		SealsSeen seen = new SealsSeen();
		seen.look(progress, Chapter.TWO);
		assertFalse(seen.takeNew(progress, Chapter.TWO));
		progress.win(Chapter.TWO, Stage.TABLE);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		assertEquals(1, seen.freshSeals());
		assertFalse(seen.takeNew(progress, Chapter.TWO));
		progress.solve(TrickShots.of(Chapter.TWO).get(0).id);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		assertEquals(1 << 1, seen.freshSeals());
		assertTrue(seen.takeUnlocked().isEmpty());
		progress.winThrough(Chapter.TWO, Stage.DUEL);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		assertEquals(1 << 4 | 1 << 5, seen.freshSeals());
		assertEquals(Set.of(Cosmetic.Part.FELT, Cosmetic.Part.BACK), seen.takeUnlocked());
		assertTrue("handed over once", seen.takeUnlocked().isEmpty());
	}

	@Test
	public void aFinishStampsItsSealsTogether() {
		Campaign progress = new Campaign();
		SealsSeen seen = new SealsSeen();
		seen.look(progress, Chapter.ONE);
		progress.place(Chapter.ONE, Stage.TABLE, 2);
		assertTrue(seen.takeNew(progress, Chapter.ONE));
		assertEquals(0b11, seen.freshSeals());
		assertEquals(-1, seen.freshDoor());
	}

	@Test
	public void anOpenHandSolvedDropsItsDoorsPadlock() {
		Campaign progress = new Campaign();
		SealsSeen seen = new SealsSeen();
		progress.place(Chapter.ONE, Stage.TABLE, 3);
		seen.look(progress, Chapter.ONE);
		progress.solve(TrickShots.lock(Chapter.ONE, Door.SECOND).id);
		assertTrue(seen.takeNew(progress, Chapter.ONE));
		assertEquals(0, seen.freshSeals());
		assertEquals(Chapter.ONE.doors().indexOf(Door.SECOND), seen.freshDoor());
	}

	@Test
	public void aChapterNeverLookedAtCountsItsSealsAsSeen() {
		Campaign progress = new Campaign();
		progress.winThrough(Chapter.ONE, Stage.DUEL);
		progress.win(Chapter.TWO, Stage.TABLE);
		SealsSeen seen = new SealsSeen();
		assertFalse(seen.takeNew(progress, Chapter.TWO));
		seen.lookFirstTime(progress, Chapter.TWO);
		progress.win(Chapter.TWO, Stage.FINAL);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		assertEquals(1 << (TrickShots.of(Chapter.TWO).size() + 1), seen.freshSeals());
	}
}
