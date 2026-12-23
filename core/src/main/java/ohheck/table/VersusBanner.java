package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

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

	static final float LENGTH = 3.8f, SLAM = 1.25f;
	private static final float TILT = 12, SEAL_SIZE = 170, RISERS = 44, NAME_GLIDE = 70;
	private static final float PARTS_BY = 0.9f, GLOW_W = 1.2f, GLOW_H = 1.4f, GLOW_STRENGTH = 0.2f, ARRIVAL_FLASH = 0.55f;
	private static final float DEEP = 0.1f, THEIR_SHADE = 0.42f, YOUR_SHADE = 0.15f;
	private static final float THEIR_X = 0.7f, THEIR_Y = 0.28f, YOUR_X = 0.3f, YOUR_Y = 0.2f;
	private static final float STAMP_FROM = 1.9f, STAMP_PRESSES = 0.9f, SEAL_GROWS = 0.6f, SEAL_FADES_IN = 3, SEAL_GLOW = 2.4f;
	private static final float WAX_BRIGHTER = 1.15f;
	private static final Tween ARRIVING = Tween.over(0.5f, Ease.SMOOTH), LINE = Tween.over(0.5f, Ease.OUT).after(0.15f),
			SIDES_IN = Tween.over(0.45f, Ease.SMOOTH).after(0.3f), NAMES_IN = Tween.over(0.5f, Ease.OUT).after(0.55f),
			STAMP = Tween.over(0.22f, Ease.OUT).after(SLAM), NAMES_OUT = Tween.over(0.35f, Ease.SMOOTH).after(LENGTH - 1.0f),
			PARTING = Tween.over(0.75f, Ease.IN).after(LENGTH - 0.75f);
	private static final String VS = "VS", CHALLENGER = "Challenger", CHAMPION = "Champion";
	private static final float NAME_SIZE = 2.6f, ROLE_SIZE = 1.05f, ROLE_BELOW = 52, VS_SIZE = 2.4f, VS_SHADOW_OFF = 2;
	private static final float GILD_W = 6, GILD_STEP = 110, GILD_DIAMOND = 12;
	private static final Color VS_SHADOW = new Color(0.12f, 0.05f, 0.03f, 1), GILD_DARK = new Color(0.55f, 0.4f, 0.17f, 1);

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;
	private final Color theme = new Color(), themeDeep = new Color(), theirSide = new Color(), yourSide = new Color();

	VersusBanner(Painter paint, TableScene scene, TableLayout layout) {
		this.paint = paint;
		this.scene = scene;
		this.layout = layout;
	}

	void draw(float since) {
		float parted = PARTING.progress(since), shown = 1 - parted, middle = layout.h / 2;
		mixColours();
		paint.shade(layout.w, layout.h, themeDeep, shown);
		float sides = SIDES_IN.progress(since) * shown, apart = parted * layout.h * PARTS_BY;
		side(yourSide, -apart, middle, false, sides);
		side(theirSide, apart, middle, true, sides);
		paint.glowAt(layout.w / 2, middle, layout.w * GLOW_W, layout.h * GLOW_H, paint.faded(theme, GLOW_STRENGTH * shown));
		risingSparkles(since, shown);
		gilding(middle, LINE.progress(since), shown);
		names(since, middle);
		if (since >= SLAM) {
			seal(STAMP.progress(since), parted, middle);
		}
		float arriving = 1 - ARRIVING.progress(since);
		paint.shade(layout.w, layout.h, theme, ARRIVAL_FLASH * arriving * arriving);
	}

	private void mixColours() {
		theme.set(Palette.SPARKLE);
		themeDeep.set(theme).mul(DEEP, DEEP, DEEP, 1);
		theirSide.set(theme).mul(THEIR_SHADE, THEIR_SHADE, THEIR_SHADE, 1);
		yourSide.set(theme).mul(YOUR_SHADE, YOUR_SHADE, YOUR_SHADE, 1);
	}

	private void names(float since, float middle) {
		float in = NAMES_IN.progress(since), alpha = in * (1 - NAMES_OUT.progress(since)), glide = (1 - in) * NAME_GLIDE;
		float dx = glide * MathUtils.cosDeg(TILT), dy = glide * MathUtils.sinDeg(TILT);
		name(scene.cast().name(1), CHAMPION, layout.w * THEIR_X + dx, middle + layout.h * THEIR_Y + dy, alpha);
		name(scene.cast().name(Seating.YOU), CHALLENGER, layout.w * YOUR_X - dx, middle - layout.h * YOUR_Y - dy, alpha);
	}

	private void name(String name, String role, float x, float y, float alpha) {
		paint.centred(paint.serif(NAME_SIZE, Palette.GOLD_LIGHT, alpha), name, x, y);
		paint.centred(paint.ui(ROLE_SIZE, Palette.CREAM, alpha), role, x, y - ROLE_BELOW);
	}

	private void seal(float stamped, float parted, float middle) {
		float grown = (STAMP_FROM - STAMP_PRESSES * stamped) * (1 + parted * SEAL_GROWS), size = SEAL_SIZE * grown, x = layout.w / 2;
		float alpha = Math.min(1, stamped * SEAL_FADES_IN) * (1 - parted);
		paint.glowAt(x, middle, size * SEAL_GLOW, paint.faded(theme, 0.45f * alpha));
		paint.batch.setColor(Math.min(1, theme.r * WAX_BRIGHTER), Math.min(1, theme.g * WAX_BRIGHTER), Math.min(1, theme.b * WAX_BRIGHTER), alpha);
		paint.centred(paint.assets.sealLocked, x, middle, size);
		paint.batch.setColor(Color.WHITE);
		BitmapFont shadow = paint.serif(VS_SIZE * grown, VS_SHADOW, alpha);
		paint.glyphs.setText(shadow, VS);
		float top = middle + paint.glyphs.height / 2;
		paint.centred(shadow, VS, x + VS_SHADOW_OFF, top - VS_SHADOW_OFF);
		paint.centred(paint.serif(VS_SIZE * grown, Palette.GOLD_LIGHT, alpha), VS, x, top);
	}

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
		paint.tint(c, alpha);
		Rectangle half = paint.box(layout.w / 2 - bw / 2 + nx, (above ? edge : edge - bh) + ny, bw, bh);
		paint.turnedAbout(paint.assets.white, half, bw / 2, above ? 0 : bh, TILT);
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
		paint.tint(Palette.GOLD_LIGHT, a);
		for (float d = -layout.w * drawn; d <= layout.w * drawn; d += GILD_STEP) {
			float x = layout.w / 2 + d * cos, y = mid + d * sin;
			paint.turned(paint.assets.white, paint.box(x - GILD_DIAMOND / 2, y - GILD_DIAMOND / 2, GILD_DIAMOND, GILD_DIAMOND), 45 + TILT);
		}
		paint.batch.setColor(Color.WHITE);
	}

	private void rule(float y, float width, float thick, Color c, float a) {
		paint.tint(c, a);
		paint.turned(paint.assets.white, paint.box(layout.w / 2 - width / 2, y - thick / 2, width, thick), TILT);
	}
}
