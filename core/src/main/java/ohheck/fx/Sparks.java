package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.ui.Palette;

public final class Sparks extends ParticlePool {

	private static final int MOST = 340;
	private static final float GRAVITY = 380f, DRAG = 0.8f;
	private static final float SPEED_MIN = 140f, SPEED_MAX = 420f, SPREAD_X = 60f, SPREAD_Y = 20f, LEVEL = 0.15f;
	private static final float HALO = 2.4f, CORE = 0.7f, HALO_ALPHA = 0.55f;
	private final float[] hue, rgb = new float[3];

	public Sparks() {
		super(MOST);
		hue = new float[max];
	}

	public void burst(float cx, float cy, int count) {
		burst(cx, cy, count, 1);
	}

	public void burst(float cx, float cy, int count, float force) {
		for (int n = 0; n < count; n++) {
			int i = free();
			if (i < 0) {
				return;
			}
			float angle = MathUtils.random(LEVEL, MathUtils.PI - LEVEL);
			float speed = MathUtils.random(SPEED_MIN, SPEED_MAX) * force;
			born(i, cx + MathUtils.random(-SPREAD_X, SPREAD_X), cy + MathUtils.random(-SPREAD_Y, SPREAD_Y), MathUtils.cos(angle) * speed, MathUtils.sin(angle) * speed);
			lasting(i, MathUtils.random(0.9f, 1.8f), MathUtils.random(5f, 14f) * force);
			hue[i] = MathUtils.random();
		}
	}

	@Override
	void accelerate(int i, float dt) {
		vy[i] -= GRAVITY * dt;
		vx[i] *= 1f - DRAG * dt;
	}

	public void draw(SpriteBatch batch, Texture glow) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (int i = 0; i < max; i++) {
			if (alive(i)) {
				drawSpark(batch, glow, i);
			}
		}
		batch.setColor(Color.WHITE);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	private void drawSpark(SpriteBatch batch, Texture glow, int i) {
		float a = 1 - age(i);
		float twinkle = 0.7f + 0.3f * MathUtils.sin(clock * 30f + i);
		Palette.sparkle(MathUtils.lerp(1.6f, 0.8f, hue[i]), 0, rgb);
		batch.setColor(rgb[0], rgb[1], rgb[2], a * HALO_ALPHA);
		float big = size[i] * HALO;
		batch.draw(glow, x[i] - big / 2, y[i] - big / 2, big, big);
		Palette.sparkle(1, 0.75f, rgb);
		batch.setColor(rgb[0], rgb[1], rgb[2], a * twinkle);
		float core = size[i] * CORE;
		batch.draw(glow, x[i] - core / 2, y[i] - core / 2, core, core);
	}
}
