package ohheck.platform;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Timer;

import ohheck.util.Log;

/*
 * The game's sounds, music and buzzes. While ducked, the music is muffled, and the effects that can sound on the
 * last trick have a muffled, warbling copy in sfx/muffled, played instead.
 */
public final class Audio implements Disposable {

	public enum Effect {
		SHUFFLE("sfx/shuffle.mp3", 1f, false),
		PLAY_CARD("sfx/playCard.mp3", 1f, true),
		WIN("sfx/win.mp3", 0.25f, false),
		LOSE("sfx/lose.mp3", 1f, false),
		TANKARD("sfx/tankard.ogg", 0.4f, false),
		THUMP("sfx/thump.ogg", 0.6f, false),
		KNOCK("sfx/knock.ogg", 0.6f, true),
		THUP("sfx/thup.ogg", 0.6f, true),
		WHUMP("sfx/whump.ogg", 0.6f, true),
		SWEEP("sfx/sweep.ogg", 0.6f, true),
		COIN("sfx/coin.ogg", 0.6f, false),
		CRACKLE("sfx/crackle.ogg", 0.6f, false),
		STAMP("sfx/stamp.ogg", 0.6f, false),
		RIFFLE("sfx/riffle.ogg", 0.6f, false),
		PAPER("sfx/paper.ogg", 0.6f, false),
		DRUM("sfx/drum.ogg", 0.6f, false),
		TICK("sfx/tick.wav", 0.6f, false),
		DOOR("sfx/door.ogg", 0.6f, false),
		MEDAL("sfx/medal.ogg", 0.6f, false),
		WHOOSH("sfx/whoosh.ogg", 0.6f, false),
		LATCH("sfx/latch.ogg", 0.6f, false),
		CRACK("sfx/crack.ogg", 0.7f, false),
		BELL("sfx/bell.ogg", 0.7f, false),
		CHALK("sfx/chalk.ogg", 0.8f, false),
		FOOTSTEPS("sfx/footsteps.ogg", 0.8f, false);

		final String path;
		final float volume;
		final boolean muffles;

		Effect(String path, float volume, boolean muffles) {
			this.path = path;
			this.volume = volume;
			this.muffles = muffles;
		}

		String muffledPath() {
			return "sfx/muffled/" + path.substring(path.lastIndexOf('/') + 1, path.lastIndexOf('.')) + ".ogg";
		}
	}

	public enum Buzz {
		TICK(8, 0, 0), TAP(15, 0, 0), THUD(35, 0, 0), DOUBLE(20, 90, 20), HEARTBEAT(45, 170, 35);

		final int first, gap, second;

		Buzz(int first, int gap, int second) {
			this.first = first;
			this.gap = gap;
			this.second = second;
		}
	}

	private final Settings settings;
	private final Sound[] sounds = new Sound[Effect.values().length], muffledSounds = new Sound[Effect.values().length];
	private final MuffledMusic music;
	private boolean ducked;

	public Audio(Settings settings) {
		this.settings = settings;
		for (Effect e : Effect.values()) {
			load(e);
		}
		music = new MuffledMusic(settings);
	}

	private void load(Effect e) {
		try {
			sounds[e.ordinal()] = Gdx.audio.newSound(Gdx.files.internal(e.path));
			if (e.muffles) {
				muffledSounds[e.ordinal()] = Gdx.audio.newSound(Gdx.files.internal(e.muffledPath()));
			}
		} catch (RuntimeException ex) {
			Log.warn("Audio", "Couldn't load " + e.path, ex);
		}
	}

	public void play(Effect e) {
		play(e, 1f);
	}

	public void play(Effect e, float loudness) {
		Sound s = (ducked && e.muffles ? muffledSounds : sounds)[e.ordinal()];
		if (s != null && settings.sound()) {
			s.play(e.volume * loudness * settings.soundVolume());
		}
	}

	public void buzz(Buzz b) {
		if (!settings.vibration()) {
			return;
		}
		Gdx.input.vibrate(b.first);
		if (b.second > 0) {
			Timer.schedule(new Timer.Task() {
				@Override
				public void run() {
					Gdx.input.vibrate(b.second);
				}
			}, b.gap / 1000f);
		}
	}

	public void duck(boolean on) {
		ducked = on;
		music.muffle(on);
	}

	public void update(float dt) {
		music.update(dt);
	}

	public void press(boolean back) {
		if (settings.buttonSounds()) {
			play(back ? Effect.TANKARD : Effect.WHOOSH);
		}
		buzz(Buzz.TAP);
	}

	public void startMusic() {
		music.startMusic();
	}

	@Override
	public void dispose() {
		disposeAll(sounds);
		disposeAll(muffledSounds);
		music.dispose();
	}

	private static void disposeAll(Sound[] loaded) {
		for (Sound s : loaded) {
			if (s != null) {
				s.dispose();
			}
		}
	}
}
