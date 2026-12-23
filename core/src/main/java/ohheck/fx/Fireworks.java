package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.ui.Palette;

/* Rockets that rise and burst into sparks when you win, in shades of the felt's sparkle colour from deep to nearly white. */
public final class Fireworks {

	private static final int ROCKETS = 30, OPENING = 4, FINALE = 7, MAX_SPARKS = 2600, FLASH_SPARKS = 6;
	private static final float SHOW_LENGTH = 5f, OPENING_EVERY = 0.12f, FINALE_AT = SHOW_LENGTH - 1.1f;
	private static final float GRAVITY = 90f, ROCKET_GRAVITY = 300f, DRAG = 1.2f, BURSTS_BELOW = 20f, FROM_Y = -10, HEAD = 10;
	private static final float TWO_TONE = 0.35f, TO_A_SIDE = 0.8f, SPUTTERS_FROM = 0.6f, SPUTTER_RATE = 40f;
	private static final Color HEAD_LIGHT = new Color(1f, 0.85f, 0.5f, 0.9f);

	private final Shade trail = new Shade(1f, 0, 3), flash = new Shade(1f, 0.8f, 1);
	private final Shade[] shades = { new Shade(5f, 0, 3), new Shade(4f, 0, 3), new Shade(3.2f, 0, 2), new Shade(2.2f, 0, 2), trail,
			new Shade(1f, 0.45f, 2), flash };
	private final Rocket[] rockets = new Rocket[ROCKETS];
	private final Sparkles sparks = new Sparkles(MAX_SPARKS);
	private float clock;

	public Fireworks() {
		for (int i = 0; i < ROCKETS; i++) {
			rockets[i] = new Rocket();
		}
	}

	public void show(float w, float h) {
		clock = 0;
		for (Shade s : shades) {
			s.mix();
		}
		for (int i = 0; i < ROCKETS; i++) {
			rockets[i].ready(launchTime(i), w, h);
		}
	}

	public boolean active() {
		for (Rocket r : rockets) {
			if (r.stage != Stage.SPENT) {
				return true;
			}
		}
		return sparks.active();
	}

	public void update(float dt) {
		clock += dt;
		for (Rocket r : rockets) {
			if (r.stage == Stage.WAITING && clock >= r.launchAt) {
				r.stage = Stage.RISING;
			}
			if (r.stage == Stage.RISING) {
				r.rise(dt);
			}
		}
		sparks.step(dt);
	}

	public void draw(SpriteBatch batch, Texture glow) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (Rocket r : rockets) {
			if (r.stage == Stage.RISING) {
				batch.setColor(HEAD_LIGHT);
				batch.draw(glow, r.x - HEAD / 2, r.y - HEAD / 2, HEAD, HEAD);
			}
		}
		sparks.draw(batch, glow);
		batch.setColor(Color.WHITE);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	private static float launchTime(int rocket) {
		if (rocket < OPENING) {
			return rocket * OPENING_EVERY;
		}
		if (rocket < ROCKETS - FINALE) {
			return MathUtils.random(0.4f, SHOW_LENGTH - 1.2f);
		}
		return FINALE_AT + MathUtils.random(0.4f);
	}

	private static float launchAcross() {
		float side = MathUtils.random(0.06f, 0.32f);
		if (!MathUtils.randomBoolean(TO_A_SIDE)) {
			return MathUtils.random(0.35f, 0.65f);
		}
		return MathUtils.randomBoolean() ? side : 1 - side;
	}

	private Shade anyShade() {
		int total = 0;
		for (Shade s : shades) {
			total += s.weight;
		}
		int pick = MathUtils.random(total - 1);
		for (Shade s : shades) {
			pick -= s.weight;
			if (pick < 0) {
				return s;
			}
		}
		return shades[0];
	}

	private static final class Shade {
		private final float depth, toWhite;
		private final int weight;
		private final float[] rgb = new float[3];

		Shade(float depth, float toWhite, int weight) {
			this.depth = depth;
			this.toWhite = toWhite;
			this.weight = weight;
		}

		void mix() {
			Palette.sparkle(depth, toWhite, rgb);
		}
	}

	private enum Stage {
		WAITING, RISING, SPENT
	}

	private final class Rocket {
		private Stage stage = Stage.SPENT;
		private float launchAt, x, y, vx, vy;
		private Shade shade, otherShade;

		void ready(float at, float w, float h) {
			stage = Stage.WAITING;
			launchAt = at;
			x = launchAcross() * w;
			y = FROM_Y;
			float peak = MathUtils.random(0.45f, 0.92f) * h;
			vy = (float) Math.sqrt(2 * ROCKET_GRAVITY * (peak - y));
			vx = MathUtils.random(-30f, 30f);
			shade = anyShade();
			otherShade = MathUtils.randomBoolean(TWO_TONE) ? anyShade() : shade;
		}

		void rise(float dt) {
			vy -= ROCKET_GRAVITY * dt;
			x += vx * dt;
			y += vy * dt;
			int spark = sparks.spawn(x + MathUtils.random(-1f, 1f), y, MathUtils.random(-8f, 8f), MathUtils.random(-30f, -5f));
			sparks.light(spark, MathUtils.random(0.25f, 0.45f), MathUtils.random(3f, 5f), trail, 0.2f);
			if (vy <= BURSTS_BELOW) {
				stage = Stage.SPENT;
				burst();
			}
		}

		private void burst() {
			int count = MathUtils.random(80, 110);
			float speed = MathUtils.random(150f, 260f);
			for (int k = 0; k < count; k++) {
				float angle = MathUtils.PI2 * k / count + MathUtils.random(-0.05f, 0.05f), pace = speed * MathUtils.random(0.75f, 1.05f);
				int spark = sparks.spawn(x, y, MathUtils.cos(angle) * pace, MathUtils.sin(angle) * pace);
				sparks.light(spark, MathUtils.random(1.3f, 2.2f), MathUtils.random(8f, 13f), k % 2 == 0 ? shade : otherShade, 1f);
			}
			for (int k = 0; k < FLASH_SPARKS; k++) {
				int spark = sparks.spawn(x, y, MathUtils.random(-20f, 20f), MathUtils.random(-20f, 20f));
				sparks.light(spark, 0.35f, 26f, flash, 1f);
			}
		}
	}

	private static final class Sparkles extends ParticlePool {
		private final float[] r, g, b, bright;

		Sparkles(int max) {
			super(max);
			r = new float[max];
			g = new float[max];
			b = new float[max];
			bright = new float[max];
		}

		int spawn(float px, float py, float pvx, float pvy) {
			int i = free();
			if (i >= 0) {
				born(i, px, py, pvx, pvy);
			}
			return i;
		}

		void light(int i, float life, float sz, Shade shade, float brightness) {
			if (i < 0) {
				return;
			}
			lasting(i, life, sz);
			r[i] = shade.rgb[0];
			g[i] = shade.rgb[1];
			b[i] = shade.rgb[2];
			bright[i] = brightness;
		}

		@Override
		void accelerate(int i, float dt) {
			vy[i] -= GRAVITY * dt;
			vx[i] *= 1f - DRAG * dt;
			vy[i] *= 1f - DRAG * dt;
		}

		void draw(SpriteBatch batch, Texture glow) {
			for (int i = 0; i < max; i++) {
				if (!alive(i)) {
					continue;
				}
				float age = age(i);
				float a = (1 - age) * bright[i];
				if (age > SPUTTERS_FROM) {
					a *= 0.6f + 0.4f * MathUtils.sin(clock * SPUTTER_RATE + i * 1.7f);
				}
				float big = size[i] * 2.2f;
				batch.setColor(r[i], g[i], b[i], Math.min(1, a * 0.75f));
				batch.draw(glow, x[i] - big / 2, y[i] - big / 2, big, big);
				float core = size[i] * 0.6f;
				batch.setColor(Math.min(1, r[i] + 0.3f), Math.min(1, g[i] + 0.3f), Math.min(1, b[i] + 0.3f), a);
				batch.draw(glow, x[i] - core / 2, y[i] - core / 2, core, core);
			}
		}
	}
}
