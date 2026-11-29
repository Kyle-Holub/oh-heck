package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.players.Seating;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A duel's opening, in its champion's colours (the felt's sparkle colour): a gold line draws itself across the
 * screen, your side and the champion's fade in on either side of it, the names glide in, a wax VS seal is stamped
 * in the middle at SLAM, and after LENGTH the two sides part to show the table.
 */
final class VersusBanner {

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;

	VersusBanner(Painter paint, TableScene scene, TableLayout layout) {
		this.paint = paint;
		this.scene = scene;
		this.layout = layout;
	}

	static final float LENGTH = 3.8f, SLAM = 1.25f;
	private static final float TILT = 12, SEAL_SIZE = 170, RISERS = 44, NAME_GLIDE = 70;
	private static final Tween ARRIVING = Tween.over(0.5f, Ease.SMOOTH), LINE = Tween.over(0.5f, Ease.OUT).after(0.15f),
			SIDES_IN = Tween.over(0.45f, Ease.SMOOTH).after(0.3f), NAMES_IN = Tween.over(0.5f, Ease.OUT).after(0.55f),
			STAMP = Tween.over(0.22f, Ease.OUT).after(SLAM), NAMES_OUT = Tween.over(0.35f, Ease.SMOOTH).after(LENGTH - 1.0f),
			PARTING = Tween.over(0.75f, Ease.IN).after(LENGTH - 0.75f);
	private final Color theme = new Color(), themeDeep = new Color(), theirSide = new Color(), yourSide = new Color();

	void draw(float since) {
		float w = layout.w, h = layout.h, mid = h / 2, part = PARTING.progress(since), shown = 1 - part;
		theme.set(Palette.SPARKLE);
		themeDeep.set(theme).mul(0.1f, 0.1f, 0.1f, 1);
		theirSide.set(theme).mul(0.42f, 0.42f, 0.42f, 1);
		yourSide.set(theme).mul(0.15f, 0.15f, 0.15f, 1);
		paint.rect(0, 0, w, h, flashTint.set(themeDeep).mul(1, 1, 1, shown));
		float sides = SIDES_IN.progress(since) * shown, apart = part * h * 0.9f;
		side(yourSide, -apart, mid, false, sides);
		side(theirSide, apart, mid, true, sides);
		paint.glow(w / 2 - w * 0.6f, mid - h * 0.7f, w * 1.2f, h * 1.4f, theme, 0.2f * shown);
		risingSparkles(since, shown);
		gilding(mid, LINE.progress(since), shown);
		float names = NAMES_IN.progress(since) * (1 - NAMES_OUT.progress(since)), glide = (1 - NAMES_IN.progress(since)) * NAME_GLIDE;
		float dx = glide * MathUtils.cosDeg(TILT), dy = glide * MathUtils.sinDeg(TILT);
		paint.text(paint.serif(2.6f, Palette.GOLD_LIGHT, names), scene.cast().name(1), w * 0.7f + dx, mid + h * 0.28f + dy, true);
		paint.text(paint.ui(1.05f, Palette.CREAM, names), CHAMPION, w * 0.7f + dx, mid + h * 0.28f - 52 + dy, true);
		paint.text(paint.serif(2.6f, Palette.GOLD_LIGHT, names), scene.cast().name(Seating.YOU), w * 0.3f - dx, mid - h * 0.2f - dy, true);
		paint.text(paint.ui(1.05f, Palette.CREAM, names), CHALLENGER, w * 0.3f - dx, mid - h * 0.2f - 52 - dy, true);
		if (since >= SLAM) {
			float stamp = STAMP.progress(since), size = SEAL_SIZE * (1.9f - 0.9f * stamp) * (1 + part * 0.6f), a = Math.min(1, stamp * 3) * shown;
			paint.glow(w / 2 - size * 1.2f, mid - size * 1.2f, size * 2.4f, size * 2.4f, theme, 0.45f * a);
			paint.batch.setColor(Math.min(1, theme.r * 1.15f), Math.min(1, theme.g * 1.15f), Math.min(1, theme.b * 1.15f), a);
			paint.batch.draw(paint.assets.sealLocked, w / 2 - size / 2, mid - size / 2, size, size);
			paint.batch.setColor(Color.WHITE);
			BitmapFont letters = paint.serif(2.4f * size / SEAL_SIZE, VS_SHADOW, a);
			paint.glyphs.setText(letters, VS);
			float top = mid + paint.glyphs.height / 2;
			paint.text(letters, VS, w / 2 + 2, top - 2, true);
			paint.text(paint.serif(2.4f * size / SEAL_SIZE, Palette.GOLD_LIGHT, a), VS, w / 2, top, true);
		}
		float arriving = 1 - ARRIVING.progress(since);
		paint.rect(0, 0, w, h, flashTint.set(theme).mul(1, 1, 1, 0.55f * arriving * arriving));
	}

	private final Color flashTint = new Color();

	private void risingSparkles(float since, float alpha) {
		if (alpha <= 0) {
			return;
		}
		paint.lighting(true);
		for (int i = 0; i < RISERS; i++) {
			float speed = 30 + (i * 37) % 50, x = (i * 173.7f) % layout.w, y = (since * speed + i * 97.3f) % (layout.h + 40) - 20;
			float twinkle = 0.5f + 0.5f * MathUtils.sin(since * (2 + i % 3) + i);
			paint.sparkle(x + MathUtils.sin(since + i) * 10, y, 5 + (i % 4) * 3, 0.6f + (i % 5) * 0.2f, alpha * twinkle * 0.8f);
		}
		paint.lighting(false);
	}

	private void side(Color c, float apart, float edge, boolean above, float alpha) {
		if (alpha <= 0) {
			return;
		}
		float bw = layout.w * 2, bh = layout.h, nx = -MathUtils.sinDeg(TILT) * apart, ny = MathUtils.cosDeg(TILT) * apart;
		paint.batch.setColor(c.r, c.g, c.b, alpha);
		paint.batch.draw(paint.assets.white, layout.w / 2 - bw / 2 + nx, (above ? edge : edge - bh) + ny, bw / 2, above ? 0 : bh, bw, bh, 1, 1,
				TILT, 0, 0, 1, 1, false, false);
		paint.batch.setColor(Color.WHITE);
	}

	private void gilding(float mid, float drawn, float a) {
		if (a <= 0 || drawn <= 0) {
			return;
		}
		float bw = layout.w * 2 * drawn, cos = MathUtils.cosDeg(TILT), sin = MathUtils.sinDeg(TILT);
		rule(mid, bw, GILD_W, Palette.GOLD, a);
		rule(mid + GILD_W, bw, 2, GILD_DARK, a);
		rule(mid - GILD_W, bw, 2, GILD_DARK, a);
		paint.batch.setColor(Palette.GOLD_LIGHT.r, Palette.GOLD_LIGHT.g, Palette.GOLD_LIGHT.b, a);
		for (float d = -layout.w * drawn; d <= layout.w * drawn; d += GILD_STEP) {
			float x = layout.w / 2 + d * cos, y = mid + d * sin;
			paint.batch.draw(paint.assets.white, x - GILD_DIAMOND / 2, y - GILD_DIAMOND / 2, GILD_DIAMOND / 2, GILD_DIAMOND / 2, GILD_DIAMOND,
					GILD_DIAMOND, 1, 1, 45 + TILT, 0, 0, 1, 1, false, false);
		}
		paint.batch.setColor(Color.WHITE);
	}

	private void rule(float y, float width, float thick, Color c, float a) {
		paint.batch.setColor(c.r, c.g, c.b, a);
		paint.batch.draw(paint.assets.white, layout.w / 2 - width / 2, y - thick / 2, width / 2, thick / 2, width, thick, 1, 1, TILT,
				0, 0, 1, 1, false, false);
	}

	private static final String VS = "VS", CHALLENGER = "Challenger", CHAMPION = "Champion";
	private static final float GILD_W = 6, GILD_STEP = 110, GILD_DIAMOND = 12;
	private static final Color VS_SHADOW = new Color(0.12f, 0.05f, 0.03f, 1), GILD_DARK = new Color(0.55f, 0.4f, 0.17f, 1);
}
