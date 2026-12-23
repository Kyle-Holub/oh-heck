package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.ui.Assets;
import ohheck.ui.Painter;

/* The Corridor's torches, on alternate walls: where they hang, the flickering light they throw, and their brackets and flames. */
final class Torches {

	private static final float TORCH_EVERY = 560f, TORCH_FIRST = 380f, TORCH_Y = 50f, TORCH_REACH = 300f, TORCH_OFF_WALL = 14f,
			TORCH_NEAREST = Corridor.NEAR * 3, FLAME = 120f, FLICKER_MIDDLE = 0.85f;
	private static final float STEM_W = 0.2f, STEM_H = 0.55f;
	private static final int HALO_SPREAD = 4;
	private static final float HALO_GLOW = 0.35f, BODY_GLOW = 0.9f;
	private static final Color FLAME_TINT = new Color(1f, 0.62f, 0.25f, 1f), FLAME_BODY = new Color(1f, 0.82f, 0.5f, 1f),
			FLAME_CORE = new Color(1f, 0.95f, 0.8f, 1f), IRON = new Color(0.12f, 0.096f, 0.072f, 1f);

	private final Painter paint;
	private final Assets assets;
	private final SpriteBatch batch;
	private float time;

	Torches(Painter paint) {
		this.paint = paint;
		this.assets = paint.assets;
		this.batch = paint.batch;
	}

	void update(float dt) {
		time += dt;
	}

	float lightAt(float x, float y, float z) {
		float sum = 0;
		for (int i = 0; torchZ(i) < Corridor.LENGTH; i++) {
			float dx = x - torchX(i), dy = y - TORCH_Y, dz = z - torchZ(i);
			float d2 = (dx * dx + dy * dy + dz * dz) / (TORCH_REACH * TORCH_REACH);
			sum += flicker(i) / (1 + d2 * d2);
		}
		return sum;
	}

	void draw(float cx, float cy, float camera) {
		for (int i = 0; torchZ(i) < Corridor.LENGTH; i++) {
			float depth = torchZ(i) - camera;
			if (depth >= TORCH_NEAREST) {
				torch(i, cx, cy, depth);
			}
		}
		batch.setColor(Color.WHITE);
	}

	private static float torchX(int i) {
		return (i % 2 == 0 ? -1 : 1) * (Corridor.HALF_W - TORCH_OFF_WALL);
	}

	private static float torchZ(int i) {
		return TORCH_FIRST + i * TORCH_EVERY;
	}

	private float flicker(int i) {
		return FLICKER_MIDDLE + 0.1f * MathUtils.sin(time * 11f + i * 1.7f) + 0.05f * MathUtils.sin(time * 23f + i * 4.1f);
	}

	private void torch(int i, float cx, float cy, float depth) {
		float scale = Corridor.FOCAL / depth, unfogged = (float) Math.exp(-depth / (Corridor.FOG * 2));
		float x = cx + torchX(i) * scale, y = cy + TORCH_Y * scale, size = FLAME * scale;
		bracket(x, y, size, unfogged);
		flame(x, y, size, flicker(i), unfogged);
	}

	private void bracket(float x, float y, float size, float unfogged) {
		batch.setColor(IRON.r * unfogged, IRON.g * unfogged, IRON.b * unfogged, 1f);
		batch.draw(assets.white, x - size * 0.1f, y - size * STEM_H, size * STEM_W, size * STEM_H);
		batch.draw(assets.white, x - size * 0.2f, y - size * 0.05f, size * 0.4f, size * 0.1f);
	}

	private void flame(float x, float y, float steady, float flicker, float unfogged) {
		float size = steady * flicker, tall = size * (1.1f + flicker - FLICKER_MIDDLE);
		paint.lighting(true);
		paint.tint(FLAME_TINT, HALO_GLOW * unfogged);
		paint.centred(assets.glow, x, y + size * 0.4f, size * HALO_SPREAD);
		paint.tint(FLAME_BODY, BODY_GLOW * unfogged);
		batch.draw(assets.glow, x - size * 0.35f, y - size * 0.2f, size * 0.7f, tall);
		paint.tint(FLAME_CORE, unfogged);
		paint.centred(assets.glow, x, y + size * 0.2f, size * 0.3f, size * 0.5f);
		paint.lighting(false);
	}
}
