package ohheck.platform;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.Disposable;

import ohheck.util.Log;

/*
 * The background music and a low-passed copy of it (made by tools/make_sounds.py), because libGDX can't filter
 * sound as it plays. Muffling crossfades to the copy at the same point in the track, which makes the music sound
 * muffled, as if heard through a wall, until it crossfades back.
 */
final class MuffledMusic implements Disposable {

	private static final float MUSIC_VOLUME = 0.6f, MUSIC_MUFFLED = 0.22f, MUFFLE_FADE = 0.5f;

	private final Settings settings;
	private Music music, muffled;
	private float muffle, muffleTarget;

	MuffledMusic(Settings settings) {
		this.settings = settings;
		try {
			music = Gdx.audio.newMusic(Gdx.files.internal("music/backTrack.mp3"));
			music.setLooping(true);
			music.setVolume(MUSIC_VOLUME);
			muffled = Gdx.audio.newMusic(Gdx.files.internal("music/backTrack_muffled.ogg"));
			muffled.setLooping(true);
			muffled.setVolume(0);
		} catch (RuntimeException ex) {
			Log.warn("Audio", "Couldn't load music", ex);
		}
	}

	void muffle(boolean on) {
		muffleTarget = on ? 1 : 0;
	}

	void update(float dt) {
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
		level(settings.musicVolume());
	}

	private void level(float volume) {
		music.setVolume(MUSIC_VOLUME * volume * (1 - muffle));
		if (muffled != null) {
			muffled.setVolume(MUSIC_MUFFLED * volume * muffle);
		}
	}

	void startMusic() {
		if (music == null) {
			return;
		}
		if (settings.music()) {
			level(settings.musicVolume());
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
		if (music != null) {
			music.dispose();
		}
		if (muffled != null) {
			muffled.dispose();
		}
	}
}
