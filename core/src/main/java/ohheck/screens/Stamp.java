package ohheck.screens;

import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;

/* New seals pressed down into their places: which ones (a bit each), how far down they are, and where they land. */
final class Stamp {

	private static final float FROM = 2.8f;
	private static final Tween PRESS = Tween.over(0.35f, Ease.IN).after(0.7f);

	private final Vector2 spot = new Vector2();
	private int seals;
	private float since;
	private boolean landed;

	void start(int newSeals) {
		seals = newSeals;
		since = 0;
		landed = false;
	}

	void update(float dt) {
		since += dt;
	}

	boolean marks(int seal) {
		return (seals & 1 << seal) != 0;
	}

	float pressed(int seal) {
		return marks(seal) ? PRESS.progress(since) : 1;
	}

	static float size(float atRest, float pressed) {
		return atRest * (1 + (FROM - 1) * (1 - pressed));
	}

	void landAt(float x, float y) {
		spot.set(x, y);
	}

	boolean lands(Vector2 at) {
		if (seals == 0 || landed || !PRESS.done(since)) {
			return false;
		}
		landed = true;
		at.set(spot);
		return true;
	}
}
