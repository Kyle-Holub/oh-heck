package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;

import ohheck.players.Seating;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * Your new best rolling into place on the game-over panel (only for a score above 0): its digits spin, lock one by one
 * from the left, and a flash follows the last.
 */
final class NewBest {

	static final float LENGTH = 1.6f;
	private static final float ROLL_FROM = 0.3f, ROLL_STEP = 0.28f, ROLL_SPIN = 28;
	private static final float BEST_FLASH = 0.45f, FLASH_X = 90, FLASH_Y = 50, FLASH_W = 120, FLASH_H = 80;
	private static final float SPOT_X = 30, SPOT_Y = 12;
	private static final Color EMBOSS_SHADE = new Color(0.12f, 0.07f, 0.02f, 0.9f), EMBOSS_SHINE = new Color(1f, 0.95f, 0.75f, 0.7f);
	private static final String NEW_BEST = "New best!";

	private final Painter paint;
	private final TableScene scene;
	private final StringBuilder rolled = new StringBuilder();
	private final Vector2 spot = new Vector2();

	NewBest(Painter paint, TableScene scene) {
		this.paint = paint;
		this.scene = scene;
	}

	Vector2 spot() {
		return spot;
	}

	static float locksAt(int score) {
		return ROLL_FROM + (Numbers.text(score).length() - 1) * ROLL_STEP;
	}

	void draw(BitmapFont t, float sx, float y, float since, float labelX) {
		int score = scene.match().score(Seating.YOU);
		float locked = since - ROLL_FROM - (Numbers.text(score).length() - 1) * ROLL_STEP;
		if (locked >= 0 && locked < BEST_FLASH) {
			paint.glow(sx - FLASH_X, y - FLASH_Y, FLASH_W, FLASH_H, paint.faded(Palette.SPARKLE, 0.8f * (1 - locked / BEST_FLASH)));
		}
		spot.set(sx - SPOT_X, y - SPOT_Y);
		emboss(t, rolling(score, since), sx, y);
		paint.ui(0.95f, Palette.GOLD_LIGHT).draw(paint.batch, NEW_BEST, labelX, y - 2);
	}

	private CharSequence rolling(int score, float t) {
		String digits = Numbers.text(score);
		rolled.setLength(0);
		for (int i = 0; i < digits.length(); i++) {
			char c = digits.charAt(i);
			boolean locked = t >= ROLL_FROM + i * ROLL_STEP || c < '0' || c > '9';
			rolled.append(locked ? c : (char) ('0' + ((int) (t * ROLL_SPIN) + i * 3) % 10));
		}
		return rolled;
	}

	private void emboss(BitmapFont f, CharSequence digits, float x, float y) {
		f.setColor(EMBOSS_SHADE);
		paint.text(f, digits, x + 1, y - 2, false);
		f.setColor(EMBOSS_SHINE);
		paint.text(f, digits, x - 1, y + 1, false);
		f.setColor(Palette.GOLD);
		paint.text(f, digits, x, y, false);
	}
}
