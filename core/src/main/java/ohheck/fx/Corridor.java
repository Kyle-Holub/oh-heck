package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.ui.Assets;
import ohheck.ui.Painter;

/*
 * The corridor to a champion, walked in 3D: walls, floor and ceiling as short projected slabs, each corner lit by
 * the flickering torches near it and lost to darkness with distance, so the light falls smoothly along it. Chapters 3
 * and 4 walk torchlit stone; chapters 1 and 2 a tavern's back passage: plaster over panelled wainscot, floorboards
 * under a red runner, timber beams across the ceiling, paintings, side doors and a shelf of bottles.
 * It ends at the champion's door. walk(p) goes from the entrance (0) to the door (1).
 */
public final class Corridor {

	static final float FOCAL = 700f, HALF_H = 230f, FOG = 1300f;
	private static final float HALF_W = 250f, LENGTH = 3400f, STOP_SHORT = 520f, STRIDE = 1.9f, BOB = 7f;
	private static final float SLAB = 50f, NEAR = 30f, TILE = 230f, OFF_THE_WALL = 0.5f;
	private static final int STRIPS = 8, PIECES = 4;
	private static final float RUG_HALF = 110f, RUG_TILE = 256f, RUG_FROM = 80f, RUG_STOPS_SHORT = 200f;
	private static final float BEAM_EVERY = 420f, BEAM_FIRST = 260f, BEAM_H = 28f, BEAM_D = 36f, BEAM_SHADE = 0.75f;
	private static final float TORCH_EVERY = 560f, TORCH_FIRST = 380f, TORCH_Y = 50f, TORCH_REACH = 300f, TORCH_OFF_WALL = 14f,
			TORCH_NEAREST = NEAR * 3, AMBIENT = 0.04f, BRIGHTEST = 1.2f, EXPOSURE = 1.4f, FLAME = 120f, FLICKER_MIDDLE = 0.85f;
	private static final Color WARM = new Color(1f, 0.68f, 0.38f, 1f), FLAME_TINT = new Color(1f, 0.62f, 0.25f, 1f),
			FLAME_BODY = new Color(1f, 0.82f, 0.5f, 1f), FLAME_CORE = new Color(1f, 0.95f, 0.8f, 1f), IRON = new Color(0.12f, 0.096f, 0.072f, 1f);

	private enum Side {
		LEFT, RIGHT
	}

	private enum Surface {
		LEFT_WALL(-HALF_W, -HALF_H, -HALF_W, HALF_H, true), RIGHT_WALL(HALF_W, HALF_H, HALF_W, -HALF_H, true),
		FLOOR(-HALF_W, -HALF_H, HALF_W, -HALF_H, false), CEILING(HALF_W, HALF_H, -HALF_W, HALF_H, false);

		final float x0, y0, x1, y1;
		final boolean wall;

		Surface(float x0, float y0, float x1, float y1, boolean wall) {
			this.x0 = x0;
			this.y0 = y0;
			this.x1 = x1;
			this.y1 = y1;
			this.wall = wall;
		}
	}

	private record OnWall(Side side, float z0, float z1, float y0, float y1, int art) {
	}

	private static final OnWall[] ON_WALLS = { new OnWall(Side.LEFT, 600, 760, 10, 210, 0),
			new OnWall(Side.LEFT, 1050, 1250, -HALF_H, 130, 2), new OnWall(Side.LEFT, 2200, 2360, 10, 210, 1),
			new OnWall(Side.LEFT, 2850, 3070, 0, 170, 3), new OnWall(Side.RIGHT, 650, 870, 0, 170, 3),
			new OnWall(Side.RIGHT, 1200, 1360, 10, 210, 1), new OnWall(Side.RIGHT, 1650, 1850, -HALF_H, 130, 2),
			new OnWall(Side.RIGHT, 2300, 2460, 10, 210, 0) };

	private final Painter paint;
	private final Assets assets;
	private final SpriteBatch batch;
	private final ChampionsDoor door;
	private final float[] quad = new float[20];
	private final Color light = new Color(1f, 0.85f, 0.6f, 1f);
	private float time, camera, bob, shade = 1;
	private float cx, cy;
	private int vertex;
	private boolean tavern;

	public Corridor(Painter paint) {
		this.paint = paint;
		this.assets = paint.assets;
		this.batch = paint.batch;
		this.door = new ChampionsDoor(paint);
	}

	public void enter(boolean tavernPassage, Color champion) {
		tavern = tavernPassage;
		light.set(champion);
		door.lit(champion);
	}

	public void update(float dt) {
		time += dt;
		door.update(dt);
	}

	public void walk(float progress) {
		camera = progress * (LENGTH - STOP_SHORT);
		bob = MathUtils.sin(progress * STRIDE * MathUtils.PI2 * 2) * BOB * (1 - progress);
		door.approached(progress);
	}

	public void draw(float w, float h) {
		cx = w / 2;
		cy = h / 2 + bob;
		passage();
		endWall();
		door.draw(cx, cy, LENGTH - camera);
		if (tavern) {
			for (OnWall o : ON_WALLS) {
				onWall(o);
			}
			beams();
		}
		torches();
	}

	private void passage() {
		Texture floor = tavern ? assets.tavernFloor : assets.stoneFloor, ceiling = tavern ? assets.tavernCeiling : assets.stoneWall;
		for (float z = LENGTH - SLAB; z >= camera - SLAB; z -= SLAB) {
			float near = Math.max(z, camera + NEAR), far = z + SLAB;
			if (far <= near) {
				continue;
			}
			slab(wall(), Surface.LEFT_WALL, near, far);
			slab(wall(), Surface.RIGHT_WALL, near, far);
			slab(floor, Surface.FLOOR, near, far);
			slab(ceiling, Surface.CEILING, near, far);
			if (tavern && far > RUG_FROM && near < LENGTH - RUG_STOPS_SHORT) {
				rug(near, far);
			}
		}
	}

	private Texture wall() {
		return tavern ? assets.tavernWall : assets.stoneWall;
	}

	private void slab(Texture t, Surface s, float near, float far) {
		float uNear = surfaceU(s.wall, near), uFar = surfaceU(s.wall, far);
		for (int k = 0; k < STRIPS; k++) {
			float ax = strip(s.x0, s.x1, k), ay = strip(s.y0, s.y1, k), bx = strip(s.x0, s.x1, k + 1), by = strip(s.y0, s.y1, k + 1);
			float va = surfaceV(s.wall, ay, ax), vb = surfaceV(s.wall, by, bx);
			corner(ax, ay, near, uNear, va);
			corner(bx, by, near, uNear, vb);
			corner(bx, by, far, uFar, vb);
			corner(ax, ay, far, uFar, va);
			drawQuad(t);
		}
	}

	private static float strip(float from, float to, int k) {
		return MathUtils.lerp(from, to, (float) k / STRIPS);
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

	private void rug(float near, float far) {
		float y = -HALF_H + OFF_THE_WALL;
		corner(-RUG_HALF, y, near, near / RUG_TILE, 0);
		corner(RUG_HALF, y, near, near / RUG_TILE, 1);
		corner(RUG_HALF, y, far, far / RUG_TILE, 1);
		corner(-RUG_HALF, y, far, far / RUG_TILE, 0);
		drawQuad(assets.tavernRug);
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

	private void onWall(OnWall o) {
		float x = o.side() == Side.LEFT ? -HALF_W + OFF_THE_WALL : HALF_W - OFF_THE_WALL, nearest = camera + NEAR;
		for (int i = 0; i < PIECES; i++) {
			float ua = (float) i / PIECES, ub = (float) (i + 1) / PIECES;
			float za = MathUtils.lerp(o.z0(), o.z1(), ua), zb = MathUtils.lerp(o.z0(), o.z1(), ub);
			if (zb <= nearest) {
				continue;
			}
			if (za < nearest) {
				ua = MathUtils.lerp(ua, ub, (nearest - za) / (zb - za));
				za = nearest;
			}
			if (o.side() == Side.RIGHT) {
				ua = 1 - ua;
				ub = 1 - ub;
			}
			corner(x, o.y0(), za, ua, 1);
			corner(x, o.y0(), zb, ub, 1);
			corner(x, o.y1(), zb, ub, 0);
			corner(x, o.y1(), za, ua, 0);
			drawQuad(wallArt(o.art()));
		}
	}

	private void beams() {
		int last = (int) ((LENGTH - BEAM_FIRST) / BEAM_EVERY);
		shade = BEAM_SHADE;
		for (int i = last; i >= 0; i--) {
			float z = BEAM_FIRST + i * BEAM_EVERY;
			if (z > camera + NEAR) {
				beam(z);
			}
		}
		shade = 1;
	}

	private void beam(float z) {
		float low = HALF_H - BEAM_H;
		for (int k = 0; k < STRIPS; k++) {
			float xa = strip(-HALF_W, HALF_W, k), xb = strip(-HALF_W, HALF_W, k + 1);
			corner(xa, low, z, xa / TILE, 0);
			corner(xb, low, z, xb / TILE, 0);
			corner(xb, low, z + BEAM_D, xb / TILE, 0.15f);
			corner(xa, low, z + BEAM_D, xa / TILE, 0.15f);
			drawQuad(assets.tavernCeiling);
			corner(xa, low, z, xa / TILE, 0.2f);
			corner(xb, low, z, xb / TILE, 0.2f);
			corner(xb, HALF_H, z, xb / TILE, 0.32f);
			corner(xa, HALF_H, z, xa / TILE, 0.32f);
			drawQuad(assets.tavernCeiling);
		}
	}

	private void endWall() {
		for (int k = 0; k < STRIPS; k++) {
			float xa = strip(-HALF_W, HALF_W, k), xb = strip(-HALF_W, HALF_W, k + 1), ua = surfaceU(true, xa), ub = surfaceU(true, xb);
			corner(xa, -HALF_H, LENGTH, ua, surfaceV(true, -HALF_H, xa));
			corner(xb, -HALF_H, LENGTH, ub, surfaceV(true, -HALF_H, xb));
			corner(xb, HALF_H, LENGTH, ub, surfaceV(true, HALF_H, xb));
			corner(xa, HALF_H, LENGTH, ua, surfaceV(true, HALF_H, xa));
			drawQuad(wall());
		}
	}

	private void corner(float x, float y, float z, float u, float v) {
		float depth = z - camera;
		quad[vertex++] = cx + FOCAL * x / depth;
		quad[vertex++] = cy + FOCAL * y / depth;
		quad[vertex++] = lightAt(x, y, z);
		quad[vertex++] = u;
		quad[vertex++] = v;
	}

	private void drawQuad(Texture t) {
		batch.draw(t, quad, 0, quad.length);
		vertex = 0;
	}

	private float lightAt(float x, float y, float z) {
		float unfogged = (float) Math.exp(-(z - camera) / FOG) * shade;
		float torch = Math.min(BRIGHTEST, AMBIENT + torchLight(x, y, z)) * EXPOSURE, fromDoor = door.lightAt(x, y + HALF_H, LENGTH - z);
		return Color.toFloatBits(Math.min(1, (torch * WARM.r + fromDoor * light.r) * unfogged),
				Math.min(1, (torch * WARM.g + fromDoor * light.g) * unfogged), Math.min(1, (torch * WARM.b + fromDoor * light.b) * unfogged), 1f);
	}

	private float torchLight(float x, float y, float z) {
		float sum = 0;
		for (int i = 0; torchZ(i) < LENGTH; i++) {
			float dx = x - torchX(i), dy = y - TORCH_Y, dz = z - torchZ(i);
			float d2 = (dx * dx + dy * dy + dz * dz) / (TORCH_REACH * TORCH_REACH);
			sum += flicker(i) / (1 + d2 * d2);
		}
		return sum;
	}

	private static float torchX(int i) {
		return (i % 2 == 0 ? -1 : 1) * (HALF_W - TORCH_OFF_WALL);
	}

	private static float torchZ(int i) {
		return TORCH_FIRST + i * TORCH_EVERY;
	}

	private float flicker(int i) {
		return FLICKER_MIDDLE + 0.1f * MathUtils.sin(time * 11f + i * 1.7f) + 0.05f * MathUtils.sin(time * 23f + i * 4.1f);
	}

	private void torches() {
		for (int i = 0; torchZ(i) < LENGTH; i++) {
			float depth = torchZ(i) - camera;
			if (depth >= TORCH_NEAREST) {
				torch(i, depth);
			}
		}
		batch.setColor(Color.WHITE);
	}

	private void torch(int i, float depth) {
		float scale = FOCAL / depth, unfogged = (float) Math.exp(-depth / (FOG * 2));
		float x = cx + torchX(i) * scale, y = cy + TORCH_Y * scale, size = FLAME * scale;
		bracket(x, y, size, unfogged);
		flame(x, y, size, flicker(i), unfogged);
	}

	private void bracket(float x, float y, float size, float unfogged) {
		batch.setColor(IRON.r * unfogged, IRON.g * unfogged, IRON.b * unfogged, 1f);
		batch.draw(assets.white, x - size * 0.1f, y - size * 0.55f, size * 0.2f, size * 0.55f);
		batch.draw(assets.white, x - size * 0.2f, y - size * 0.05f, size * 0.4f, size * 0.1f);
	}

	private void flame(float x, float y, float steady, float flicker, float unfogged) {
		float size = steady * flicker, tall = size * (1.1f + flicker - FLICKER_MIDDLE);
		paint.lighting(true);
		paint.tint(FLAME_TINT, 0.35f * unfogged);
		paint.centred(assets.glow, x, y + size * 0.4f, size * 4);
		paint.tint(FLAME_BODY, 0.9f * unfogged);
		batch.draw(assets.glow, x - size * 0.35f, y - size * 0.2f, size * 0.7f, tall);
		paint.tint(FLAME_CORE, unfogged);
		paint.centred(assets.glow, x, y + size * 0.2f, size * 0.3f, size * 0.5f);
		paint.lighting(false);
	}
}
