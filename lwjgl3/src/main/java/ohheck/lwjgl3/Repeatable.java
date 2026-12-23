package ohheck.lwjgl3;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;

/*
 * Makes the sparks and other chance effects fall the same way on every run. Their numbers start again as each state
 * is entered, so a change to one screen's effects leaves the screens after it alone.
 */
final class Repeatable {

	private static final long SEED = 20261201L;
	private static final RandomXS128 NUMBERS = new RandomXS128(SEED);

	private Repeatable() {
	}

	static void start() {
		MathUtils.random = NUMBERS;
	}

	static void enter(String state) {
		NUMBERS.setSeed(SEED ^ state.hashCode());
	}

	static long reached() {
		return NUMBERS.getState(0);
	}
}
