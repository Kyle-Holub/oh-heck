package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.ui.Painter;

/*
 * The railway stopwatch that times the game, shown for a few seconds when its button beside Menu is tapped: it pops up
 * out of the button, its red hand ticks round once a minute and the register's hand once every half hour, then it
 * drops back. Its art keeps the dial centred half the watch's width up from the bottom, and the register 0.3 of the
 * dial's radius above that.
 */
final class Stopwatch {

	private static final float SHOWN = 5, WIDTH = 92, HEIGHT = WIDTH * 302 / 256, LIFT = 8, SMALLEST = 0.3f;
	private static final float RADIUS = 0.46f, REGISTER_RISE = 0.3f * RADIUS, MINUTE = 60, REGISTER_MINUTES = 30;
	private static final Tween POP = Tween.over(0.3f, Ease.OUT), DROP = Tween.over(0.3f, Ease.IN).after(SHOWN - 0.3f),
			TICK = Tween.over(0.12f, Ease.OUT);

	private final Painter paint;
	private final Rectangle watch = new Rectangle();
	private float shownFor = SHOWN;

	Stopwatch(Painter paint) {
		this.paint = paint;
	}

	void show() {
		shownFor = 0;
	}

	boolean showing() {
		return shownFor < SHOWN;
	}

	void update(float step) {
		shownFor += step;
	}

	void draw(Rectangle button, float right, float clock) {
		if (!showing()) {
			return;
		}
		float out = POP.progress(shownFor) * (1 - DROP.progress(shownFor));
		float scale = MathUtils.lerp(SMALLEST, 1, out), w = WIDTH * scale, h = HEIGHT * scale;
		float restX = Math.min(button.x + button.width / 2, right - WIDTH / 2), restY = button.y + button.height + LIFT;
		float cx = MathUtils.lerp(button.x + button.width / 2, restX, out), y = MathUtils.lerp(button.y, restY, out);
		watch.set(cx - w / 2, y, w, h);
		SpriteBatch batch = paint.batch;
		batch.setColor(1, 1, 1, out);
		batch.draw(paint.assets.stopwatch, watch.x, watch.y, w, h);
		float seconds = (float) Math.floor(clock) + TICK.progress(clock % 1);
		hand(paint.assets.stopwatchSeconds, w, 0, seconds / MINUTE);
		hand(paint.assets.stopwatchMinutes, w, REGISTER_RISE * w, clock / MINUTE / REGISTER_MINUTES);
		batch.setColor(Color.WHITE);
	}

	private void hand(Texture hand, float size, float rise, float turns) {
		paint.batch.draw(hand, watch.x, watch.y + rise, size / 2, size / 2, size, size, 1, 1, -360 * (turns % 1), 0, 0, hand.getWidth(),
				hand.getHeight(), false, false);
	}
}
