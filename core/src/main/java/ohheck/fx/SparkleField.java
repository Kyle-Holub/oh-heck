package ohheck.fx;

import java.util.Random;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.ui.Assets;
import ohheck.ui.Palette;

/*
 * The sparkles drifting down among FallingCards' cards, seen through the same camera, streaking as it rushes
 * forward, and the banks of mist between them. It draws from the cards' own random numbers, in turn with them.
 */
final class SparkleField {

	private static final int SPARKLES = 230, STREAK = 14, MIST = 18;
	private static final float NEAREST = 300f, BEYOND = 400f;
	private static final float MIST_SIZE = 900f, MIST_ALPHA = 0.42f;
	private static final Color MIST_TINT = new Color(0.36f, 0.3f, 0.27f, 1f);

	private static final class Sparkle {
		float x, y, z, drift, phase, rate, size, hue;
	}

	private static final class Bank {
		float x, y, z;
	}

	private final Sparkle[] sparkles = new Sparkle[SPARKLES];
	private final Bank[] banks = new Bank[MIST];
	private boolean ready;
	private float camera, rush, time;

	private final Assets assets;
	private final Random rng;
	private final float[] rgb = new float[3];

	SparkleField(Assets assets, Random rng) {
		this.assets = assets;
		this.rng = rng;
		for (int i = 0; i < SPARKLES; i++) {
			sparkles[i] = new Sparkle();
		}
		for (int i = 0; i < MIST; i++) {
			banks[i] = new Bank();
		}
	}

	private void init(float viewW, float viewH) {
		for (Sparkle s : sparkles) {
			place(s, viewW, viewH, (rng.nextFloat() * 2 - 1));
		}
		for (int i = 0; i < MIST; i++) {
			Bank bank = banks[i];
			bank.z = FallingCards.NEAR + (FallingCards.FAR - FallingCards.NEAR) * i / MIST;
			bank.x = (rng.nextFloat() * 2 - 1) * FallingCards.halfW(bank.z, viewW) * 0.8f;
			bank.y = (rng.nextFloat() * 2 - 1) * FallingCards.halfH(bank.z, viewH) * 0.8f;
		}
		ready = true;
	}

	void moveWith(float camera, float rush, float time) {
		this.camera = camera;
		this.rush = rush;
		this.time = time;
	}

	void drawMist(SpriteBatch batch, float cx, float cy, float alpha) {
		for (int i = MIST - 1; i >= 0; i--) {
			Bank bank = banks[i];
			float z = bank.z - camera;
			if (z < FallingCards.PASSED) {
				continue;
			}
			float scale = FallingCards.FOCAL / z, size = MIST_SIZE * scale, drift = MathUtils.sin(time * 0.3f + i) * 30f;
			batch.setColor(MIST_TINT.r, MIST_TINT.g, MIST_TINT.b, alpha * MIST_ALPHA * MathUtils.clamp((z - FallingCards.PASSED) / FallingCards.NEAR_FADE, 0f, 1f));
			batch.draw(assets.glow, cx + (bank.x + drift) * scale - size / 2, cy + bank.y * scale - size / 2, size, size);
		}
		batch.setColor(Color.WHITE);
	}

	private void place(Sparkle s, float viewW, float viewH, float yFrac) {
		float z = between(NEAREST, FallingCards.FAR + BEYOND - NEAREST);
		s.z = z;
		s.x = (rng.nextFloat() * 2 - 1) * FallingCards.halfW(z, viewW) * 1.1f;
		s.y = yFrac * FallingCards.halfH(z, viewH) * 1.1f;
		s.drift = between(6f, 22f);
		s.phase = rng.nextFloat() * MathUtils.PI2;
		s.rate = between(0.6f, 2.2f);
		s.size = between(4f, 8f);
		s.hue = rng.nextFloat();
	}

	private float between(float least, float range) {
		return least + rng.nextFloat() * range;
	}

	void update(float dt, float time, float viewW, float viewH) {
		if (!ready) {
			init(viewW, viewH);
		}
		for (Sparkle s : sparkles) {
			s.y -= s.drift * dt;
			s.x += MathUtils.sin(time * 0.4f + s.phase) * 6f * dt;
			if (s.y < -FallingCards.halfH(s.z, viewH) * 1.15f) {
				place(s, viewW, viewH, 1.1f);
			}
		}
	}

	void draw(SpriteBatch batch, float cx, float cy, boolean behind) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (Sparkle s : sparkles) {
			float z = s.z - camera;
			if ((z >= FallingCards.FOCUS) != behind || z < FallingCards.PASSED) {
				continue;
			}
			drawSparkle(batch, s, cx, cy);
		}
		batch.setColor(Color.WHITE);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	private void drawSparkle(SpriteBatch batch, Sparkle s, float cx, float cy) {
		float z = s.z - camera;
		float d = FallingCards.defocus(z);
		float twinkle = 0.55f + 0.45f * MathUtils.sin(time * s.rate * 2f + s.phase);
		Palette.sparkle(MathUtils.lerp(1.5f, 0.6f, s.hue), 0, rgb);
		for (int k = rush > 0 ? STREAK : 0; k >= 0; k--) {
			float scale = FallingCards.FOCAL / (z + rush * k / 3), size = s.size * scale * (1f + d * 5f);
			float a = Math.min(1f, twinkle * MathUtils.lerp(1.2f, 0.3f, d) * MathUtils.clamp(scale * 1.6f, 0.35f, 1f));
			batch.setColor(rgb[0], rgb[1], rgb[2], a * (1f - (float) k / (STREAK + 1)));
			batch.draw(assets.glow, cx + s.x * scale - size / 2, cy + s.y * scale - size / 2, size, size);
		}
	}
}
