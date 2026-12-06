package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.ui.Assets;

/*
 * The corridor to a champion, walked in 3D: walls, floor and ceiling as short projected slabs, each corner lit by
 * the flickering torches near it and lost to darkness with distance, so the light falls smoothly along it. Chapters 3
 * and 4 walk torchlit stone; chapters 1 and 2 a tavern's back passage: plaster over panelled wainscot, floorboards
 * under a red runner, timber beams across the ceiling, paintings, side doors, barrels and a shelf of bottles.
 * It ends at a heavy door, ajar, the champion's light leaking from the crack across the floor and walls, with fog
 * curling out of the doorway and sparks of that light drifting from it; the door swings open as the walk ends onto a
 * dark room lit by one point of that light far back in it, motes twinkling between, and the fog and sparks pour out. walk(p) goes from the entrance (0) to the door (1).
 */
public final class Corridor {

	private static final float FOCAL = 700f, HALF_W = 250f, HALF_H = 230f, LENGTH = 3400f, SLAB = 50f, NEAR = 30f,
			TILE = 230f, FOG = 1300f, AMBIENT = 0.04f, TORCH_EVERY = 560f, TORCH_FIRST = 380f, TORCH_Y = 50f,
			TORCH_REACH = 300f, STOP_SHORT = 520f, STRIDE = 1.9f, BOB = 7f, FLAME = 120f, DOOR_W = 220f, DOOR_H = 360f,
			DOOR_FRAME = 18f, DOOR_REACH = 700f, DOOR_GLOW = 1.6f, CRACK = 0.06f, AJAR = 0.2f, SWING_FROM = 0.8f,
			BEAM_EVERY = 420f, BEAM_FIRST = 260f, BEAM_H = 28f, BEAM_D = 36f, RUG_HALF = 110f, RUG_TILE = 256f;
	private static final int STRIPS = 8, PIECES = 4, WISPS = 16, DOOR_SPARKS = 44, MOTES = 40;
	private static final float ROOM = 1400f, ROOM_LIGHT_Y = 40f, CORE = 26f, HALO = 150f, FLARE = 340f, MOTE_SIZE = 7f;
	private static final float WISP_RATE = 0.12f, WISP_ALPHA = 0.5f, SPARK_RATE = 0.3f, SPARK_SIZE = 5f;
	private static final Color MIST = new Color(0.55f, 0.55f, 0.6f, 1f);
	private static final Color WARM = new Color(1f, 0.68f, 0.38f, 1f), FLAME_TINT = new Color(1f, 0.62f, 0.25f, 1f);

	private enum Side {
		LEFT, RIGHT
	}

	private record OnWall(Side side, float z0, float z1, float y0, float y1, int art) {
	}

	private record OnFloor(float x0, float x1, float z, float height) {
	}

	private static final OnWall[] ON_WALLS = { new OnWall(Side.LEFT, 600, 760, 10, 210, 0),
			new OnWall(Side.LEFT, 1050, 1250, -HALF_H, 130, 2), new OnWall(Side.LEFT, 2200, 2360, 10, 210, 1),
			new OnWall(Side.LEFT, 2850, 3070, 0, 170, 3), new OnWall(Side.RIGHT, 650, 870, 0, 170, 3),
			new OnWall(Side.RIGHT, 1200, 1360, 10, 210, 1), new OnWall(Side.RIGHT, 1650, 1850, -HALF_H, 130, 2),
			new OnWall(Side.RIGHT, 2300, 2460, 10, 210, 0) };
	private static final OnFloor[] BARRELS = { new OnFloor(-HALF_W + 8, -HALF_W + 108, 1800, 125),
			new OnFloor(-HALF_W + 70, -HALF_W + 170, 1860, 125), new OnFloor(HALF_W - 108, HALF_W - 8, 2900, 125) };

	private final Assets assets;
	private final float[] quad = new float[20];
	private final Color light = new Color(1f, 0.85f, 0.6f, 1f), mist = new Color();
	private float time, camera, bob, walked, shade = 1;
	private boolean tavern;

	public Corridor(Assets assets) {
		this.assets = assets;
	}

	public void enter(boolean tavernPassage, Color champion) {
		tavern = tavernPassage;
		light.set(champion);
	}

	public void update(float dt) {
		time += dt;
	}

	public void walk(float progress) {
		walked = progress;
		camera = progress * (LENGTH - STOP_SHORT);
		bob = MathUtils.sin(progress * STRIDE * MathUtils.PI2 * 2) * BOB * (1 - progress);
	}

	private float doorOpen() {
		if (walked < SWING_FROM) {
			return MathUtils.lerp(CRACK, AJAR, walked / SWING_FROM);
		}
		return MathUtils.lerp(AJAR, 1, Ease.IN.apply((walked - SWING_FROM) / (1 - SWING_FROM)));
	}

	public void draw(SpriteBatch batch, float w, float h) {
		float cx = w / 2, cy = h / 2 + bob;
		Texture wall = tavern ? assets.tavernWall : assets.stoneWall, floor = tavern ? assets.tavernFloor : assets.stoneFloor;
		Texture ceiling = tavern ? assets.tavernCeiling : assets.stoneWall;
		for (float z = LENGTH - SLAB; z >= camera - SLAB; z -= SLAB) {
			float near = Math.max(z, camera + NEAR), far = z + SLAB;
			if (far <= near) {
				continue;
			}
			slab(batch, wall, cx, cy, -HALF_W, -HALF_H, -HALF_W, HALF_H, near, far, true);
			slab(batch, wall, cx, cy, HALF_W, HALF_H, HALF_W, -HALF_H, near, far, true);
			slab(batch, floor, cx, cy, -HALF_W, -HALF_H, HALF_W, -HALF_H, near, far, false);
			slab(batch, ceiling, cx, cy, HALF_W, HALF_H, -HALF_W, HALF_H, near, far, false);
			if (tavern && far > 80 && near < LENGTH - 200) {
				rug(batch, cx, cy, near, far);
			}
		}
		endWall(batch, cx, cy);
		if (tavern) {
			for (OnWall o : ON_WALLS) {
				onWall(batch, cx, cy, o);
			}
			for (float z = BEAM_FIRST + (int) ((LENGTH - BEAM_FIRST) / BEAM_EVERY) * BEAM_EVERY; z >= BEAM_FIRST; z -= BEAM_EVERY) {
				for (OnFloor b : BARRELS) {
					if (b.z() < z + BEAM_EVERY && b.z() >= z) {
						barrel(batch, cx, cy, b);
					}
				}
				beam(batch, cx, cy, z);
			}
		}
		torches(batch, cx, cy);
	}

	private void slab(SpriteBatch batch, Texture t, float cx, float cy, float x0, float y0, float x1, float y1, float near,
			float far, boolean wall) {
		for (int k = 0; k < STRIPS; k++) {
			float ax = MathUtils.lerp(x0, x1, (float) k / STRIPS), ay = MathUtils.lerp(y0, y1, (float) k / STRIPS);
			float bx = MathUtils.lerp(x0, x1, (float) (k + 1) / STRIPS), by = MathUtils.lerp(y0, y1, (float) (k + 1) / STRIPS);
			float va = surfaceV(wall, ay, ax), vb = surfaceV(wall, by, bx), un = surfaceU(wall, near), uf = surfaceU(wall, far);
			corner(0, cx, cy, ax, ay, near, un, va);
			corner(5, cx, cy, bx, by, near, un, vb);
			corner(10, cx, cy, bx, by, far, uf, vb);
			corner(15, cx, cy, ax, ay, far, uf, va);
			batch.draw(t, quad, 0, 20);
		}
	}

	private float surfaceU(boolean wall, float z) {
		return tavern && wall ? z / (2 * TILE) : z / TILE;
	}

	private float surfaceV(boolean wall, float y, float x) {
		if (tavern && wall) {
			return (HALF_H - y) / (2 * HALF_H);
		}
		return (wall ? y : x) / TILE;
	}

	private void rug(SpriteBatch batch, float cx, float cy, float near, float far) {
		float y = -HALF_H + 0.5f;
		corner(0, cx, cy, -RUG_HALF, y, near, near / RUG_TILE, 0);
		corner(5, cx, cy, RUG_HALF, y, near, near / RUG_TILE, 1);
		corner(10, cx, cy, RUG_HALF, y, far, far / RUG_TILE, 1);
		corner(15, cx, cy, -RUG_HALF, y, far, far / RUG_TILE, 0);
		batch.draw(assets.tavernRug, quad, 0, 20);
	}

	private Texture wallArt(int art) {
		switch (art) {
		case 0:
			return assets.tavernPaintingA;
		case 1:
			return assets.tavernPaintingB;
		case 2:
			return assets.tavernDoor;
		default:
			return assets.tavernShelf;
		}
	}

	private void onWall(SpriteBatch batch, float cx, float cy, OnWall o) {
		float x = o.side() == Side.LEFT ? -HALF_W + 0.5f : HALF_W - 0.5f;
		for (int i = 0; i < PIECES; i++) {
			float za = MathUtils.lerp(o.z0(), o.z1(), (float) i / PIECES), zb = MathUtils.lerp(o.z0(), o.z1(), (float) (i + 1) / PIECES);
			float ua = (float) i / PIECES, ub = (float) (i + 1) / PIECES;
			if (zb <= camera + NEAR) {
				continue;
			}
			if (za < camera + NEAR) {
				ua = MathUtils.lerp(ua, ub, (camera + NEAR - za) / (zb - za));
				za = camera + NEAR;
			}
			if (o.side() == Side.RIGHT) {
				ua = 1 - ua;
				ub = 1 - ub;
			}
			corner(0, cx, cy, x, o.y0(), za, ua, 1);
			corner(5, cx, cy, x, o.y0(), zb, ub, 1);
			corner(10, cx, cy, x, o.y1(), zb, ub, 0);
			corner(15, cx, cy, x, o.y1(), za, ua, 0);
			batch.draw(wallArt(o.art()), quad, 0, 20);
		}
	}

	private void barrel(SpriteBatch batch, float cx, float cy, OnFloor b) {
		if (b.z() <= camera + NEAR) {
			return;
		}
		float y0 = -HALF_H, y1 = -HALF_H + b.height();
		corner(0, cx, cy, b.x0(), y0, b.z(), 0, 1);
		corner(5, cx, cy, b.x1(), y0, b.z(), 1, 1);
		corner(10, cx, cy, b.x1(), y1, b.z(), 1, 0);
		corner(15, cx, cy, b.x0(), y1, b.z(), 0, 0);
		batch.draw(assets.tavernBarrel, quad, 0, 20);
	}

	private void beam(SpriteBatch batch, float cx, float cy, float z) {
		if (z <= camera + NEAR) {
			return;
		}
		float low = HALF_H - BEAM_H;
		shade = 0.75f;
		for (int k = 0; k < STRIPS; k++) {
			float xa = MathUtils.lerp(-HALF_W, HALF_W, (float) k / STRIPS), xb = MathUtils.lerp(-HALF_W, HALF_W, (float) (k + 1) / STRIPS);
			corner(0, cx, cy, xa, low, z, xa / TILE, 0);
			corner(5, cx, cy, xb, low, z, xb / TILE, 0);
			corner(10, cx, cy, xb, low, z + BEAM_D, xb / TILE, 0.15f);
			corner(15, cx, cy, xa, low, z + BEAM_D, xa / TILE, 0.15f);
			batch.draw(assets.tavernCeiling, quad, 0, 20);
			corner(0, cx, cy, xa, low, z, xa / TILE, 0.2f);
			corner(5, cx, cy, xb, low, z, xb / TILE, 0.2f);
			corner(10, cx, cy, xb, HALF_H, z, xb / TILE, 0.32f);
			corner(15, cx, cy, xa, HALF_H, z, xa / TILE, 0.32f);
			batch.draw(assets.tavernCeiling, quad, 0, 20);
		}
		shade = 1;
	}

	private void corner(int o, float cx, float cy, float x, float y, float z, float u, float v) {
		float depth = z - camera;
		quad[o] = cx + FOCAL * x / depth;
		quad[o + 1] = cy + FOCAL * y / depth;
		float fog = (float) Math.exp(-depth / FOG) * shade, torch = Math.min(1.2f, AMBIENT + torchLight(x, y, z)) * 1.4f;
		float door = doorLight(x, y, z);
		quad[o + 2] = Color.toFloatBits(Math.min(1, (torch * WARM.r + door * light.r) * fog), Math.min(1, (torch * WARM.g + door * light.g) * fog),
				Math.min(1, (torch * WARM.b + door * light.b) * fog), 1f);
		quad[o + 3] = u;
		quad[o + 4] = v;
	}

	private float doorLight(float x, float y, float z) {
		float dx = x / DOOR_REACH, dy = (y + HALF_H - DOOR_H * 0.4f) / DOOR_REACH, dz = (LENGTH - z) / DOOR_REACH;
		float d2 = dx * dx + dy * dy + dz * dz;
		return DOOR_GLOW * doorOpen() / (1 + d2 * d2);
	}

	private float torchLight(float x, float y, float z) {
		float sum = 0;
		for (int i = 0; TORCH_FIRST + i * TORCH_EVERY < LENGTH; i++) {
			float tz = TORCH_FIRST + i * TORCH_EVERY, tx = torchX(i), dx = x - tx, dy = y - TORCH_Y, dz = z - tz;
			float d2 = (dx * dx + dy * dy + dz * dz) / (TORCH_REACH * TORCH_REACH);
			sum += flicker(i) / (1 + d2 * d2);
		}
		return sum;
	}

	private static float torchX(int i) {
		return (i % 2 == 0 ? -1 : 1) * (HALF_W - 14);
	}

	private float flicker(int i) {
		return 0.85f + 0.1f * MathUtils.sin(time * 11f + i * 1.7f) + 0.05f * MathUtils.sin(time * 23f + i * 4.1f);
	}

	private void torches(SpriteBatch batch, float cx, float cy) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (int i = 0; TORCH_FIRST + i * TORCH_EVERY < LENGTH; i++) {
			float depth = TORCH_FIRST + i * TORCH_EVERY - camera;
			if (depth < NEAR * 3) {
				continue;
			}
			float scale = FOCAL / depth, fog = (float) Math.exp(-depth / (FOG * 2)), f = flicker(i);
			float x = cx + torchX(i) * scale, y = cy + TORCH_Y * scale, bracket = FLAME * scale, size = bracket * f;
			batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
			float iron = 0.12f * fog;
			batch.setColor(iron, iron * 0.8f, iron * 0.6f, 1f);
			batch.draw(assets.white, x - bracket * 0.1f, y - bracket * 0.55f, bracket * 0.2f, bracket * 0.55f);
			batch.draw(assets.white, x - bracket * 0.2f, y - bracket * 0.05f, bracket * 0.4f, bracket * 0.1f);
			batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
			batch.setColor(FLAME_TINT.r, FLAME_TINT.g, FLAME_TINT.b, 0.35f * fog);
			batch.draw(assets.glow, x - size * 2, y - size * 1.6f, size * 4, size * 4);
			batch.setColor(1f, 0.82f, 0.5f, 0.9f * fog);
			batch.draw(assets.glow, x - size * 0.35f, y - size * 0.2f, size * 0.7f, size * (1.1f + 0.2f * (f - 0.85f) * 5));
			batch.setColor(1f, 0.95f, 0.8f, fog);
			batch.draw(assets.glow, x - size * 0.15f, y - size * 0.05f, size * 0.3f, size * 0.5f);
		}
		batch.setColor(Color.WHITE);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	private void endWall(SpriteBatch batch, float cx, float cy) {
		Texture wall = tavern ? assets.tavernWall : assets.stoneWall;
		for (int k = 0; k < STRIPS; k++) {
			float xa = MathUtils.lerp(-HALF_W, HALF_W, (float) k / STRIPS), xb = MathUtils.lerp(-HALF_W, HALF_W, (float) (k + 1) / STRIPS);
			corner(0, cx, cy, xa, -HALF_H, LENGTH, surfaceU(true, xa), surfaceV(true, -HALF_H, xa));
			corner(5, cx, cy, xb, -HALF_H, LENGTH, surfaceU(true, xb), surfaceV(true, -HALF_H, xb));
			corner(10, cx, cy, xb, HALF_H, LENGTH, surfaceU(true, xb), surfaceV(true, HALF_H, xb));
			corner(15, cx, cy, xa, HALF_H, LENGTH, surfaceU(true, xa), surfaceV(true, HALF_H, xa));
			batch.draw(wall, quad, 0, 20);
		}
		door(batch, cx, cy);
	}

	private void door(SpriteBatch batch, float cx, float cy) {
		float depth = LENGTH - camera, scale = FOCAL / depth, fog = (float) Math.exp(-depth / (FOG * 2)), open = doorOpen();
		float dw = DOOR_W * scale, dh = DOOR_H * scale, x = cx - dw / 2, y = cy - HALF_H * scale, frame = DOOR_FRAME * scale;
		batch.setColor(0.05f, 0.035f, 0.025f, 1f);
		batch.draw(assets.white, x - frame, y, dw + 2 * frame, dh + frame);
		room(batch, cx, cy, x, y, dw, dh, fog * (0.55f + 0.45f * open));
		float shut = 1 - open, leafW = dw * shut, lit = 0.28f + 0.2f * open;
		if (leafW > 0.5f) {
			batch.setColor(lit, lit * 0.92f, lit * 0.85f, 1f);
			batch.draw(assets.tavernDoor, x, y, leafW, dh);
		}
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		float edge = x + leafW, gap = dw - leafW;
		batch.setColor(light.r, light.g, light.b, Math.min(1, 0.7f * fog + 0.3f) * (1 - open) * (1 - open));
		batch.draw(assets.glow, edge - dw * 0.15f, y - dh * 0.05f, gap + dw * 0.3f, dh * 1.1f);
		float spill = gap + dw * 0.5f;
		batch.setColor(light.r, light.g, light.b, 0.8f * fog);
		batch.draw(assets.glow, edge + gap / 2 - spill * 1.2f, y - dh * 0.22f, spill * 2.4f, dh * 0.4f);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		fog(batch, edge + gap / 2, y, dw, dh, fog, open);
		sparks(batch, edge + gap / 2, y, gap + dw * 0.1f, dh, scale, open);
		batch.setColor(Color.WHITE);
	}

	private void room(SpriteBatch batch, float cx, float cy, float x, float y, float dw, float dh, float glow) {
		batch.setColor(light.r * 0.1f, light.g * 0.1f, light.b * 0.1f, 1f);
		batch.draw(assets.white, x, y, dw, dh);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		float far = FOCAL / (LENGTH + ROOM - camera), px = cx, py = cy + ROOM_LIGHT_Y * far, floor = cy - HALF_H * far;
		float flicker = 0.9f + 0.1f * MathUtils.sin(time * 7f) * MathUtils.sin(time * 2.3f + 1f);
		float pool = HALO * 2.4f * far;
		batch.setColor(light.r, light.g, light.b, glow * 0.2f);
		batch.draw(assets.glow, px - pool, floor - pool * 0.06f, pool * 2, pool * 0.12f);
		batch.setColor(light.r, light.g, light.b, glow * 0.22f);
		batch.draw(assets.glow, x - dw * 0.1f, py - dh * 0.6f, dw * 1.2f, dh * 1.2f);
		float halo = HALO * far * flicker;
		batch.setColor(light.r, light.g, light.b, glow * 0.75f);
		batch.draw(assets.glow, px - halo * 1.6f, py - halo * 1.6f, halo * 3.2f, halo * 3.2f);
		batch.setColor(light.r, light.g, light.b, glow);
		batch.draw(assets.glow, px - halo / 2, py - halo / 2, halo, halo);
		float flare = Math.min(FLARE * far, dw * 0.48f) * flicker;
		batch.setColor(light.r, light.g, light.b, glow * 0.6f);
		batch.draw(assets.glow, px - flare, py - halo * 0.06f, flare * 2, halo * 0.12f);
		batch.draw(assets.glow, px - halo * 0.04f, py - flare * 0.5f, halo * 0.08f, flare);
		float core = CORE * far * flicker;
		batch.setColor(1, 1, 1, glow);
		batch.draw(assets.glow, px - core, py - core, core * 2, core * 2);
		motes(batch, x, y, dw, dh, glow);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	private void motes(SpriteBatch batch, float x, float y, float dw, float dh, float glow) {
		for (int i = 0; i < MOTES; i++) {
			float u = (i * 0.618f) % 1f, v = ((i * 0.381f + time * (0.015f + 0.01f * ((i * 0.27f) % 1f))) % 1f);
			float mx = x + dw * (0.05f + 0.9f * u) + MathUtils.sin(time * 0.7f + i * 1.3f) * dw * 0.03f, my = y + dh * v;
			float twinkle = MathUtils.sin(time * (1.5f + (i % 5) * 0.6f) + i * 2.1f);
			float a = glow * twinkle * twinkle * MathUtils.sin(v * MathUtils.PI);
			float size = MOTE_SIZE * (0.5f + (i * 0.53f) % 1f) * dw / DOOR_W;
			batch.setColor(light.r, light.g, light.b, a * 0.7f);
			batch.draw(assets.glow, mx - size, my - size, size * 2, size * 2);
			batch.setColor(1, 1, 1, a);
			batch.draw(assets.glow, mx - size * 0.3f, my - size * 0.3f, size * 0.6f, size * 0.6f);
		}
	}

	private void fog(SpriteBatch batch, float mx, float y, float dw, float dh, float fog, float open) {
		mist.set(MIST).lerp(light, 0.45f);
		for (int i = 0; i < WISPS; i++) {
			float phase = (time * WISP_RATE + i / (float) WISPS) % 1f, side = ((i * 0.618f) % 1f) * 2 - 1;
			float size = dw * (1.2f + 2.6f * phase), wx = mx + side * dw * (0.3f + 1.4f * phase) + MathUtils.sin(time * 0.5f + i) * dw * 0.1f;
			float wy = y + dh * (0.02f + 0.3f * ((i * 0.37f) % 1f)) - size * 0.15f;
			float a = WISP_ALPHA * (0.35f + 0.65f * open) * Math.max(0.6f, Math.min(1, fog * 1.6f)) * MathUtils.sin(phase * MathUtils.PI);
			batch.setColor(mist.r, mist.g, mist.b, a);
			batch.draw(assets.glow, wx - size / 2, wy - size / 2, size, size * 0.6f);
		}
	}

	private void sparks(SpriteBatch batch, float mx, float y, float spread, float dh, float scale, float open) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (int i = 0; i < DOOR_SPARKS; i++) {
			float phase = (time * SPARK_RATE * (0.7f + (i * 0.29f) % 0.6f) + i * 0.618f) % 1f, side = ((i * 0.41f) % 1f) * 2 - 1;
			float sx = mx + side * spread * 0.5f + side * phase * spread * (1.5f + 2f * open);
			float sy = y + dh * (0.1f + 0.75f * ((i * 0.73f) % 1f)) + phase * dh * 0.25f + MathUtils.sin(time * 3f + i) * dh * 0.02f;
			float size = SPARK_SIZE * (0.6f + 2.4f * phase) * Math.max(0.6f, scale * 3f);
			float a = (0.4f + 0.6f * open) * MathUtils.sin(phase * MathUtils.PI);
			batch.setColor(light.r, light.g, light.b, a);
			batch.draw(assets.glow, sx - size / 2, sy - size / 2, size, size);
			batch.setColor(1, 1, 1, a * 0.6f);
			batch.draw(assets.glow, sx - size / 4, sy - size / 4, size / 2, size / 2);
		}
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}
}
