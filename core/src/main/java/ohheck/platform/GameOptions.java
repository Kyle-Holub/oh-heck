package ohheck.platform;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import ohheck.records.GameLog;

/*
 * How a launcher runs the game; the defaults are normal play. A seed makes every random stream repeatable: each asks
 * random(seed, salt) with its own salt, so the streams differ from one another but not from run to run.
 */
public final class GameOptions {

	public Long seed = null;

	public boolean persist = true;

	public String device = "Computer";

	public GameLog log;

	public boolean autoplayHuman = false;

	public float speed = 1f;

	public float fixedStep = 0f;

	public boolean grain = true;

	public Set<Integer> skipHands = new HashSet<Integer>();

	public FrameListener frameListener = null;

	public static Random random(Long seed, long salt) {
		return seed == null ? new Random() : new Random(seed * 0x9E3779B97F4A7C15L ^ salt);
	}

	public boolean drawsNextFrame() {
		return frameListener == null || frameListener.drawsNextFrame();
	}

	public interface FrameListener {
		void onFrame(String state);

		boolean drawsNextFrame();
	}
}
