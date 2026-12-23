package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.ui.Palette;

/* Gold motes rising off the trump card. */
public final class Motes extends ParticlePool {

	private static final int MOST = 70;
	private static final float RATE = 6f, OFF_THE_TOP = 0.4f;
	private static final float LIFE_MIN = 1.8f, LIFE_MAX = 3.4f, SIZE_MIN = 4f, SIZE_MAX = 9f;
	private static final float DRIFT = 6f, RISE_MIN = 12f, RISE_MAX = 28f;
	private static final float HALO_ALPHA = 0.45f, CORE_ALPHA = 0.75f, CORE_OF_HALO = 0.3f;
	private float toSpawn;
	private final float[] rgb = new float[3];

	public Motes() {
		super(MOST);
	}

	public void update(float dt, boolean spawning, Rectangle card) {
		if (spawning) {
			toSpawn = Math.min(toSpawn + dt * RATE, 1 + dt * RATE);
		}
		while (toSpawn >= 1 && spawn(card)) {
			toSpawn -= 1;
		}
		toSpawn = Math.min(toSpawn, 1);
		step(dt);
	}

	private boolean spawn(Rectangle card) {
		int i = free();
		if (i < 0) {
			return false;
		}
		float cx = card.x, cy = card.y, cw = card.width, ch = card.height;
		float px, py;
		if (MathUtils.random() < OFF_THE_TOP) {
			px = cx + MathUtils.random(cw);
			py = cy + ch - MathUtils.random(4f);
		} else {
			px = MathUtils.randomBoolean() ? cx + MathUtils.random(3f) : cx + cw - MathUtils.random(3f);
			py = cy + MathUtils.random(ch * 0.2f, ch);
		}
		born(i, px, py, MathUtils.random(-DRIFT, DRIFT), MathUtils.random(RISE_MIN, RISE_MAX));
		lasting(i, MathUtils.random(LIFE_MIN, LIFE_MAX), MathUtils.random(SIZE_MIN, SIZE_MAX));
		return true;
	}

	@Override
	public void step(float dt) {
		super.step(dt);
		for (int i = 0; i < max; i++) {
			if (alive(i)) {
				x[i] += MathUtils.sin(clock * 1.7f + i) * 4f * dt;
			}
		}
	}

	public void draw(SpriteBatch batch, Texture glow) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (int i = 0; i < max; i++) {
			if (alive(i)) {
				drawMote(batch, glow, i);
			}
		}
		batch.setColor(Color.WHITE);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	private void drawMote(SpriteBatch batch, Texture glow, int i) {
		float age = age(i);
		float a = Math.min(age * 6f, 1f) * (1 - age) * (0.6f + 0.4f * MathUtils.sin(clock * 7f + i * 2.3f));
		float sz = size[i] * (1 - age * 0.4f);
		Palette.sparkle(1.2f, 0, rgb);
		batch.setColor(rgb[0], rgb[1], rgb[2], HALO_ALPHA * a);
		batch.draw(glow, x[i] - sz, y[i] - sz, sz * 2, sz * 2);
		Palette.sparkle(1, 0.75f, rgb);
		batch.setColor(rgb[0], rgb[1], rgb[2], CORE_ALPHA * a);
		float core = sz * CORE_OF_HALO;
		batch.draw(glow, x[i] - core, y[i] - core, core * 2, core * 2);
	}
}
