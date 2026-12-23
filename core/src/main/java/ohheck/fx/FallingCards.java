package ohheck.fx;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;

import ohheck.rules.Card;
import ohheck.rules.Rank;
import ohheck.rules.Suit;
import ohheck.ui.Assets;
import ohheck.ui.Quad;

/*
 * Playing cards tumbling down the screen in 3D, projected through a pinhole camera each frame, with a SparkleField
 * among them. The camera can fly forward through them (fly), leaving sparkle streaks behind it as it rushes. Banks of
 * mist drift among the sparkles, drawn only when asked for (drawMist).
 */
public final class FallingCards {

	public static final float STREAK_STEP = 1 / 30f;
	static final float FOCAL = 700f, NEAR = 450f, FAR = 2300f, PASSED = 40f, NEAR_FADE = 260f;
	static final float FOCUS = 1050f;
	private static final float BLURS_NEAR = 420f, BLURS_FAR = 950f;
	private static final float SHARP = 0.02f, BLURRED = 0.98f, BLUR_IN = 3f;
	private static final float CARD_W = Assets.CARD_W * 1.6f, CARD_H = Assets.CARD_H * 1.6f;
	private static final float GONE_BELOW = CARD_H * 1.5f;
	private static final int GRID_X = 3, GRID_Y = 4;
	private static final int AT_START = 22, MAX_CARDS = 110;
	private static final Vector3 LIGHT = new Vector3(-0.3f, 0.6f, -0.75f).nor();
	private static final Vector3 VIEW_LIGHT = new Vector3();
	private static final float WARM_R = 1f, WARM_G = 0.9f, WARM_B = 0.76f;
	private static final float BRIGHTEST = 0.94f;
	private static final int GLOSS = 40;
	private static final float GLINT_LEAST = 0.04f, GLINT_MOST = 0.7f;
	private static final Comparator<Flake> FAR_FIRST = (a, b) -> Float.compare(b.pos.z, a.pos.z);

	private static final class Flake {
		final Vector3 pos = new Vector3();
		final Quaternion rot = new Quaternion();
		final Vector3 axis = new Vector3();
		float fall, spin, swayAmp, swayFreq, swayPhase, age, glint;
		Card card;
	}

	private final Assets assets;
	private final Random rng;
	private final SparkleField sparkles;
	private final List<Flake> flakes = new ArrayList<Flake>();
	private final List<Flake> glinting = new ArrayList<Flake>();
	private float time, spawnDebt, camera, rush;
	private boolean falling = true;
	private float fallingFor;
	private final boolean fromEmpty;
	private final float period, phase;
	private SpriteBatch batch;
	private float cx, cy;

	private final Vector3 corner = new Vector3(), facing = new Vector3(), toCam = new Vector3();
	private final Quaternion turn = new Quaternion();
	private final float[] gridX = new float[(GRID_X + 1) * (GRID_Y + 1)];
	private final float[] gridY = new float[(GRID_X + 1) * (GRID_Y + 1)];
	private final Quad quad = new Quad();

	public FallingCards(Assets assets, Random rng) {
		this(assets, rng, false);
	}

	public FallingCards(Assets assets, Random rng, boolean fromEmpty) {
		this.fromEmpty = fromEmpty;
		this.assets = assets;
		this.rng = rng;
		this.sparkles = new SparkleField(assets, rng);
		this.period = 9f + rng.nextFloat() * 8f;
		this.phase = rng.nextFloat() * MathUtils.PI2;
	}

	public void fly(float cameraZ, float rushPerFrame) {
		camera = cameraZ;
		rush = rushPerFrame;
	}

	public boolean active() {
		return !flakes.isEmpty();
	}

	private float spawnRate() {
		float e = 0.5f + 0.5f * MathUtils.sin(MathUtils.PI2 * time / period + phase);
		float opening = fromEmpty ? 14f * (float) Math.exp(-fallingFor / 2.5f) : 0f;
		return 1.5f + 13f * e * e * e + opening;
	}

	public void setFalling(boolean falling) {
		this.falling = falling;
	}

	public void update(float dt, float viewW, float viewH) {
		if (flakes.isEmpty() && time == 0 && !fromEmpty) {
			for (int i = 0; i < AT_START; i++) {
				spawn(viewW, viewH, false);
			}
		}
		time += dt;
		sparkles.update(dt, time, viewW, viewH);
		if (falling) {
			spawnFalling(dt, viewW, viewH);
		}
		for (Iterator<Flake> it = flakes.iterator(); it.hasNext();) {
			Flake f = it.next();
			move(f, dt);
			if (f.pos.y < -(halfH(f.pos.z, viewH) + GONE_BELOW)) {
				it.remove();
			}
		}
	}

	private void spawnFalling(float dt, float viewW, float viewH) {
		fallingFor += dt;
		spawnDebt += spawnRate() * dt;
		while (spawnDebt >= 1f) {
			spawnDebt -= 1f;
			if (flakes.size() < MAX_CARDS) {
				spawn(viewW, viewH, true);
			}
		}
	}

	private void move(Flake f, float dt) {
		f.age += dt;
		f.pos.y -= f.fall * dt;
		f.pos.x += f.swayAmp * MathUtils.cos(f.swayFreq * f.age + f.swayPhase) * dt;
		turn.set(f.axis, f.spin * dt);
		f.rot.set(turn.mul(f.rot)).nor();
	}

	static float halfH(float z, float viewH) {
		return viewH / 2 * z / FOCAL;
	}

	static float halfW(float z, float viewW) {
		return viewW / 2 * z / FOCAL;
	}

	private void spawn(float viewW, float viewH, boolean aboveScreen) {
		Flake f = new Flake();
		float z = between(NEAR, FAR - NEAR);
		float hw = halfW(z, viewW) * 1.15f, hh = halfH(z, viewH);
		f.pos.set((rng.nextFloat() * 2 - 1) * hw, aboveScreen ? hh + CARD_H : (rng.nextFloat() * 2 - 1) * hh, z);
		f.fall = between(180f, 220f);
		f.swayAmp = between(40f, 120f);
		f.swayFreq = between(1f, 2.5f);
		f.swayPhase = rng.nextFloat() * MathUtils.PI2;
		f.axis.setToRandomDirection();
		f.spin = between(90f, 330f) * (rng.nextBoolean() ? 1 : -1);
		corner.setToRandomDirection();
		f.rot.set(corner, rng.nextFloat() * 360f);
		f.card = Card.of(Rank.values()[rng.nextInt(13)], Suit.values()[rng.nextInt(4)]);
		flakes.add(f);
	}

	private float between(float least, float range) {
		return least + rng.nextFloat() * range;
	}

	public void draw(SpriteBatch batch, float cx, float cy) {
		this.batch = batch;
		this.cx = cx;
		this.cy = cy;
		Collections.sort(flakes, FAR_FIRST);
		sparkles.moveWith(camera, rush, time);
		sparkles.draw(batch, cx, cy, true);
		glinting.clear();
		for (Flake f : flakes) {
			drawFlake(f);
		}
		sparkles.draw(batch, cx, cy, false);
		drawGlints();
	}

	static float defocus(float z) {
		return MathUtils.clamp(z < FOCUS ? (FOCUS - z) / BLURS_NEAR : (z - FOCUS) / BLURS_FAR, 0f, 1f);
	}

	private void drawFlake(Flake f) {
		float z = f.pos.z - camera;
		if (z < PASSED) {
			return;
		}
		boolean front = showsFace(f);
		float b = shade(f, z);
		float d = defocus(z), near = MathUtils.clamp((z - PASSED) / NEAR_FADE, 0f, 1f);
		noticeGlint(f, d);

		if (d > SHARP) {
			TextureRegion blur = front ? assets.blurredFace(f.card) : assets.blurredBack();
			float grow = 1f / (1f - 2f * Assets.blurMarginX()), growY = 1f / (1f - 2f * Assets.blurMarginY());
			float a = Math.min(1f, d * BLUR_IN) * near;
			drawQuad(f, blur, CARD_W * grow, CARD_H * growY, Color.toFloatBits(b * WARM_R, b * WARM_G, b * WARM_B, a));
		}
		if (d < BLURRED) {
			TextureRegion r = front ? assets.face(f.card) : assets.back();
			drawQuad(f, r, CARD_W, CARD_H, Color.toFloatBits(b * WARM_R, b * WARM_G, b * WARM_B, (1f - d) * near));
		}
	}

	private Vector3 faceNormal(Flake f) {
		facing.set(0, 0, -1);
		f.rot.transform(facing);
		return facing;
	}

	private boolean showsFace(Flake f) {
		return faceNormal(f).dot(toCamera(f).nor()) > 0;
	}

	private Vector3 toCamera(Flake f) {
		return toCam.set(-f.pos.x, -f.pos.y, camera - f.pos.z);
	}

	private float shade(Flake f, float z) {
		float lit = 0.38f + 0.62f * Math.abs(faceNormal(f).dot(LIGHT));
		float depth = MathUtils.clamp((z - NEAR) / (FAR - NEAR), 0f, 1f);
		return Math.min(BRIGHTEST, lit * MathUtils.lerp(1.05f, 0.42f, depth));
	}

	private void noticeGlint(Flake f, float blur) {
		VIEW_LIGHT.set(LIGHT).add(toCamera(f).nor()).nor();
		float spec = (float) Math.pow(Math.abs(faceNormal(f).dot(VIEW_LIGHT)), GLOSS) * (1 - blur);
		if (spec > GLINT_LEAST) {
			f.glint = spec;
			glinting.add(f);
		}
	}

	private void drawGlints() {
		if (glinting.isEmpty()) {
			return;
		}
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (Flake f : glinting) {
			TextureRegion r = showsFace(f) ? assets.face(f.card) : assets.back();
			drawQuad(f, r, CARD_W, CARD_H, Color.toFloatBits(1f, 0.88f, 0.62f, Math.min(GLINT_MOST, f.glint)));
		}
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	private void drawQuad(Flake f, TextureRegion r, float w, float h, float color) {
		for (int j = 0; j <= GRID_Y; j++) {
			for (int i = 0; i <= GRID_X; i++) {
				corner.set(((float) i / GRID_X - 0.5f) * w, ((float) j / GRID_Y - 0.5f) * h, 0);
				f.rot.transform(corner);
				corner.add(f.pos);
				corner.z -= camera;
				if (corner.z < 1f) {
					return;
				}
				int k = j * (GRID_X + 1) + i;
				gridX[k] = cx + FOCAL * corner.x / corner.z;
				gridY[k] = cy + FOCAL * corner.y / corner.z;
			}
		}

		float u0 = r.getU(), u1 = r.getU2(), vTop = r.getV(), vBottom = r.getV2();
		for (int j = 0; j < GRID_Y; j++) {
			for (int i = 0; i < GRID_X; i++) {
				float ua = MathUtils.lerp(u0, u1, (float) i / GRID_X);
				float ub = MathUtils.lerp(u0, u1, (float) (i + 1) / GRID_X);
				float va = MathUtils.lerp(vBottom, vTop, (float) j / GRID_Y);
				float vb = MathUtils.lerp(vBottom, vTop, (float) (j + 1) / GRID_Y);
				int under = j * (GRID_X + 1) + i, over = (j + 1) * (GRID_X + 1) + i;
				quad.corner(gridX[under], gridY[under], color, ua, va)
						.corner(gridX[over], gridY[over], color, ua, vb)
						.corner(gridX[over + 1], gridY[over + 1], color, ub, vb)
						.corner(gridX[under + 1], gridY[under + 1], color, ub, va)
						.draw(batch, r.getTexture());
			}
		}
	}

	public void drawMist(SpriteBatch batch, float cx, float cy) {
		drawMist(batch, cx, cy, 1);
	}

	public void drawMist(SpriteBatch batch, float cx, float cy, float alpha) {
		sparkles.moveWith(camera, rush, time);
		sparkles.drawMist(batch, cx, cy, alpha);
	}
}
