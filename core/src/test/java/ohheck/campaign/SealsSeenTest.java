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
		progress.place(Chapter.TWO, Stage.TABLE, 3);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		assertEquals(1, seen.freshSeals());
		assertFalse(seen.takeNew(progress, Chapter.TWO));
		progress.solve(TrickShots.of(Chapter.TWO).get(0).id);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		assertEquals(1 << progress.firstPuzzleSeal(Chapter.TWO), seen.freshSeals());
		assertTrue(seen.takeUnlocked().isEmpty());
		progress.meet(TableChallenge.BIG_BID);
		progress.meet(TableChallenge.CLEAN_SWEEP);
		progress.winThrough(Chapter.TWO, Stage.DUEL);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		assertEquals(12, progress.seals(Chapter.TWO));
		assertEquals(Set.of(Cosmetic.Part.FELT), seen.takeUnlocked());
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
		assertEquals(Chapter.ONE.doors().indexOf(Door.SECOND), seen.freshDoor());
	}

	@Test
	public void sealsWaitingForTheirDoorsAreNeverHandedToAnotherChapter() {
		Campaign progress = new Campaign();
		SealsSeen seen = new SealsSeen();
		seen.look(progress, Chapter.ONE);
		progress.place(Chapter.ONE, Stage.TABLE, 2);
		assertTrue(seen.takeNew(progress, Chapter.ONE));
		assertEquals(0, seen.takeHallSeals(Chapter.TWO));
		assertEquals(-1, seen.takeHallDoor(Chapter.TWO));
		assertEquals(0b11, seen.takeHallSeals(Chapter.ONE));
		assertEquals(Chapter.ONE.doors().indexOf(Door.SECOND), seen.takeHallDoor(Chapter.ONE));
		assertEquals("handed over once", 0, seen.takeHallSeals(Chapter.ONE));
		assertEquals("handed over once", -1, seen.takeHallDoor(Chapter.ONE));
	}

	@Test
	public void eachOfTheFirstTwoTablesOpensItsPairOfFlourishes() {
		Campaign progress = new Campaign();
		SealsSeen seen = new SealsSeen();
		seen.look(progress, Chapter.ONE);
		progress.place(Chapter.ONE, Stage.TABLE, 4);
		assertTrue(seen.takeNew(progress, Chapter.ONE));
		assertEquals(0b0011, seen.freshPuzzles());
		progress.place(Chapter.ONE, Stage.SECOND, 4);
		assertTrue(seen.takeNew(progress, Chapter.ONE));
		assertEquals(0b1100, seen.freshPuzzles());
		assertFalse(seen.takeNew(progress, Chapter.ONE));
		assertEquals(0, seen.freshPuzzles());
	}

	@Test
	public void playingATableDropsTheNextDoorsPadlock() {
		Campaign progress = new Campaign();
		SealsSeen seen = new SealsSeen();
		seen.look(progress, Chapter.ONE);
		progress.place(Chapter.ONE, Stage.TABLE, 4);
		assertTrue(seen.takeNew(progress, Chapter.ONE));
		assertEquals(0, seen.freshSeals());
		assertEquals(Chapter.ONE.doors().indexOf(Door.SECOND), seen.freshDoor());
	}

	@Test
	public void aChapterNeverLookedAtCountsItsSealsAsSeen() {
		Campaign progress = new Campaign();
		progress.winThrough(Chapter.ONE, Stage.DUEL);
		progress.place(Chapter.TWO, Stage.TABLE, 1);
		SealsSeen seen = new SealsSeen();
		assertFalse(seen.takeNew(progress, Chapter.TWO));
		seen.lookFirstTime(progress, Chapter.TWO);
		progress.meet(TableChallenge.BIG_BID);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		assertEquals(1 << Campaign.PLACE_SEALS, seen.freshSeals());
	}

	@Test
	public void whatWaitsForTheDoorsSurvivesAFlourishPlayedFirst() {
		Campaign progress = new Campaign();
		progress.winThrough(Chapter.ONE, Stage.DUEL);
		SealsSeen seen = new SealsSeen();
		seen.look(progress, Chapter.TWO);
		progress.meet(TableChallenge.BIG_BID);
		progress.meet(TableChallenge.CLEAN_SWEEP);
		progress.winThrough(Chapter.TWO, Stage.DUEL);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		int waiting = seen.freshSeals();
		assertFalse("backing out of a Flourish brings nothing new", seen.takeNew(progress, Chapter.TWO));
		assertFalse("nor does a look at another chapter", seen.takeNew(progress, Chapter.ONE));
		progress.solve(TrickShots.of(Chapter.TWO).get(0).id);
		assertTrue(seen.takeNew(progress, Chapter.TWO));
		assertEquals(waiting, seen.takeHallSeals(Chapter.TWO));
		assertTrue(seen.takeUnlocked().contains(Cosmetic.Part.FELT));
	}
}
