package ohheck.screens;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.Card;

/*
 * Where each card is on screen as it glides to wherever it was last asked to be, as x, y and width. A card not asked
 * for during a frame is forgotten, and appears in place the next time.
 */
final class CardGlide {

	private static final Tween GLIDE = Tween.over(0.28f, Ease.OUT);

	private final float[] fromX = new float[Card.COUNT], fromY = new float[Card.COUNT], fromW = new float[Card.COUNT],
			toX = new float[Card.COUNT], toY = new float[Card.COUNT], toW = new float[Card.COUNT], movedAt = new float[Card.COUNT];
	private final boolean[] placed = new boolean[Card.COUNT], asked = new boolean[Card.COUNT];
	private final Vector3 at = new Vector3();
	private float lastMotion = -99;

	void clear() {
		for (int i = 0; i < Card.COUNT; i++) {
			placed[i] = false;
		}
	}

	void startFrame() {
		for (int i = 0; i < Card.COUNT; i++) {
			asked[i] = false;
		}
	}

	void endFrame() {
		for (int i = 0; i < Card.COUNT; i++) {
			placed[i] &= asked[i];
		}
	}

	boolean moving(float now) {
		return GLIDE.active(now - lastMotion);
	}

	Vector3 at(Card c, float x, float y, float w, float now) {
		int i = c.index();
		if (!placed[i]) {
			fromX[i] = toX[i] = x;
			fromY[i] = toY[i] = y;
			fromW[i] = toW[i] = w;
			movedAt[i] = -99;
			placed[i] = true;
		} else if (x != toX[i] || y != toY[i] || w != toW[i]) {
			float p = GLIDE.progress(now - movedAt[i]);
			fromX[i] = MathUtils.lerp(fromX[i], toX[i], p);
			fromY[i] = MathUtils.lerp(fromY[i], toY[i], p);
			fromW[i] = MathUtils.lerp(fromW[i], toW[i], p);
			toX[i] = x;
			toY[i] = y;
			toW[i] = w;
			movedAt[i] = now;
			lastMotion = now;
		}
		asked[i] = true;
		float p = GLIDE.progress(now - movedAt[i]);
		return at.set(MathUtils.lerp(fromX[i], toX[i], p), MathUtils.lerp(fromY[i], toY[i], p), MathUtils.lerp(fromW[i], toW[i], p));
	}
}
