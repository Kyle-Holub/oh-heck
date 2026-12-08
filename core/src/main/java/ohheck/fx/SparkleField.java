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
	private static final float MIST_SIZE = 900f, MIST_ALPHA = 0.42f;
	private static final Color MIST_TINT = new Color(0.36f, 0.3f, 0.27f, 1f);
	private final float[] sx = new float[SPARKLES], sy = new float[SPARKLES], sz = new float[SPARKLES];
	private final float[] sDrift = new float[SPARKLES], sPhase = new float[SPARKLES], sRate = new float[SPARKLES],
			sSize = new float[SPARKLES], sHue = new float[SPARKLES];
	private final float[] mx = new float[MIST], my = new float[MIST], mz = new float[MIST];
	private boolean ready;
	private float camera, rush, time;

	private final Assets assets;
	private final Random rng;
	private final float[] rgb = new float[3];

	SparkleField(Assets assets, Random rng) {
		this.assets = assets;
		this.rng = rng;
	}

	private void init(float viewW, float viewH) {
		for (int i = 0; i < SPARKLES; i++) {
			place(i, viewW, viewH, (rng.nextFloat() * 2 - 1));
		}
		for (int i = 0; i < MIST; i++) {
			mz[i] = FallingCards.NEAR + (FallingCards.FAR - FallingCards.NEAR) * i / MIST;
			mx[i] = (rng.nextFloat() * 2 - 1) * FallingCards.halfW(mz[i], viewW) * 0.8f;
			my[i] = (rng.nextFloat() * 2 - 1) * FallingCards.halfH(mz[i], viewH) * 0.8f;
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
			float z = mz[i] - camera;
			if (z < FallingCards.PASSED) {
				continue;
			}
			float scale = FallingCards.FOCAL / z, size = MIST_SIZE * scale, drift = MathUtils.sin(time * 0.3f + i) * 30f;
			batch.setColor(MIST_TINT.r, MIST_TINT.g, MIST_TINT.b, alpha * MIST_ALPHA * MathUtils.clamp((z - FallingCards.PASSED) / FallingCards.NEAR_FADE, 0f, 1f));
			batch.draw(assets.glow, cx + (mx[i] + drift) * scale - size / 2, cy + my[i] * scale - size / 2, size, size);
		}
		batch.setColor(Color.WHITE);
	}

	private void place(int i, float viewW, float viewH, float yFrac) {
		float z = 300f + rng.nextFloat() * (FallingCards.FAR + 400f - 300f);
		sz[i] = z;
		sx[i] = (rng.nextFloat() * 2 - 1) * FallingCards.halfW(z, viewW) * 1.1f;
		sy[i] = yFrac * FallingCards.halfH(z, viewH) * 1.1f;
		sDrift[i] = 6f + rng.nextFloat() * 22f;
		sPhase[i] = rng.nextFloat() * MathUtils.PI2;
		sRate[i] = 0.6f + rng.nextFloat() * 2.2f;
		sSize[i] = 4f + rng.nextFloat() * 8f;
		sHue[i] = rng.nextFloat();
	}

	void update(float dt, float time, float viewW, float viewH) {
		if (!ready) {
			init(viewW, viewH);
		}
		for (int i = 0; i < SPARKLES; i++) {
			sy[i] -= sDrift[i] * dt;
			sx[i] += MathUtils.sin(time * 0.4f + sPhase[i]) * 6f * dt;
			if (sy[i] < -FallingCards.halfH(sz[i], viewH) * 1.15f) {
				place(i, viewW, viewH, 1.1f);
			}
		}
	}

	void draw(SpriteBatch batch, float cx, float cy, boolean behind) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (int i = 0; i < SPARKLES; i++) {
			float z = sz[i] - camera;
			if ((z >= FallingCards.FOCUS) != behind || z < FallingCards.PASSED) {
				continue;
			}
			float d = FallingCards.defocus(z);
			float twinkle = 0.55f + 0.45f * MathUtils.sin(time * sRate[i] * 2f + sPhase[i]);
			Palette.sparkle(MathUtils.lerp(1.5f, 0.6f, sHue[i]), 0, rgb);
			for (int k = rush > 0 ? STREAK : 0; k >= 0; k--) {
				float scale = FallingCards.FOCAL / (z + rush * k / 3), size = sSize[i] * scale * (1f + d * 5f);
				float a = Math.min(1f, twinkle * MathUtils.lerp(1.2f, 0.3f, d) * MathUtils.clamp(scale * 1.6f, 0.35f, 1f));
				batch.setColor(rgb[0], rgb[1], rgb[2], a * (1f - (float) k / (STREAK + 1)));
				batch.draw(assets.glow, cx + sx[i] * scale - size / 2, cy + sy[i] * scale - size / 2, size, size);
			}
		}
		batch.setColor(Color.WHITE);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}
}
