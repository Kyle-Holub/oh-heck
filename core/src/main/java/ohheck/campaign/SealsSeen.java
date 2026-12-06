package ohheck.campaign;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/*
 * Which of each chapter's seals the player has already seen stamped, so that coming back to a chapter's hall with a
 * new one stamps it down, and which parts of the chapter's look that new seal unlocked. A chapter never looked at
 * counts its seals as seen.
 */
public final class SealsSeen {

	private final int[] seen = new int[Chapter.values().length];
	private final Set<Cosmetic.Part> unlocked = EnumSet.noneOf(Cosmetic.Part.class);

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

	public int stampNew(Campaign progress, Chapter c) {
		int was = seen[c.ordinal()], now = mask(progress, c);
		seen[c.ordinal()] = now;
		int fresh = was < 0 ? 0 : now & ~was;
		unlocked.clear();
		if (fresh == 0) {
			return -1;
		}
		int duel = 1 << (Campaign.SEALS - 1);
		for (Cosmetic.Part part : Cosmetic.Part.values()) {
			if (!part.wonWith(Integer.bitCount(was), (was & duel) != 0) && part.wonWith(Integer.bitCount(now), (now & duel) != 0)) {
				unlocked.add(part);
			}
		}
		return Integer.numberOfTrailingZeros(fresh);
	}

	public Set<Cosmetic.Part> takeUnlocked() {
		Set<Cosmetic.Part> taken = unlocked.isEmpty() ? Set.of() : EnumSet.copyOf(unlocked);
		unlocked.clear();
		return taken;
	}

	private static int mask(Campaign progress, Chapter c) {
		int mask = 0;
		for (int i = 0; i < Campaign.SEALS; i++) {
			mask |= progress.sealWon(c, i) ? 1 << i : 0;
		}
		return mask;
	}
}
