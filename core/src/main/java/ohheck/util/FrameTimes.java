package ohheck.util;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/*
 * How long frames take, for the readout and the report in Dev mode. A frame runs from when its work starts until the
 * next one is due, so time spent waiting for the graphics chip counts and a pause made on purpose between frames
 * doesn't; its work is only the game's own part. A frame over SLOW has missed its turn at 60 a second, and is counted
 * against the screen it left showing.
 */
public final class FrameTimes {

	static final long MS = 1000000, SLOW = 25 * MS, SECOND = 1000 * MS;
	private static final int RECENT_SECONDS = 5, LISTED = 30;

	private static final class SlowScreen {
		int count;
		long worst, itsWork;
	}

	private final Map<String, SlowScreen> slow = new HashMap<String, SlowScreen>();
	private final long[] worstOfSecond = new long[RECENT_SECONDS];
	private long started, worked, secondFrom, secondsWork, played, totalWork;
	private int frames, slowFrames, secondsFrames, second;
	private String readout = "";

	public void due(long now, Supplier<String> screen) {
		if (started > 0) {
			add(now - started, screen);
		}
	}

	public void starts(long now) {
		if (started == 0) {
			secondFrom = now;
			secondsFrames = 0;
			secondsWork = 0;
		} else if (now - secondFrom >= SECOND) {
			tellSecond(now - secondFrom);
			secondFrom = now;
		}
		started = now;
	}

	public void worked(long now) {
		worked = now - started;
	}

	public void interrupted() {
		started = 0;
	}

	private void add(long whole, Supplier<String> screen) {
		frames++;
		secondsFrames++;
		secondsWork += worked;
		totalWork += worked;
		worstOfSecond[second] = Math.max(worstOfSecond[second], whole);
		if (whole > SLOW) {
			slowFrames++;
			SlowScreen s = slow.computeIfAbsent(screen.get(), name -> new SlowScreen());
			s.count++;
			if (whole > s.worst) {
				s.worst = whole;
				s.itsWork = worked;
			}
		}
	}

	private void tellSecond(long length) {
		long worst = 0;
		for (long w : worstOfSecond) {
			worst = Math.max(worst, w);
		}
		readout = Math.round(secondsFrames * (double) SECOND / length) + " fps, work " + ms(secondsWork / secondsFrames) + ", worst " + ms(worst)
				+ ", slow " + slowFrames;
		played += length;
		secondsFrames = 0;
		secondsWork = 0;
		second = (second + 1) % RECENT_SECONDS;
		worstOfSecond[second] = 0;
	}

	public String readout() {
		return readout;
	}

	public String report() {
		StringBuilder sb = new StringBuilder();
		sb.append(String.format(Locale.US, "%.1f min, %d frames, %d slow (over %s), average work %s%n", played / (60.0 * SECOND), frames,
				slowFrames, ms(SLOW), ms(frames == 0 ? 0 : totalWork / frames)));
		List<Map.Entry<String, SlowScreen>> worstFirst = slow.entrySet().stream()
				.sorted((a, b) -> Long.compare(b.getValue().worst, a.getValue().worst)).limit(LISTED).collect(Collectors.toList());
		for (Map.Entry<String, SlowScreen> e : worstFirst) {
			SlowScreen s = e.getValue();
			sb.append(String.format(Locale.US, "%s: worst %s (work %s), %d slow%n", e.getKey(), ms(s.worst), ms(s.itsWork), s.count));
		}
		return sb.toString();
	}

	private static String ms(long ns) {
		return Math.round(ns / (double) MS) + " ms";
	}
}
