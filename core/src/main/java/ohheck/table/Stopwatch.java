package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The railway stopwatch that times the game. Tapping its button beside Menu pops it up out of the button for a few
 * seconds; tapping it again brings it to the middle of the screen, much larger, for a few seconds more, and any tap
 * then sends it back. Its red hand ticks round once a minute and the register's hand once every half hour. Its art
 * keeps the dial centred half the watch's width up from the bottom, and the register 0.3 of the dial's radius above that.
 */
final class Stopwatch {

	enum Tap {
		MISSED, SHOWN, DISMISSED
	}

	private static final float SHOWN = 5, POP_TIME = 0.3f, DROP_TIME = 0.3f, LAST = POP_TIME + SHOWN;
	private static final float WIDTH = 92, TALL = 302f / 256, LIFT = 8, SMALLEST = 0.3f, BIG_SHARE = 0.8f;
	private static final float RADIUS = 0.46f, REGISTER_RISE = 0.3f * RADIUS, MINUTE = 60, REGISTER_MINUTES = 30;
	private static final Tween POP = Tween.over(POP_TIME, Ease.OUT), DROP = Tween.over(DROP_TIME, Ease.IN).after(LAST - DROP_TIME),
			GROW = Tween.over(0.35f, Ease.SMOOTH), TICK = Tween.over(0.12f, Ease.OUT);

	private final Painter paint;
	private final Rectangle start = new Rectangle(), corner = new Rectangle(), centre = new Rectangle(), rest = new Rectangle(),
			watch = new Rectangle();
	private float shownFor = LAST, grownFor;
	private boolean big;

	Stopwatch(Painter paint) {
		this.paint = paint;
	}

	void press() {
		if (showing()) {
			big = true;
			grownFor = 0;
			shownFor = POP_TIME;
		} else {
			big = false;
			shownFor = 0;
		}
	}

	Tap tap(float x, float y, Rectangle button) {
		if (big && showing()) {
			shownFor = Math.max(shownFor, LAST - DROP_TIME);
			return Tap.DISMISSED;
		}
		if (button.contains(x, y) || showing() && watch.contains(x, y)) {
			press();
			return Tap.SHOWN;
		}
		return Tap.MISSED;
	}

	boolean showing() {
		return shownFor < LAST;
	}

	void hide() {
		if (showing()) {
			shownFor = Math.max(shownFor, LAST - DROP_TIME);
		}
	}

	String tag() {
		if (!showing()) {
			return "";
		}
		return big ? "bigwatch:" : "watch:";
	}

	void update(float step) {
		shownFor += step;
		grownFor += step;
	}

	void draw(Rectangle button, Rectangle screen, float clock) {
		if (!showing()) {
			return;
		}
		float out = POP.progress(shownFor) * (1 - DROP.progress(shownFor));
		float grow = big ? GROW.progress(grownFor) : 0;
		place(button, screen);
		between(corner, centre, grow, rest);
		between(start, rest, out, watch);
		paint.shade(screen.width, screen.height, Palette.BACKDROP, grow * out);
		SpriteBatch batch = paint.batch;
		batch.setColor(1, 1, 1, out);
		batch.draw(paint.assets.stopwatch, watch.x, watch.y, watch.width, watch.height);
		float seconds = (float) Math.floor(clock) + TICK.progress(clock % 1);
		hand(paint.assets.stopwatchSeconds, 0, seconds / MINUTE);
		hand(paint.assets.stopwatchMinutes, REGISTER_RISE * watch.width, clock / MINUTE / REGISTER_MINUTES);
		batch.setColor(Color.WHITE);
	}

	private void place(Rectangle button, Rectangle screen) {
		float x = button.x + button.width / 2, smallest = WIDTH * SMALLEST;
		start.set(x - smallest / 2, button.y, smallest, smallest * TALL);
		float cornerX = Math.min(x, screen.width - TableLayout.EDGE - WIDTH / 2);
		corner.set(cornerX - WIDTH / 2, button.y + button.height + LIFT, WIDTH, WIDTH * TALL);
		float h = screen.height * BIG_SHARE, w = h / TALL;
		centre.set((screen.width - w) / 2, (screen.height - h) / 2, w, h);
	}

	private static void between(Rectangle from, Rectangle to, float t, Rectangle into) {
		into.set(MathUtils.lerp(from.x, to.x, t), MathUtils.lerp(from.y, to.y, t), MathUtils.lerp(from.width, to.width, t),
				MathUtils.lerp(from.height, to.height, t));
	}

	private void hand(Texture hand, float rise, float turns) {
		float size = watch.width;
		paint.batch.draw(hand, watch.x, watch.y + rise, size / 2, size / 2, size, size, 1, 1, -360 * (turns % 1), 0, 0, hand.getWidth(),
				hand.getHeight(), false, false);
	}
}
