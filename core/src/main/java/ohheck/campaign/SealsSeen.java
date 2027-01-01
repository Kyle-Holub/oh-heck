package ohheck.campaign;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/*
 * Which of each chapter's seals and doors the player has already seen, so that coming back to a chapter's hall with
 * new seals stamps them down and a newly opened door drops its padlock, and which parts of the chapter's look the new
 * seals unlocked. A chapter never looked at counts everything as seen. Each chapter is kept as a mask: its seals, in
 * the hall's order, then whether it is cleared, then which of its doors after the first are open, then which of its
 * puzzles are open. What is new in the hall waits, with its chapter, until that chapter's doors are turned to, and the
 * looks unlocked wait until they are shown.
 */
public final class SealsSeen {

	private final int[] seen = new int[Chapter.values().length];
	private final Set<Cosmetic.Part> unlocked = EnumSet.noneOf(Cosmetic.Part.class);
	private int freshSeals, freshDoor = -1, freshPuzzles;
	private Chapter hallOf;
	private int hallSeals, hallDoor = -1;

	public SealsSeen() {
		Arrays.fill(seen, -1);
	}

	public void look(Campaign progress, Chapter c) {
		seen[c.ordinal()] = mask(progress, c);
	}

	public void lookFirstTime(Campaign progress, Chapter c) {
		if (seen[c.ordinal()] < 0) {
			look(progress, c);
		}
	}

	public boolean takeNew(Campaign progress, Chapter c) {
		int was = seen[c.ordinal()], now = mask(progress, c);
		seen[c.ordinal()] = now;
		int fresh = was < 0 ? 0 : now & ~was, seals = Campaign.maxSeals(c), sealBits = (1 << seals) - 1;
		freshSeals = fresh & sealBits;
		freshDoor = Integer.numberOfTrailingZeros(fresh >>> (seals + 1));
		freshDoor = freshDoor < Door.IN_ORDER.size() ? freshDoor : -1;
		freshPuzzles = fresh >>> (seals + 1 + Door.IN_ORDER.size());
		if (freshSeals == 0 && freshDoor < 0 && freshPuzzles == 0) {
			return false;
		}
		if (hallOf != c) {
			waitFor(c);
		}
		hallSeals |= freshSeals & ((1 << progress.firstPuzzleSeal(c)) - 1);
		hallDoor = freshDoor >= 0 ? freshDoor : hallDoor;
		if (freshSeals != 0) {
			unlock(c, Integer.bitCount(was & sealBits), (was & 1 << seals) != 0, Integer.bitCount(now & sealBits), (now & 1 << seals) != 0);
		}
		return true;
	}

	private void waitFor(Chapter c) {
		hallOf = c;
		hallSeals = 0;
		hallDoor = -1;
		unlocked.clear();
	}

	private void unlock(Chapter c, int sealsBefore, boolean clearedBefore, int sealsNow, boolean clearedNow) {
		for (Cosmetic.Part part : Cosmetic.Part.values()) {
			if (!part.wonWith(c, sealsBefore, clearedBefore) && part.wonWith(c, sealsNow, clearedNow)) {
				unlocked.add(part);
			}
		}
	}

	public int freshSeals() {
		return freshSeals;
	}

	public int freshDoor() {
		return freshDoor;
	}

	public int freshPuzzles() {
		return freshPuzzles;
	}

	public int takeHallSeals(Chapter c) {
		int taken = c == hallOf ? hallSeals : 0;
		hallSeals -= taken;
		return taken;
	}

	public int takeHallDoor(Chapter c) {
		if (c != hallOf) {
			return -1;
		}
		int taken = hallDoor;
		hallDoor = -1;
		return taken;
	}

	public void forgetHall() {
		hallOf = null;
	}

	public Set<Cosmetic.Part> takeUnlocked() {
		Set<Cosmetic.Part> taken = unlocked.isEmpty() ? Set.of() : EnumSet.copyOf(unlocked);
		unlocked.clear();
		return taken;
	}

	private static int mask(Campaign progress, Chapter c) {
		int mask = 0, seals = Campaign.maxSeals(c);
		for (int i = 0; i < seals; i++) {
			mask |= progress.sealWon(c, i) ? 1 << i : 0;
		}
		mask |= progress.cleared(c) ? 1 << seals : 0;
		for (int d = 0; d < Door.IN_ORDER.size(); d++) {
			Door door = Door.IN_ORDER.get(d);
			mask |= d > 0 && progress.ready(c, door) ? 1 << (seals + 1 + d) : 0;
		}
		int puzzlesFrom = seals + 1 + Door.IN_ORDER.size();
		for (int p = 0; p < TrickShots.of(c).size(); p++) {
			mask |= progress.puzzleOpen(c, p) ? 1 << (puzzlesFrom + p) : 0;
		}
		return mask;
	}
}
