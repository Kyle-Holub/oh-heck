package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/* A fixed pool of particles shared by Sparks, Motes and Fireworks; nothing is allocated after creation. */
abstract class ParticlePool {

	final int max;
	final float[] x, y, vx, vy, life, maxLife, size;
	float clock;

	ParticlePool(int max) {
		this.max = max;
		x = new float[max];
		y = new float[max];
		vx = new float[max];
		vy = new float[max];
		life = new float[max];
		maxLife = new float[max];
		size = new float[max];
	}

	int free() {
		for (int i = 0; i < max; i++) {
			if (life[i] <= 0) {
				return i;
			}
		}
		return -1;
	}

	void born(int i, float px, float py, float pvx, float pvy) {
		x[i] = px;
		y[i] = py;
		vx[i] = pvx;
		vy[i] = pvy;
	}

	void lasting(int i, float lifetime, float sz) {
		maxLife[i] = life[i] = lifetime;
		size[i] = sz;
	}

	boolean alive(int i) {
		return life[i] > 0;
	}

	float age(int i) {
		return 1 - life[i] / maxLife[i];
	}

	public boolean active() {
		for (int i = 0; i < max; i++) {
			if (life[i] > 0) {
				return true;
			}
		}
		return false;
	}

	public void step(float dt) {
		clock += dt;
		for (int i = 0; i < max; i++) {
			if (life[i] <= 0) {
				continue;
			}
			life[i] -= dt;
			accelerate(i, dt);
			x[i] += vx[i] * dt;
			y[i] += vy[i] * dt;
		}
	}

	public void draw(SpriteBatch batch, Texture glow) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (int i = 0; i < max; i++) {
			if (alive(i)) {
				drawOne(batch, glow, i);
			}
		}
		batch.setColor(Color.WHITE);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	abstract void drawOne(SpriteBatch batch, Texture glow, int i);

	void accelerate(int i, float dt) {
	}
}
