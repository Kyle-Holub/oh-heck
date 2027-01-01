package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.ui.Painter;
import ohheck.ui.Pulse;

/* A padlock springing off and dropping away from the door it unlocks. */
final class PadlockDrop {

	private static final Tween SPRING = Tween.over(0.25f, Ease.OUT).after(0.5f),
			DROP = Tween.over(0.55f, Ease.IN).after(0.75f);
	private static final float SPRING_RISE = 26, SPRING_TURN = 24, DROP_FALL = 160;
	private static final float READY_GLOW = 2.6f, LOCK_GLOW = 2.5f;
	private static final float PADLOCK = 46;
	private static final Color GLOW = new Color(1f, 0.78f, 0.4f, 0.3f);
	private static final Pulse LOCK_GLOWS = new Pulse(0.65f, 0.35f, 3f);

	private final Painter paint;
	private final SpriteBatch batch;
	private int unlocking = -1;
	private float unlockFor;
	private boolean unlockSprung;

	PadlockDrop(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
	}

	void unlock(int step) {
		unlocking = step;
		unlockFor = 0;
		unlockSprung = false;
	}

	void update(float dt) {
		unlockFor += dt;
	}

	int unlocking() {
		return unlocking;
	}

	boolean springs() {
		if (unlocking < 0 || unlockSprung || !SPRING.done(unlockFor)) {
			return false;
		}
		unlockSprung = true;
		return true;
	}

	float fallen() {
		return DROP.progress(unlockFor);
	}

	float sprung() {
		return SPRING.progress(unlockFor);
	}

	void dropPadlock(float cx, float cy, float alpha, float time) {
		float spring = SPRING.progress(unlockFor), drop = DROP.progress(unlockFor), gone = 1 - drop;
		if (gone <= 0) {
			return;
		}
		float lift = SPRING_RISE * spring - DROP_FALL * drop, size = PADLOCK;
		readyGlow(cx, cy, alpha * (1 - spring), time);
		batch.setColor(1, 1, 1, alpha * gone);
		paint.turned(paint.assets.padlock, paint.box(cx - size / 2, cy - size / 2 + lift, size, size), SPRING_TURN * spring + 90 * drop);
		batch.setColor(Color.WHITE);
	}

	private void readyGlow(float cx, float cy, float alpha, float time) {
		float size = PADLOCK * READY_GLOW, pulse = LOCK_GLOWS.at(time);
		paint.glowAt(cx, cy, size, paint.faded(GLOW, LOCK_GLOW * alpha * pulse));
	}
}
