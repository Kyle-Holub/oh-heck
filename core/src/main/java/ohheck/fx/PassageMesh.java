package ohheck.fx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

/*
 * Builds a chapter's corridor (PassageStyle) out of flat pieces, in metres: x across, y up, and z back towards the entrance, so it runs into the
 * minus. The screen it is drawn on has no depth, so the pieces are kept in the order they are drawn: the shell, which
 * nothing is behind, then everything standing in it from the far end to the near, each thing whole. That order never
 * changes, since you only ever walk forward. Every corner carries its place, the way it faces, its spot on the sheet,
 * and four numbers: how shaded it is, how it shines, the lantern whose flame it glows with (or none), and how far it hangs from its string.
 */
final class PassageMesh {

	static final float HALF_W = 1.95f, LONG = 31, DOOR_HALF = 1.18f;
	static final float LANTERN_OUT = HALF_W - 0.42f, LANTERN_Y = 2.12f, STAND_X = -HALF_W + 0.4f, STAND_Z = -25.6f;
	static final float[] LANTERNS = { -3.6f, -8.6f, -13.6f, -18.6f, -23.6f };
	private static final float BOARDS_LONG = 5, ENTRANCE = 0.5f, RUG_HALF = 0.78f, RUG_LONG = 1.5f, WAINSCOT = 1.12f;
	private static final float POST_FIRST = -2, POST_EVERY = 2.5f, STUD_EVERY = 1.1f;
	private static final int NUMBERS = 12, NO_LANTERN = -1, STAVE_SIDES = 16, STAVE_ROWS = 6, FLAGS = 9;
	private static final float WHOLE = 1.2f, SHINY = 0.5f, DULL = 0.06f, POLISHED = 0.22f, METAL = 0.9f;

	private record Thing(float z, float[] corners) {
	}

	private static final float BAY = 2.5f, FIRST_BAY = -3.25f, NEAR_LANTERN = 1, COLUMN = 0.19f, RIB = 0.16f, RIB_DEEP = 0.13f, GLOWS = 7, BACK = 0.02f;
	private static final int BAYS = 11, COLUMN_SIDES = 12;

	private final PassageStyle style;
	private final List<Thing> things = new ArrayList<Thing>();
	private float[] corners = new float[4096];
	private int used;
	private float shade = 1, shine = DULL, lantern = NO_LANTERN;
	private final Vector3 a = new Vector3(), b = new Vector3(), facing = new Vector3();

	private PassageMesh(PassageStyle style) {
		this.style = style;
	}

	static int lanternSide(int i) {
		return i % 2 == 0 ? -1 : 1;
	}

	static Mesh corridor(PassageStyle style) {
		PassageMesh m = new PassageMesh(style);
		m.shell();
		float[] shell = m.taken();
		m.furnish();
		m.things.sort((p, q) -> Float.compare(p.z, q.z));
		m.add(shell);
		for (Thing t : m.things) {
			m.add(t.corners);
		}
		return m.build();
	}

	static Mesh leaf(PassageStyle style, int side) {
		PassageMesh m = new PassageMesh(style);
		m.shine = POLISHED;
		float in = -side * DOOR_HALF, left = Math.min(0, in), right = Math.max(0, in), from = side < 0 ? 0 : 0.5f;
		m.face(at(left, 0, 0.045f), at(right, 0, 0.045f), at(right, style.doorHigh, 0.045f), at(left, style.doorHigh, 0.045f),
				new Patch(PassageCell.LEAVES, from, 0, from + 0.5f, 1));
		m.shade = 0.5f;
		if (style.wooden()) {
			m.box(PassageCell.BEAM, at(DOOR_HALF - 0.01f, style.doorHigh, 0.08f), at(in / 2, style.doorHigh / 2, 0));
		}
		float[] whole = m.taken();
		int face = 4 * NUMBERS;
		float[] frontLast = new float[whole.length];
		System.arraycopy(whole, face, frontLast, 0, whole.length - face);
		System.arraycopy(whole, 0, frontLast, whole.length - face, face);
		m.add(frontLast);
		return m.build();
	}

	private float[] taken() {
		float[] out = Arrays.copyOf(corners, used);
		used = 0;
		return out;
	}

	private void add(float[] more) {
		room(more.length);
		System.arraycopy(more, 0, corners, used, more.length);
		used += more.length;
	}

	private void room(int more) {
		if (used + more > corners.length) {
			corners = Arrays.copyOf(corners, Math.max(corners.length * 2, used + more));
		}
	}

	private Mesh build() {
		int count = used / NUMBERS;
		short[] order = new short[count / 4 * 6];
		for (int i = 0, n = 0; i < count; i += 4) {
			for (int k : new int[] { 0, 1, 2, 2, 3, 0 }) {
				order[n++] = (short) (i + k);
			}
		}
		Mesh mesh = new Mesh(true, count, order.length, new VertexAttribute(Usage.Position, 3, "a_position"),
				new VertexAttribute(Usage.Normal, 3, "a_normal"), new VertexAttribute(Usage.TextureCoordinates, 2, "a_texCoord0"),
				new VertexAttribute(Usage.Generic, 4, "a_extra"));
		mesh.setVertices(corners, 0, used);
		mesh.setIndices(order);
		return mesh;
	}

	private void thing(float z, Runnable drawn) {
		drawn.run();
		things.add(new Thing(z, taken()));
		shade = 1;
		shine = DULL;
		lantern = NO_LANTERN;
	}

	private void corner(Vector3 at, Vector3 normal, float u, float v, float hangs) {
		room(NUMBERS);
		float[] n = { at.x, at.y, at.z, normal.x, normal.y, normal.z, u, v, shade, shine, lantern, hangs };
		System.arraycopy(n, 0, corners, used, NUMBERS);
		used += NUMBERS;
	}

	private record Patch(PassageCell cell, float left, float top, float right, float bottom) {
	}

	private static Patch all(PassageCell cell) {
		return new Patch(cell, 0, 0, 1, 1);
	}

	private void face(Vector3 p, Vector3 q, Vector3 r, Vector3 s, Patch on) {
		facing.set(a.set(q).sub(p)).crs(b.set(s).sub(p)).nor();
		PassageCell cell = on.cell;
		corner(p, facing, cell.u(on.left), cell.v(on.bottom), 0);
		corner(q, facing, cell.u(on.right), cell.v(on.bottom), 0);
		corner(r, facing, cell.u(on.right), cell.v(on.top), 0);
		corner(s, facing, cell.u(on.left), cell.v(on.top), 0);
	}

	private static Vector3 at(float x, float y, float z) {
		return new Vector3(x, y, z);
	}

	private void box(PassageCell cell, Vector3 size, Vector3 middle) {
		box(cell, size, middle, 0);
	}

	private void box(PassageCell cell, Vector3 size, Vector3 middle, float leanDegrees) {
		float c = MathUtils.cosDeg(leanDegrees), s = MathUtils.sinDeg(leanDegrees);
		Vector3[] p = new Vector3[8];
		for (int i = 0; i < p.length; i++) {
			float px = ((i & 1) == 0 ? -size.x : size.x) / 2, py = ((i & 2) == 0 ? -size.y : size.y) / 2, pz = ((i & 4) == 0 ? -size.z : size.z) / 2;
			p[i] = at(middle.x + px * c - py * s, middle.y + px * s + py * c, middle.z + pz);
		}
		float across = Math.min(1, size.x / WHOLE), up = Math.min(1, size.y / WHOLE), deep = Math.min(1, size.z / WHOLE);
		Patch side = new Patch(cell, 0, 0, deep, up), flat = new Patch(cell, 0, 0, across, deep);
		face(p[4], p[5], p[7], p[6], new Patch(cell, 0, 0, across, up));
		face(p[5], p[1], p[3], p[7], side);
		face(p[0], p[4], p[6], p[2], side);
		face(p[6], p[7], p[3], p[2], flat);
		face(p[0], p[1], p[5], p[4], flat);
	}

	private void shell() {
		behindTheDoorway();
		for (float z = ENTRANCE - (float) Math.ceil((LONG + ENTRANCE) / BOARDS_LONG) * BOARDS_LONG; z < ENTRANCE + BOARDS_LONG; z += BOARDS_LONG) {
			float far = Math.max(z, -LONG), near = z + BOARDS_LONG, from = 1 - (near - far) / BOARDS_LONG;
			shine = style == PassageStyle.CASTLE ? METAL : POLISHED;
			floor(far, near, from);
			shine = DULL;
			for (int i = 1; i < style.ceiling.length; i++) {
				ceiling(i, far, near, from);
			}
			walls(far, near, from);
		}
		if (style.wooden()) {
			wainscot();
		}
		shine = DULL;
		for (float z = -1; z > -LONG + 0.6f; z -= RUG_LONG) {
			face(at(-RUG_HALF, 0.012f, z), at(RUG_HALF, 0.012f, z), at(RUG_HALF, 0.012f, z - RUG_LONG), at(-RUG_HALF, 0.012f, z - RUG_LONG), all(PassageCell.RUG));
		}
		if (style.wooden()) {
			rails(-1);
			rails(1);
		}
	}

	private void behindTheDoorway() {
		float beside = HALF_W - DOOR_HALF, above = style.top() - style.doorHigh;
		box(style.wooden() ? PassageCell.BEAM : PassageCell.PANEL, at(HALF_W * 2, above, 0.25f), at(0, style.doorHigh + above / 2, -LONG));
		for (int side = -1; side <= 1; side += 2) {
			box(PassageCell.PANEL, at(beside, style.doorHigh, 0.25f), at(side * (DOOR_HALF + beside / 2), style.doorHigh / 2, -LONG));
		}
	}

	private void floor(float far, float near, float from) {
		PassageCell cell = PassageCell.FLOOR;
		facing.set(0, 1, 0);
		corner(at(-HALF_W, 0, near), facing, cell.u(1), cell.v(0), 0);
		corner(at(HALF_W, 0, near), facing, cell.u(1), cell.v(1), 0);
		corner(at(HALF_W, 0, far), facing, cell.u(from), cell.v(1), 0);
		corner(at(-HALF_W, 0, far), facing, cell.u(from), cell.v(0), 0);
	}

	private void ceiling(int facet, float far, float near, float from) {
		PassageCell cell = PassageCell.CEILING;
		Vector2 left = style.ceiling[facet - 1], right = style.ceiling[facet];
		float last = style.ceiling.length - 1f, atLeft = cell.v(1 - (facet - 1) / last), atRight = cell.v(1 - facet / last);
		facing.set(right.y - left.y, left.x - right.x, 0).nor();
		corner(at(right.x, right.y, near), facing, cell.u(1), atRight, 0);
		corner(at(left.x, left.y, near), facing, cell.u(1), atLeft, 0);
		corner(at(left.x, left.y, far), facing, cell.u(from), atLeft, 0);
		corner(at(right.x, right.y, far), facing, cell.u(from), atRight, 0);
	}

	private void walls(float far, float near, float from) {
		face(at(-HALF_W, 0, near), at(-HALF_W, 0, far), at(-HALF_W, style.walls, far), at(-HALF_W, style.walls, near), new Patch(PassageCell.PLASTER, 1, 0, from, 1));
		float middle = (near + far) / 2, half = (from + 1) / 2;
		rightWall(far, middle, half, 1);
		rightWall(middle, near, from, half);
	}

	private void rightWall(float far, float near, float atFar, float atNear) {
		face(at(HALF_W, 0, far), at(HALF_W, 0, near), at(HALF_W, style.walls, near), at(HALF_W, style.walls, far), new Patch(PassageCell.PLASTER, atFar, 0, atNear, 1));
	}

	private void wainscot() {
		shine = POLISHED;
		for (float z = ENTRANCE; z > -LONG; z -= STUD_EVERY) {
			float far = Math.max(z - STUD_EVERY, -LONG), x = HALF_W - 0.05f;
			face(at(-x, 0, z), at(-x, 0, far), at(-x, WAINSCOT, far), at(-x, WAINSCOT, z), all(PassageCell.PANEL));
			face(at(x, 0, far), at(x, 0, z), at(x, WAINSCOT, z), at(x, WAINSCOT, far), all(PassageCell.PANEL));
		}
	}

	private void rails(int side) {
		shine = POLISHED;
		for (float z = -LONG + STUD_EVERY / 2; z < ENTRANCE; z += STUD_EVERY) {
			box(PassageCell.RAIL, at(0.08f, 0.86f, 0.13f), at(side * (HALF_W - 0.06f), 0.65f, z));
			box(PassageCell.RAIL, at(0.09f, 0.2f, STUD_EVERY), at(side * (HALF_W - 0.06f), 0.1f, z));
			box(PassageCell.RAIL, at(0.14f, 0.1f, STUD_EVERY), at(side * (HALF_W - 0.07f), WAINSCOT + 0.03f, z));
			box(PassageCell.RAIL, at(0.12f, 0.16f, STUD_EVERY), at(side * (HALF_W - 0.06f), style.walls - 0.08f, z));
		}
	}

	private void furnish() {
		thing(-LONG, style == PassageStyle.ROUGH ? this::doorFrame : this::portal);
		for (float z = POST_FIRST; z > -LONG + 1; z -= POST_EVERY) {
			float at = z;
			thing(z, () -> supports(at));
		}
		for (int i = 0; i < LANTERNS.length; i++) {
			int which = i;
			thing(LANTERNS[i], () -> lantern(which));
		}
		if (style == PassageStyle.ROUGH) {
			cellar();
		} else {
			bays();
		}
		thing(STAND_Z, this::stand);
	}

	private void cellar() {
		barrel(HALF_W - 0.45f, 0, -11.2f);
		barrel(HALF_W - 0.42f, 0, -11.95f);
		barrel(HALF_W - 0.45f, 0.88f, -11.55f);
		barrel(-HALF_W + 0.45f, 0, -20.8f);
		barrel(-HALF_W + 0.45f, 0, -6.6f);
		onWall(PassageCell.SHELF, -1, at(1.35f, 1.16f, -17.3f), 1.95f);
		onWall(PassageCell.SHELF, 1, at(1.35f, 1.16f, -22), 1.95f);
		for (float z : new float[] { -6.2f, -12.4f, -19.4f }) {
			thing(z, () -> bunting(z));
		}
	}

	private void bays() {
		for (int bay = 0; bay < BAYS; bay++) {
			float z = FIRST_BAY - bay * BAY;
			for (int side = -1; side <= 1; side += 2) {
				if (!lanternBy(side, z) && Math.abs(z - STAND_Z) > 1) {
					fill(bay + (side > 0 ? 1 : 0), side, z);
				}
			}
		}
	}

	private static boolean lanternBy(int side, float z) {
		for (int i = 0; i < LANTERNS.length; i++) {
			if (lanternSide(i) == side && Math.abs(LANTERNS[i] - z) < NEAR_LANTERN) {
				return true;
			}
		}
		return false;
	}

	private void fill(int which, int side, float z) {
		boolean even = which % 2 == 0;
		switch (style) {
		case PANELLED -> {
			if (even) {
				onWall(PassageCell.SHELF, side, at(1.6f, 1.5f, z), 2.12f);
			} else {
				barrel(side * (HALF_W - 0.4f), 0, z);
			}
		}
		case VAULTED -> {
			if (even) {
				onWall(PassageCell.SHELF, side, at(1.25f, 1.6f, z), 1.3f);
			} else {
				thing(z, () -> knight(side * (HALF_W - 0.42f), z));
			}
		}
		case CASTLE -> {
			if (even) {
				shade = GLOWS;
				onWall(PassageCell.OWN, side, at(1.05f, 1.85f, z), 2);
			} else {
				onWall(PassageCell.SHELF, side, at(1.25f, 1.9f, z), 1.95f);
			}
		}
		case ROUGH -> {
		}
		}
	}

	private void knight(float x, float z) {
		shine = SHINY;
		float half = 0.43f, high = 1.95f;
		face(at(x - half, 0, z), at(x + half, 0, z), at(x + half, high, z), at(x - half, high, z), all(PassageCell.OWN));
	}

	private void doorFrame() {
		shine = POLISHED;
		for (int side = -1; side <= 1; side += 2) {
			box(PassageCell.BEAM, at(0.2f, style.doorHigh + 0.1f, 0.34f), at(side * (DOOR_HALF + 0.1f), style.doorHigh / 2, -LONG + 0.08f));
		}
		box(PassageCell.BEAM, at(DOOR_HALF * 2 + 0.7f, 0.3f, 0.4f), at(0, style.doorHigh + 0.13f, -LONG + 0.1f));
		crown(style.doorHigh + 0.2f, 1);
	}

	private void portal() {
		boolean castle = style == PassageStyle.CASTLE;
		float half = castle ? HALF_W : DOOR_HALF * 320 / 208, high = style.doorHigh * (castle ? 384 / 320f : 332 / 282f), z = -LONG + 0.3f;
		shine = SHINY;
		face(at(-half, 0, z), at(half, 0, z), at(half, high, z), at(-half, high, z), all(PassageCell.PORTAL));
		crown(high - 0.02f, castle ? 1.7f : 1);
	}

	private void crown(float y, float size) {
		shine = SHINY;
		float z = -LONG + 0.33f, half = 0.32f * size, lean = style == PassageStyle.ROUGH ? 0.03f : 0;
		face(at(-half, y, z), at(half, y + lean, z), at(half, y + 0.46f * size, z), at(-half, y + 0.46f * size - lean, z), all(PassageCell.CROWN));
	}

	private void supports(float z) {
		if (style.wooden()) {
			timbers(z);
			return;
		}
		shine = style == PassageStyle.CASTLE ? METAL : DULL;
		ribs(z);
		for (int side = -1; side <= 1; side += 2) {
			float x = side * (HALF_W - 0.04f);
			column(x, z);
			box(PassageCell.RAIL, at(0.56f, 0.14f, 0.52f), at(x, 0.07f, z));
			box(PassageCell.RAIL, at(0.56f, 0.12f, 0.52f), at(x, style.walls - 0.06f, z));
		}
	}

	private void ribs(float z) {
		Vector2[] line = style.ceiling;
		float near = z + RIB_DEEP, far = z - RIB_DEEP;
		for (int i = 1; i < line.length; i++) {
			Vector2 left = line[i - 1], right = line[i], low = inward(i - 1), high = inward(i);
			Patch on = new Patch(PassageCell.BEAM, 0, 0, 0.5f, 0.3f);
			face(at(low.x, low.y, near), at(high.x, high.y, near), at(right.x, right.y, near), at(left.x, left.y, near), on);
			face(at(high.x, high.y, near), at(low.x, low.y, near), at(low.x, low.y, far), at(high.x, high.y, far), on);
		}
	}

	private Vector2 inward(int i) {
		Vector2 here = style.ceiling[i];
		return new Vector2(here.x * (1 - RIB / HALF_W), here.y - RIB * Math.min(1, (here.y - style.walls) / 0.5f));
	}

	private void column(float x, float z) {
		for (int k = 0; k < COLUMN_SIDES; k++) {
			float from = k * 360f / COLUMN_SIDES, to = (k + 1) * 360f / COLUMN_SIDES;
			round(at(x, 0, z), from, (float) k / COLUMN_SIDES, 1);
			round(at(x, 0, z), to, (k + 1f) / COLUMN_SIDES, 1);
			round(at(x, style.walls, z), to, (k + 1f) / COLUMN_SIDES, 0);
			round(at(x, style.walls, z), from, (float) k / COLUMN_SIDES, 0);
		}
	}

	private void round(Vector3 middle, float turn, float across, float down) {
		a.set(MathUtils.sinDeg(turn), 0, MathUtils.cosDeg(turn));
		corner(b.set(middle).mulAdd(a, COLUMN), a, PassageCell.STAVES.u(across), PassageCell.STAVES.v(down), 0);
	}

	private void timbers(float z) {
		float high = style.walls;
		box(PassageCell.BEAM, at(HALF_W * 2, 0.24f, 0.24f), at(0, high - 0.12f, z));
		for (int side = -1; side <= 1; side += 2) {
			box(PassageCell.BEAM, at(0.17f, high, 0.22f), at(side * (HALF_W - 0.085f), high / 2, z));
			if (style == PassageStyle.ROUGH) {
				box(PassageCell.BEAM, at(0.12f, 0.8f, 0.14f), at(side * (HALF_W - 0.36f), high - 0.45f, z), side * 44.7f);
			} else {
				box(PassageCell.RAIL, at(0.32f, 0.2f, 0.34f), at(side * (HALF_W - 0.15f), high - 0.34f, z));
			}
		}
	}

	private void lantern(int i) {
		int side = lanternSide(i);
		float x = side * LANTERN_OUT, y = LANTERN_Y, z = LANTERNS[i];
		shine = METAL;
		box(PassageCell.IRON, at(0.4f, 0.04f, 0.05f), at(side * (HALF_W - 0.24f), y + 0.42f, z));
		box(PassageCell.IRON, at(0.02f, 0.16f, 0.02f), at(x, y + 0.33f, z));
		lantern = i;
		box(PassageCell.WAX, at(0.17f, 0.34f, 0.17f), at(x, y, z));
		lantern = NO_LANTERN;
		for (int corner = 0; corner < 4; corner++) {
			box(PassageCell.IRON, at(0.025f, 0.38f, 0.025f), at(x + (corner % 2 == 0 ? -0.1f : 0.1f), y, z + (corner < 2 ? -0.1f : 0.1f)));
		}
		box(PassageCell.IRON, at(0.25f, 0.04f, 0.25f), at(x, y - 0.2f, z));
		box(PassageCell.IRON, at(0.28f, 0.04f, 0.28f), at(x, y + 0.2f, z));
		box(PassageCell.IRON, at(0.16f, 0.06f, 0.16f), at(x, y + 0.25f, z));
	}

	private void barrel(float x, float y, float z) {
		thing(z, () -> {
			shine = POLISHED;
			for (int row = 0; row < STAVE_ROWS; row++) {
				for (int k = 0; k < STAVE_SIDES; k++) {
					staves(x, y, z, k, row);
				}
			}
			float r = 0.26f;
			for (int k = 0; k < STAVE_SIDES / 2; k++) {
				float a0 = angle(k * 2), a1 = angle(k * 2 + 1), a2 = angle(k * 2 + 2), top = y + 0.86f;
				face(at(x, top, z), at(x + r * MathUtils.sinDeg(a0), top, z + r * MathUtils.cosDeg(a0)), at(x + r * MathUtils.sinDeg(a1), top, z + r * MathUtils.cosDeg(a1)), at(x + r * MathUtils.sinDeg(a2), top, z + r * MathUtils.cosDeg(a2)), new Patch(PassageCell.BEAM, 0.2f, 0.2f, 0.6f, 0.6f));
			}
		});
	}

	private static float angle(int k) {
		return k * 360f / STAVE_SIDES;
	}

	private void staves(float x, float y, float z, int k, int row) {
		float t0 = (float) row / STAVE_ROWS, t1 = (row + 1f) / STAVE_ROWS;
		facing.set(MathUtils.sinDeg(angle(k) + 180f / STAVE_SIDES), 0, MathUtils.cosDeg(angle(k) + 180f / STAVE_SIDES));
		int[][] ring = { { k, 0 }, { k + 1, 0 }, { k + 1, 1 }, { k, 1 } };
		for (int[] c : ring) {
			float t = c[1] == 0 ? t0 : t1, r = 0.26f + 0.075f * MathUtils.sin(t * MathUtils.PI), turn = angle(c[0]);
			a.set(MathUtils.sinDeg(turn), 0.35f * (t - 0.5f), MathUtils.cosDeg(turn)).nor();
			b.set(x + r * MathUtils.sinDeg(turn), y + t * 0.88f, z + r * MathUtils.cosDeg(turn));
			corner(b, a, PassageCell.STAVES.u((float) c[0] / STAVE_SIDES), PassageCell.STAVES.v(1 - t), 0);
		}
	}

	private void onWall(PassageCell cell, int side, Vector3 size, float middle) {
		float glowing = shade, z = size.z, half = size.x / 2, x = side * (HALF_W - (style.wooden() ? 0.13f : BACK)), low = middle - size.y / 2, high = middle + size.y / 2;
		thing(z, () -> {
			shade = glowing;
			shine = SHINY;
			face(at(x, low, z + side * -half), at(x, low, z + side * half), at(x, high, z + side * half), at(x, high, z + side * -half), all(cell));
		});
	}

	private void bunting(float z) {
		facing.set(0, 0, 1);
		for (int k = 0; k < FLAGS; k++) {
			float t = (k + 0.5f) / FLAGS, x = (t - 0.5f) * HALF_W * 2, y = style.walls - 0.3f - MathUtils.sin(t * MathUtils.PI) * 0.34f, lean = (t - 0.5f) * -0.1f;
			PassageCell cloth = k % 2 == 0 ? PassageCell.FLAG : PassageCell.PLAIN_FLAG;
			corner(at(x, y - 0.27f, z), facing, cloth.u(0.5f), cloth.v(0.5f), 0.27f);
			corner(at(x + 0.13f, y - lean, z), facing, cloth.u(0.5f), cloth.v(0.5f), 0);
			corner(at(x, y, z), facing, cloth.u(0.5f), cloth.v(0.5f), 0);
			corner(at(x - 0.13f, y + lean, z), facing, cloth.u(0.5f), cloth.v(0.5f), 0);
		}
	}

	private void stand() {
		box(PassageCell.BEAM, at(0.4f, 0.6f, 0.4f), at(STAND_X, 0.3f, STAND_Z));
		box(PassageCell.RAIL, at(0.5f, 0.05f, 0.5f), at(STAND_X, 0.62f, STAND_Z));
		lantern = LANTERNS.length;
		box(PassageCell.WAX, at(0.06f, 0.16f, 0.06f), at(STAND_X, 0.73f, STAND_Z));
	}
}
