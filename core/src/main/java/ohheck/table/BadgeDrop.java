package ohheck.table;

import java.util.List;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Badge;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The badges a game has just earned, dropped one after another onto the edges of the game-over panel, right then left, each with its
 * name and what it was for on a plate below. A fifth and later one, a freak game, waits in the Hall of Fame.
 */
final class BadgeDrop {

	private static final int MOST = 4;
	private static final float FIRST = 1.3f, EVERY = 0.8f, SETTLES = 1.3f, SIZE = 116, BIG = 1.3f, TURN = 21, REST = 4, FALLS = 300;
	private static final float OUTWARD = 45, UP = 185, ROW = 172, EDGE = 8, INWARD = 40;
	private static final float PLATE_DROP = 48, PLATE_H = 56, PAD = 14, TITLE_DROP = 11, HOW_RISE = 23, TITLE = 1.1f, HOW = 0.85f;
	private static final float FLASH_SIZE = 220, FLASH = 0.6f, GLINT_W = 40, GLINT = 0.8f;
	private static final Tween FALL = Tween.over(0.4f, Ease.IN).after(-0.4f), PLATE = Tween.over(0.35f, Ease.OUT).after(0.15f),
			FADE = Tween.over(0.9f, Ease.OUT), SHINE = Tween.over(0.7f, Ease.LINEAR).after(0.55f);

	private final Painter paint;
	private final TableScene scene;
	private final Vector2 spot = new Vector2();
	private final Rectangle area = new Rectangle();

	BadgeDrop(Painter paint, TableScene scene) {
		this.paint = paint;
		this.scene = scene;
	}

	static float length(int badges) {
		return badges == 0 ? 0 : landsAt(Math.min(badges, MOST) - 1) + SETTLES;
	}

	private static float landsAt(int i) {
		return FIRST + i * EVERY;
	}

	private int dropping() {
		return Math.min(MOST, scene.newBadges().size());
	}

	Vector2 landed(float before, float since) {
		for (int i = 0; i < dropping(); i++) {
			if (before < landsAt(i) && since >= landsAt(i)) {
				return place(i);
			}
		}
		return null;
	}

	private Vector2 place(int i) {
		float side = i % 2 == 0 ? 1 : -1;
		return spot.set(scene.layout().w / 2 + side * (GameEndPanels.W / 2 + OUTWARD), UP + i / 2 * ROW);
	}

	void draw(float since) {
		List<Badge> badges = scene.newBadges();
		for (int i = 0; i < dropping(); i++) {
			float t = since - landsAt(i);
			if (t > FALL.start()) {
				place(i);
				drawPlate(badges.get(i), PLATE.progress(t));
				drawBadge(badges.get(i), t);
			}
		}
	}

	private void drawBadge(Badge b, float t) {
		float p = FALL.progress(t), size = SIZE * MathUtils.lerp(1 + BIG, 1, p), y = spot.y + FALLS * (1 - p);
		if (t >= 0) {
			paint.glowAt(spot.x, spot.y, FLASH_SIZE, paint.faded(Palette.LAMP, FLASH * (1 - FADE.progress(t))));
		}
		paint.turned(paint.assets.featBadge(b), area.set(spot.x - size / 2, y - size / 2, size, size), REST + TURN * (1 - p));
		if (SHINE.active(t)) {
			float shine = SHINE.progress(t);
			paint.glowAt(spot.x + SIZE * 0.4f * (2 * shine - 1), spot.y, GLINT_W, SIZE * 0.8f, paint.faded(Palette.LAMP, GLINT * MathUtils.sin(shine * MathUtils.PI)));
		}
	}

	private float plateX(float w) {
		float screenW = scene.layout().w, reach = GameEndPanels.W / 2 - INWARD;
		boolean right = spot.x > screenW / 2;
		float x = right ? Math.max(spot.x - w / 2, screenW / 2 + reach) : Math.min(spot.x - w / 2, screenW / 2 - reach - w);
		return MathUtils.clamp(x, EDGE, screenW - EDGE - w);
	}

	private void drawPlate(Badge b, float in) {
		if (in <= 0) {
			return;
		}
		BitmapFont how = paint.ui(HOW, Palette.CREAM, in);
		paint.glyphs.setText(how, b.how);
		float w = paint.glyphs.width;
		paint.glyphs.setText(paint.serif(TITLE), b.title);
		w = Math.max(w, paint.glyphs.width) + 2 * PAD;
		float x = plateX(w), y = spot.y - PLATE_DROP - PLATE_H;
		paint.fade(in);
		paint.frame(paint.assets.panel, x, y, w, PLATE_H);
		paint.fade(1f);
		paint.text(paint.serif(TITLE, Palette.GOLD_LIGHT, in), b.title, x + w / 2, y + PLATE_H - TITLE_DROP, true);
		paint.text(paint.ui(HOW, Palette.CREAM, in), b.how, x + w / 2, y + HOW_RISE, true);
	}
}
