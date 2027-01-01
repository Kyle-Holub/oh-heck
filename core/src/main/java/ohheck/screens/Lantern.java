package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;

import ohheck.fx.Darkness;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* A lantern in its hall's own metal, hung from a bracket, swaying and flickering, dark until it is lit. Placed by the middle of its glass. */
final class Lantern {

	static final Color GLOW = new Color(1f, 0.69f, 0.33f, 1f), GOLD = new Color(1f, 0.77f, 0.38f, 1f);
	private static final Color GLASS = new Color(1f, 0.77f, 0.41f, 1f), COLD_GLASS = new Color(0.11f, 0.14f, 0.125f, 1f);
	private static final float W = 44, H = 102, HANGS = 62, GLASS_W = 30, GLASS_H = 42, GLASS_DOWN = 38, SWAY = 2.8f, SWAY_RATE = 1.2f;
	private static final float BRACKET_W = 36, BRACKET_H = 5, HALO = 260, HALO_GLOW = 0.5f, FLAME_W = 26, FLAME_H = 44, CORE_W = 12,
			CORE_H = 24;

	private final Painter paint;
	private final int number;
	private Texture picture;
	private Color metal;
	private float x, y;

	Lantern(Painter paint, int number) {
		this.paint = paint;
		this.number = number;
	}

	void hang(Texture lantern, Color bracket, float middleX, float middleY) {
		picture = lantern;
		metal = bracket;
		x = middleX;
		y = middleY;
	}

	void light(Darkness dark, float reach, float lit, float time) {
		float f = flicker(time);
		dark.light(x, y - 10, reach * f, reach * f, lit);
	}

	void draw(float lit, float time) {
		float sway = SWAY * MathUtils.sin(time * SWAY_RATE + number * 2), pivot = y + HANGS;
		boolean leftBracket = number % 2 == 0;
		paint.rect(leftBracket ? x - BRACKET_W + 2 : x - 2, pivot - 1, BRACKET_W, BRACKET_H, metal);
		Color glass = lit > 0 ? paint.faded(GLASS, 0.25f + 0.6f * lit) : COLD_GLASS;
		paint.batch.setColor(glass);
		paint.turnedAbout(paint.assets.white, paint.box(x - GLASS_W / 2, pivot - GLASS_DOWN - GLASS_H, GLASS_W, GLASS_H), GLASS_W / 2,
				GLASS_DOWN + GLASS_H, sway);
		paint.batch.setColor(Color.WHITE);
		paint.hanging(picture, paint.box(x - W / 2, pivot - H, W, H), sway);
		if (lit > 0) {
			flame(x + HANGS * MathUtils.sinDeg(sway), lit, 0.9f + 0.1f * MathUtils.sin(time * 10 + number * 5));
		}
	}

	private void flame(float fx, float lit, float f) {
		paint.glowAt(fx, y + 2, HALO * f, paint.faded(GLOW, HALO_GLOW * lit));
		paint.glowAt(fx, y + 4, FLAME_W, FLAME_H * f, paint.faded(GOLD, lit));
		paint.glowAt(fx, y + 2, CORE_W, CORE_H * f, paint.faded(Color.WHITE, lit));
	}

	private float flicker(float time) {
		return 0.95f + 0.05f * MathUtils.sin(time * 8 + number * 3) * MathUtils.sin(time * 3 + number);
	}

	static void motes(Painter paint, int count, float w, float top, float time) {
		paint.lighting(true);
		for (int i = 0; i < count; i++) {
			float life = (time * (0.02f + 0.03f * scatter(i, 0.618f)) + scatter(i, 0.381f)) % 1f;
			float size = 4 + 4 * scatter(i, 0.27f);
			paint.tint(Palette.EMBER, 0.45f * MathUtils.sin(life * MathUtils.PI));
			paint.centred(paint.assets.glow, scatter(i, 0.755f) * w + MathUtils.sin(time * 0.5f + i) * 20, life * top, size);
		}
		paint.lighting(false);
	}

	private static float scatter(int i, float step) {
		return (i * step) % 1f;
	}
}
