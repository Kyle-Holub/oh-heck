package ohheck.lwjgl3;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.util.zip.Deflater;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.BufferUtils;

import ohheck.OhHeckGame;
import ohheck.platform.GameOptions;

/*
 * Records everything a run shows and does, for tools/dev/compare.sh to hold against another version's: the Tour, the
 * Season, or a Wander with a seed. Its arguments: the output folder, and "tour", "season" or the seed. log.txt has a line for each frame (its
 * state and where the chance effects' numbers have got to) and for each sound; frames.bin has the pictures, each as
 * its frame number, its packed length and its packed RGBA pixels, bottom row first.
 */
public final class GameRecorder implements GameOptions.FrameListener {

	private static final int W = 780, H = 360, DRAW_EVERY = 2, LONGEST = 20000;

	private final PrintStream log;
	private final DataOutputStream pictures;
	private final ByteBuffer pixels = BufferUtils.newByteBuffer(W * H * 4);
	private final byte[] raw = new byte[W * H * 4], packed = new byte[W * H * 5];
	private Run run;
	private String state = "";
	private int frame;

	private GameRecorder(File out) throws IOException {
		log = new PrintStream(new File(out, "log.txt"), "UTF-8");
		pictures = new DataOutputStream(new FileOutputStream(new File(out, "frames.bin")));
	}

	public static void main(String[] args) throws IOException {
		GameRecorder recorder = new GameRecorder(new File(args[0]));
		String kind = args[1];
		GameOptions options = switch (kind) {
		case "tour" -> Tour.options(recorder);
		case "season" -> Season.options(recorder);
		default -> Wander.options(Long.parseLong(kind), recorder);
		};
		OhHeckGame game = new OhHeckGame(options) {
			@Override
			public void create() {
				Gdx.audio = SoundLog.over(Gdx.audio, recorder.log);
				super.create();
			}
		};
		recorder.run = switch (kind) {
		case "tour" -> new Tour(game);
		case "season" -> new Season(game);
		default -> new Wander(game, Long.parseLong(kind), recorder.log);
		};
		Repeatable.start();
		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
		config.setWindowedMode(W, H);
		config.disableAudio(true);
		config.useVsync(false);
		config.setForegroundFPS(0);
		new Lwjgl3Application(game, config);
		recorder.log.println("ended at frame " + recorder.frame);
		recorder.log.close();
		recorder.pictures.close();
	}

	@Override
	public void onFrame(String now) {
		if (drawsNextFrame()) {
			savePicture();
		}
		if (!now.equals(state)) {
			state = now;
			Repeatable.enter(state);
		}
		frame++;
		log.println(frame + " " + state + " " + Repeatable.reached());
		run.onFrame(state);
		if (run.over() || frame > LONGEST) {
			Gdx.app.exit();
		}
	}

	@Override
	public boolean drawsNextFrame() {
		return frame % DRAW_EVERY == 0;
	}

	private void savePicture() {
		pixels.clear();
		Gdx.gl.glReadPixels(0, 0, W, H, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, pixels);
		pixels.get(raw);
		Deflater packer = new Deflater(Deflater.BEST_SPEED);
		packer.setInput(raw);
		packer.finish();
		int length = packer.deflate(packed);
		packer.end();
		try {
			pictures.writeInt(frame);
			pictures.writeInt(length);
			pictures.write(packed, 0, length);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
