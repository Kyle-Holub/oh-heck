package ohheck.lwjgl3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.ScreenUtils;

import ohheck.OhHeckGame;
import ohheck.platform.GameOptions;

/*
 * Runs the Tour, saving a screenshot the
 * first time each wanted state appears. CI runs it under Xvfb. Its arguments: the output folder, the
 * states to keep (all if blank) and the window size (1560x720 if left out; 1920x1080 for the store).
 * To run quickly it draws only the frames it captures and every fourth frame of a state besides: Autoplay taps buttons
 * whose places the table finds while drawing, so they must not go stale. They are counted from the start of the state
 * because drawing uses up chance numbers: counted from the start of the run, one more stop would move every later spark. The PNGs are written on other threads,
 * without the film grain, which would double their size. The run fails if any wanted picture was never taken.
 */
public class ScreenshotLauncher {

	private static final String[] WANTED = { "intro", "title", "zooming", "play", "ask", "skipped", "setup", "hall:badges", "hall:collection", "hall:deck", "hall:deck:card", "hall:badges:badge", "hall:scores", "hall:scores:game", "hall:statistics", "hall:rivals", "options", "options:credits", "pitching", "unfolding", "campaign", "map:welcome", "entering", "brief:chapter", "board:1", "board:habit", "turning", "chapter:1", "showdown:shut:1", "showdown:unlocking:1", "showdown:unlocked:1", "showdown:open:1", "board:2", "chapter:2", "showdown:shut:2", "showdown:open:2", "corridor:2", "brief:news", "board:3", "chapter:3", "showdown:shut:3", "showdown:open:3", "corridor:3", "board:4", "chapter:4", "showdown:shut:4", "showdown:open:4", "corridor:4", "door", "corridor:1", "versus", "choose:4", "chose:4", "brief:won", "brief:locked", "brief:puzzle", "shot:keep-streak", "shot:name-trump", "shot:widows-gift", "shot:widows-gift:widow", "cleared", "unveiling", "campaign:gauntlet", "campaign:cleared", "parley:versus", "parley:rules", "parley:build:2", "parley:bid:1", "parley:play:1", "parley:trick", "parley:told:1", "parley:over", "parley:level:yours", "parley:level:holding", "parley:level:told", "handover:1", "challenge:handover:1", "tip:welcome", "tip:trump", "tip:bid", "tip:scoring", "tip:set", "picking", "shuffle:1", "deal:3", "bid:3",
			"trick:4", "collect:4", "trickwon:", "handend:4", "handover:4", "deal:4", "deal:7", "bidding:7", "menu:7", "resume", "watch:", "bigwatch:", "tricks:7", "tricks:7:", "play:8:",
			"tossing", "gameover", "halfway" };

	private static String[] only(String[] prefixes) {
		List<String> kept = new ArrayList<String>();
		for (String w : WANTED) {
			for (String p : prefixes) {
				if (!p.trim().isEmpty() && w.startsWith(p.trim())) {
					kept.add(w);
					break;
				}
			}
		}
		return kept.toArray(new String[0]);
	}

	private static int settleFrames(String state) {
		if (state.equals("play")) {
			return 4;
		}
		if (state.equals("board:habit")) {
			return 5;
		}
		return switch (state.split(":")[0]) {
		case "intro", "title" -> 10;
		case "ask", "skipped" -> 3;
		case "corridor" -> 7;
		case "parley" -> parleySettles(state);
		case "showdown" -> state.contains("unlock") ? 8 : 2;
		case "entering" -> 6;
		case "pitching" -> 3;
		case "handover", "unfolding" -> 6;
		case "picking" -> 15;
		case "shuffle" -> 5;
		case "tossing", "deal", "zooming", "door" -> 4;
		case "tip" -> 3;
		case "versus" -> 8;
		case "gameover" -> 3;
		case "unveiling" -> 21;
		case "halfway" -> 23;
		case "resume" -> 5;
		default -> 2;
		};
	}

	private static int parleySettles(String state) {
		if (state.endsWith("versus") || state.endsWith("over") || state.endsWith("yours")) {
			return 9;
		}
		if (state.endsWith("holding")) {
			return 20;
		}
		return state.contains("told") || state.endsWith("trick") ? 4 : 2;
	}

	public static void main(String[] args) {
		String outDir = args.length > 0 ? args[0] : "screenshots";
		String[] list = args.length > 1 && !args[1].trim().isEmpty() ? only(args[1].split(",")) : WANTED;
		if (list.length == 0) {
			System.err.println("No screenshot states start with \"" + args[1] + "\". They are: " + Arrays.toString(WANTED));
			System.exit(1);
		}
		String[] size = (args.length > 2 ? args[2] : "1560x720").split("x");
		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
		config.setTitle("Oh Heck!");
		config.setWindowedMode(Integer.parseInt(size[0]), Integer.parseInt(size[1]));
		config.disableAudio(true);
		config.useVsync(false);
		config.setForegroundFPS(0);
		Capture capture = new Capture(outDir, list);
		OhHeckGame game = new OhHeckGame(Tour.options(capture));
		capture.tour = new Tour(game);
		Repeatable.start();
		new Lwjgl3Application(game, config);
		if (!capture.wanted.isEmpty()) {
			System.err.println("Missing screenshots, never reached or never settled: " + capture.wanted);
			System.exit(1);
		}
	}

	private static final class Capture implements GameOptions.FrameListener {
		private static final int MAX_FRAMES = 20000, DRAW_EVERY = 4;

		private final String outDir;
		private final String[] list;
		private final Set<String> wanted;
		private final long start = System.nanoTime();
		private int frames, framesInState, tourDoneAt = -1;
		private String state = "";
		Tour tour;

		Capture(String outDir, String[] list) {
			this.outDir = outDir;
			this.list = list;
			this.wanted = new HashSet<String>(Arrays.asList(list));
		}

		@Override
		public void onFrame(String now) {
			tour.onFrame(now);
			frames++;
			if (tour.done() && tourDoneAt < 0) {
				tourDoneAt = frames;
			}
			if (!now.equals(state)) {
				state = now;
				Repeatable.enter(state);
				framesInState = 0;
			}
			framesInState++;
			if (framesInState == settleFrames(state)) {
				captureIfWanted();
			}
			boolean finished = wanted.isEmpty()
					|| (state.equals("gameover") && framesInState > settleFrames(state) && tourDoneAt >= 0 && frames - framesInState >= tourDoneAt);
			if (finished || frames > MAX_FRAMES) {
				System.out.printf("Screenshots: %d frames in %.1f s, ending in %s awaiting %s, %d states not seen: %s%n", frames,
						(System.nanoTime() - start) / 1e9, state, tour.awaited(), wanted.size(), wanted);
				finishSaving();
				Gdx.app.exit();
			}
		}

		@Override
		public boolean drawsNextFrame() {
			if (framesInState % DRAW_EVERY == 1) {
				return true;
			}
			if (framesInState + 1 != settleFrames(state)) {
				return false;
			}
			for (String w : list) {
				if (state.startsWith(w) && wanted.contains(w)) {
					return true;
				}
			}
			return false;
		}

		private void captureIfWanted() {
			for (String w : list) {
				if (state.startsWith(w) && wanted.remove(w)) {
					save(outDir + "/" + String.format("%02d-", list.length - wanted.size()) + state.replace(':', '-') + ".png");
					return;
				}
			}
		}
	}

	private static final ExecutorService ENCODER = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

	private static void finishSaving() {
		ENCODER.shutdown();
		try {
			ENCODER.awaitTermination(5, TimeUnit.MINUTES);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private static void save(String path) {
		int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight();
		byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true);
		for (int i = 4; i <= pixels.length; i += 4) {
			pixels[i - 1] = (byte) 255;
		}
		Pixmap p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
		BufferUtils.copy(pixels, 0, p.getPixels(), pixels.length);
		ENCODER.execute(() -> {
			PixmapIO.writePNG(new FileHandle(path), p);
			p.dispose();
			System.out.println("Saved " + path);
		});
	}
}
