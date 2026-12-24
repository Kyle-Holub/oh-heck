package ohheck.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FrameTimesTest {

	private final FrameTimes times = new FrameTimes();
	private long now = FrameTimes.SECOND;

	private void frame(String screen, int workMs, int wholeMs, int pauseMs) {
		times.starts(now);
		times.worked(now + workMs * FrameTimes.MS);
		now += wholeMs * FrameTimes.MS;
		times.due(now, () -> screen);
		now += pauseMs * FrameTimes.MS;
	}

	@Test
	public void aSlowFrameCountsAgainstItsScreen() {
		frame("board:2", 35, 41, 0);
		frame("board:2", 4, 30, 0);
		frame("title", 5, 16, 0);
		String[] lines = times.report().split("\\R");
		assertEquals(2, lines.length);
		assertTrue(lines[0], lines[0].contains("3 frames, 2 slow"));
		assertEquals("board:2: worst 41 ms (work 35 ms), 2 slow", lines[1]);
	}

	@Test
	public void theWorstScreenComesFirst() {
		frame("title", 5, 30, 0);
		frame("campaign", 5, 60, 0);
		assertTrue(times.report().split("\\R")[1].startsWith("campaign"));
	}

	@Test
	public void aPauseOnPurposeIsNotSlow() {
		for (int i = 0; i < 40; i++) {
			frame("bid:1", 6, 10, 23);
		}
		assertTrue(times.report(), times.report().contains(" 0 slow"));
		assertEquals("30 fps, work 6 ms, worst 10 ms, slow 0", times.readout());
	}

	@Test
	public void timeAwayFromTheGameIsNotAFrame() {
		frame("title", 5, 16, 0);
		times.starts(now);
		times.interrupted();
		now += 60 * FrameTimes.SECOND;
		times.due(now, () -> "title");
		assertTrue(times.report(), times.report().contains("1 frames, 0 slow"));
	}
}
