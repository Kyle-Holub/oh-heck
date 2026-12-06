package ohheck.platform;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Timer;

import ohheck.util.Log;

/*
 * The game's sounds, music and buzzes. libGDX can't filter sound as it plays, so the music has a second,
 * low-passed copy (made by tools/make_sounds.py): ducking crossfades to it at the same point in the track,
 * which makes the music sound muffled, as if heard through a wall, until it crossfades back. The effects that can
 * sound on the last trick, while the music is ducked, have a muffled, warbling copy in sfx/muffled, played instead.
 */
public final class Audio implements Disposable {

	public enum Effect {
		SHUFFLE("sfx/shuffle.mp3", 1f, false),
		PLAY_CARD("sfx/playCard.mp3", 1f, true),
		WIN("sfx/win.mp3", 0.25f, false),
		LOSE("sfx/lose.mp3", 1f, false),
		TANKARD("sfx/tankard.wav", 0.4f, false),
		THUMP("sfx/thump.wav", 0.6f, false),
		KNOCK("sfx/knock.wav", 0.6f, true),
		THUP("sfx/thup.wav", 0.6f, true),
		WHUMP("sfx/whump.wav", 0.6f, true),
		SWEEP("sfx/sweep.wav", 0.6f, true),
		COIN("sfx/coin.wav", 0.6f, false),
		CRACKLE("sfx/crackle.wav", 0.6f, false),
		STAMP("sfx/stamp.wav", 0.6f, false),
		RIFFLE("sfx/riffle.wav", 0.6f, false),
		PAPER("sfx/paper.wav", 0.6f, false),
		DRUM("sfx/drum.wav", 0.6f, false),
		TICK("sfx/tick.wav", 0.6f, false),
		DOOR("sfx/door.wav", 0.6f, false),
		MEDAL("sfx/medal.wav", 0.6f, false),
		WHOOSH("sfx/whoosh.wav", 0.6f, false),
		LATCH("sfx/latch.wav", 0.6f, false),
		CRACK("sfx/crack.wav", 0.7f, false),
		BELL("sfx/bell.wav", 0.7f, false),
		CHALK("sfx/chalk.wav", 0.8f, false),
		FOOTSTEPS("sfx/footsteps.wav", 0.8f, false);

		final String path;
		final float volume;
		final boolean muffles;

		Effect(String path, float volume, boolean muffles) {
			this.path = path;
			this.volume = volume;
			this.muffles = muffles;
		}

		String muffledPath() {
			return "sfx/muffled/" + path.substring(path.lastIndexOf('/') + 1, path.lastIndexOf('.')) + ".wav";
		}
	}

	private final Settings settings;
	private final Sound[] sounds = new Sound[Effect.values().length], muffledSounds = new Sound[Effect.values().length];
	private Music music, muffled;
	private float muffle, muffleTarget;
	private boolean ducked;

	public Audio(Settings settings) {
		this.settings = settings;
		for (Effect e : Effect.values()) {
			try {
				sounds[e.ordinal()] = Gdx.audio.newSound(Gdx.files.internal(e.path));
				if (e.muffles) {
					muffledSounds[e.ordinal()] = Gdx.audio.newSound(Gdx.files.internal(e.muffledPath()));
				}
			} catch (RuntimeException ex) {
				Log.warn("Audio", "Couldn't load " + e.path, ex);
			}
		}
		try {
			music = Gdx.audio.newMusic(Gdx.files.internal("music/backTrack.mp3"));
			music.setLooping(true);
			music.setVolume(MUSIC_VOLUME);
			muffled = Gdx.audio.newMusic(Gdx.files.internal("music/backTrack_muffled.mp3"));
			muffled.setLooping(true);
			muffled.setVolume(0);
		} catch (RuntimeException ex) {
			Log.warn("Audio", "Couldn't load music", ex);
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
		muffleTarget = on ? 1 : 0;
	}

	public void update(float dt) {
		if (music == null || muffled == null || muffle == muffleTarget) {
			return;
		}
		float step = dt / MUFFLE_FADE;
		muffle = muffleTarget > muffle ? Math.min(muffleTarget, muffle + step) : Math.max(muffleTarget, muffle - step);
		if (muffle > 0 && !muffled.isPlaying() && music.isPlaying()) {
			muffled.setPosition(music.getPosition());
			muffled.play();
		}
		if (muffle == 0 && muffled.isPlaying()) {
			muffled.pause();
		}
		level();
	}

	private void level() {
		float v = settings.musicVolume();
		music.setVolume(MUSIC_VOLUME * v * (1 - muffle));
		if (muffled != null) {
			muffled.setVolume(MUSIC_MUFFLED * v * muffle);
		}
	}

	public void press(boolean back) {
		if (settings.buttonSounds()) {
			play(back ? Effect.TANKARD : Effect.WHOOSH);
		}
		buzz(Buzz.TAP);
	}

	private static final float MUSIC_VOLUME = 0.6f, MUSIC_MUFFLED = 0.22f, MUFFLE_FADE = 0.5f;

	public void startMusic() {
		if (music == null) {
			return;
		}
		if (settings.music()) {
			level();
			if (!music.isPlaying()) {
				music.play();
			}
			if (muffled != null && muffle > 0 && !muffled.isPlaying()) {
				muffled.setPosition(music.getPosition());
				muffled.play();
			}
		} else {
			music.pause();
			if (muffled != null) {
				muffled.pause();
			}
		}
	}

	@Override
	public void dispose() {
		for (Sound s : sounds) {
			if (s != null) {
				s.dispose();
			}
		}
		for (Sound s : muffledSounds) {
			if (s != null) {
				s.dispose();
			}
		}
		if (music != null) {
			music.dispose();
		}
		if (muffled != null) {
			muffled.dispose();
		}
	}
}
