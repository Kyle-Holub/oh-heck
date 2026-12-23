package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.rules.Card;
import ohheck.ui.Painter;

/*
 * Four-pointed sparkles on trump cards, derived from the card and the clock rather than
 * stored.
 */
public final class Glints {

	private static final int SLOTS = 3;
	private static final float PERIOD = 2.4f, PERIOD_STEP = 0.7f, LIT = 0.28f;
	private static final float SIZE = 0.26f, EDGE_KEEP = 0.08f;
	private static final int SLOT_TURN = 15;
	private static final Color EDGE_COLOUR = new Color(0.66f, 0.36f, 0.02f, 0.95f);
	private static final Color RIM_COLOUR = new Color(0.6f, 0.3f, 0.02f, 0.7f);
	private static final Color HALO_COLOUR = new Color(1f, 0.78f, 0.35f, 0.3f);
	private static final Color RAY_COLOUR = new Color(1f, 0.9f, 0.6f, 0.6f);
	private static final Color CORE_COLOUR = new Color(1f, 1f, 0.92f, 1f);

	private final Rectangle card = new Rectangle();
	private float visibleW, rot;
	private Painter paint;
	private Texture glow;

	public Glints on(float x, float y, float w, float h) {
		card.set(x, y, w, h);
		visibleW = w;
		rot = 0;
		return this;
	}

	public Glints turned(float degrees) {
		rot = degrees;
		return this;
	}

	public Glints showing(float width) {
		visibleW = width;
		return this;
	}

	public void draw(Painter painter, Card c, float time, float alpha) {
		paint = painter;
		glow = paint.assets.glow;
		float cw = card.width, ch = card.height;
		int id = c.suit().ordinal() * 13 + c.rank().ordinal();
		float cos = MathUtils.cosDeg(rot), sin = MathUtils.sinDeg(rot);
		float cx = card.x + cw / 2, cy = card.y + ch / 2;
		for (int slot = 0; slot < SLOTS; slot++) {
			float period = PERIOD + slot * PERIOD_STEP;
			float t = time / period + hash01(id * 31 + slot * 7, 0);
			int cycle = MathUtils.floor(t);
			float k = (t - cycle) / LIT;
			if (k >= 1) {
				continue;
			}
			float glow01 = MathUtils.sin(MathUtils.PI * k) * alpha;
			float u = 0.12f + 0.76f * hash01(id * 131 + slot, cycle);
			float v = 0.1f + 0.8f * hash01(id * 977 + slot * 13, cycle * 3 + 1);
			float ox = Math.min(u * cw, visibleW - cw * EDGE_KEEP) - cw / 2, oy = v * ch - ch / 2;
			float gx = cx + ox * cos - oy * sin, gy = cy + ox * sin + oy * cos;
			star(gx, gy, cw * SIZE * (0.6f + 0.4f * glow01), glow01, rot + SLOT_TURN * slot);
		}
		paint.batch.setColor(Color.WHITE);
	}

	private void star(float x, float y, float arm, float a, float rot) {
		paint.lighting(false);
		edge(x, y, arm, a, rot);
		rim(x, y, arm, a);
		paint.lighting(true);
		halo(x, y, arm, a);
		rays(x, y, arm, a, rot);
		core(x, y, arm, a);
		paint.lighting(false);
	}

	private void edge(float x, float y, float arm, float a, float rot) {
		paint.tint(EDGE_COLOUR, EDGE_COLOUR.a * a);
		streaks(x, y, arm * 1.1f, arm * 0.36f, rot);
	}

	private void rim(float x, float y, float arm, float a) {
		paint.tint(RIM_COLOUR, RIM_COLOUR.a * a);
		paint.centred(glow, x, y, arm * 0.7f);
	}

	private void halo(float x, float y, float arm, float a) {
		paint.tint(HALO_COLOUR, HALO_COLOUR.a * a);
		paint.centred(glow, x, y, arm * 1.2f);
	}

	private void rays(float x, float y, float arm, float a, float rot) {
		paint.tint(RAY_COLOUR, RAY_COLOUR.a * a);
		streaks(x, y, arm * 0.9f, arm * 0.08f, rot);
	}

	private void core(float x, float y, float arm, float a) {
		paint.tint(CORE_COLOUR, CORE_COLOUR.a * a);
		paint.centred(glow, x, y, arm * 0.24f);
	}

	private void streaks(float x, float y, float arm, float thin, float rot) {
		for (int i = 0; i < 2; i++) {
			paint.turned(glow, paint.box(x - arm, y - thin / 2, arm * 2, thin), rot + 90 * i);
		}
	}

	private static float hash01(int a, int b) {
		int h = a * 0x27d4eb2d ^ b * 0x165667b1;
		h ^= h >>> 15;
		h *= 0x2c1b3c6d;
		h ^= h >>> 12;
		return (h & 0xffffff) / (float) 0x1000000;
	}
}
