package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The campaign's map, inlaid in a walnut tavern table: a tavern for each chapter, marked by a brass medallion, and the
 * brass road between them (polished gold past a cleared chapter, dull ahead), under the light of a lamp held over the
 * current chapter. The map can lie tilted away and below the view, as if seen lying on the table before the eye drops
 * to it, and its road can be part laid. Marker positions are fractions of the map. The labels are drawn apart from the
 * medallions, after the lamplight, so the far chapters stay readable in the shade.
 */
final class ChapterMap {

	private static final float[][] AT = { { 0.15f, 0.36f }, { 0.38f, 0.66f }, { 0.62f, 0.34f }, { 0.85f, 0.64f } };
	private static final float[] TRAIL_FROM = { 0.02f, 0.12f }, TRAIL_TO = { 0.99f, 0.86f };
	private static final String[] ROMAN = { "I", "II", "III", "IV" };
	private static final float SEAL = 104, EMBLEM = 46, PADLOCK = 40, FOCAL = 700f, ROAD = 4.5f, GROOVE = 7, STEP = 5, PIP = 14,
			PIP_GAP = 20, LAMP = 2.6f, LAMP_GLOW = 4.6f;
	private static final int STRIPS = 16, MAX_DOTS = 1200, PER_SEGMENT = 120, PIPS = 4;
	private static final Color GROOVE_SHADE = new Color(0.06f, 0.035f, 0.02f, 0.8f), BRASS_DULL = new Color(0.54f, 0.41f, 0.19f, 1f),
			LAMPLIGHT = new Color(1f, 0.74f, 0.4f, 1f);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Rectangle[] markers = new Rectangle[AT.length];
	private final float[] dotX = new float[MAX_DOTS], dotY = new float[MAX_DOTS];
	private final int[] dotLeg = new int[MAX_DOTS];
	private final boolean[] hidden = new boolean[MAX_DOTS];
	private final float[] quad = new float[20];
	private final Color tint = new Color();
	private int dots;
	private float w, top;

	ChapterMap(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		for (int i = 0; i < markers.length; i++) {
			markers[i] = new Rectangle();
		}
	}

	private static boolean done(Campaign progress, Chapter c, int pip) {
		switch (pip) {
		case 0:
			return progress.won(c, Stage.TABLE);
		case 1:
			return progress.allMade(c);
		case 2:
			return progress.won(c, Stage.FINAL);
		default:
			return progress.cleared(c);
		}
	}

	void layout(float width, float height) {
		if (width == w && height == top) {
			return;
		}
		w = width;
		top = height;
		for (int i = 0; i < AT.length; i++) {
			markers[i].set(AT[i][0] * w - SEAL / 2, AT[i][1] * top - SEAL / 2, SEAL, SEAL);
		}
		dots = 0;
		float lastX = Float.NaN, lastY = 0;
		for (int leg = -1; leg < AT.length; leg++) {
			for (int k = 0; k < PER_SEGMENT; k++) {
				float t = (float) k / PER_SEGMENT;
				float x = spline(leg, t, 0) * w, y = spline(leg, t, 1) * top;
				if (Float.isNaN(lastX) || Math.hypot(x - lastX, y - lastY) >= STEP) {
					if (dots < MAX_DOTS) {
						dotX[dots] = x;
						dotY[dots] = y;
						hidden[dots] = nearMarker(x, y);
						dotLeg[dots++] = leg;
					}
					lastX = x;
					lastY = y;
				}
			}
		}
	}

	private boolean nearMarker(float x, float y) {
		for (Rectangle m : markers) {
			float dx = x - (m.x + m.width / 2), dy = y - (m.y + m.height / 2);
			if (dx * dx + dy * dy < SEAL * SEAL * 0.25f) {
				return true;
			}
		}
		return false;
	}

	private static float spline(int leg, float t, int axis) {
		float p0 = point(leg - 1, axis), p1 = point(leg, axis), p2 = point(leg + 1, axis), p3 = point(leg + 2, axis);
		float t2 = t * t, t3 = t2 * t;
		return 0.5f * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (3 * p1 - p0 - 3 * p2 + p3) * t3);
	}

	private static float point(int i, int axis) {
		return i < 0 ? TRAIL_FROM[axis] : i >= AT.length ? TRAIL_TO[axis] : AT[i][axis];
	}

	Rectangle marker(Chapter c) {
		return markers[c.ordinal()];
	}

	void drawMap(float tilt, float distance, float light, float drop) {
		float cx = w / 2, cy = top / 2 + drop, cos = MathUtils.cosDeg(tilt), sin = MathUtils.sinDeg(tilt);
		float color = tint.set(light, light, light, 1).toFloatBits();
		for (int k = 0; k < STRIPS; k++) {
			float y0 = -top / 2 + top * k / STRIPS, y1 = -top / 2 + top * (k + 1) / STRIPS;
			corner(0, cx, cy, -w / 2, y0, cos, sin, distance, color, 0, 1 - (float) k / STRIPS);
			corner(5, cx, cy, w / 2, y0, cos, sin, distance, color, 1, 1 - (float) k / STRIPS);
			corner(10, cx, cy, w / 2, y1, cos, sin, distance, color, 1, 1 - (float) (k + 1) / STRIPS);
			corner(15, cx, cy, -w / 2, y1, cos, sin, distance, color, 0, 1 - (float) (k + 1) / STRIPS);
			batch.draw(assets.campaignMap, quad, 0, 20);
		}
	}

	private void corner(int o, float cx, float cy, float x, float y, float cos, float sin, float distance, float color, float u,
			float v) {
		float z = distance + y * sin;
		quad[o] = cx + FOCAL * x / z;
		quad[o + 1] = cy + FOCAL * y * cos / z;
		quad[o + 2] = color;
		quad[o + 3] = u;
		quad[o + 4] = v;
	}

	void drawTrail(Campaign progress, float inked) {
		int shown = (int) (dots * inked);
		for (int pass = 0; pass < 2; pass++) {
			for (int i = 0; i + 1 < shown; i++) {
				if (hidden[i] || hidden[i + 1]) {
					continue;
				}
				int leg = dotLeg[i];
				boolean walked = leg < 0 || progress.cleared(Chapter.values()[leg]);
				if (pass == 0) {
					segment(i, 1.5f, -2, GROOVE, GROOVE_SHADE);
				} else {
					segment(i, 0, 0, ROAD, walked ? Palette.GOLD_LIGHT : BRASS_DULL);
				}
			}
		}
		batch.setColor(Color.WHITE);
	}

	private void segment(int i, float dx, float dy, float width, Color c) {
		float x0 = dotX[i] + dx, y0 = dotY[i] + dy, x1 = dotX[i + 1] + dx, y1 = dotY[i + 1] + dy;
		float length = (float) Math.hypot(x1 - x0, y1 - y0) + width * 0.6f;
		batch.setColor(c);
		batch.draw(assets.white, x0, y0 - width / 2, 0, width / 2, length, width, 1, 1, MathUtils.atan2(y1 - y0, x1 - x0) * MathUtils.radDeg,
				0, 0, 1, 1, false, false);
	}

	void drawLamp(float at, float alpha, float tilt, float distance, float drop) {
		int from = MathUtils.clamp((int) Math.floor(at), 0, markers.length - 1), to = Math.min(markers.length - 1, from + 1);
		float k = MathUtils.clamp(at - from, 0, 1);
		Rectangle a = markers[from], b = markers[to];
		float mx = MathUtils.lerp(a.x, b.x, k) + a.width / 2 - w / 2, my = MathUtils.lerp(a.y, b.y, k) + a.height / 2 - top / 2;
		float cos = MathUtils.cosDeg(tilt), z = distance + my * MathUtils.sinDeg(tilt), near = FOCAL / z;
		float x = w / 2 + mx * near, y = top / 2 + drop + my * cos * near, size = w * LAMP * near;
		batch.setColor(1, 1, 1, alpha);
		batch.draw(assets.lampShade, x - size / 2, y - size * cos / 2, size, size * cos);
		batch.setColor(Color.WHITE);
		float glow = SEAL * LAMP_GLOW * near;
		paint.glow(x - glow / 2, y - glow * cos / 2, glow, glow * cos, LAMPLIGHT, 0.3f * alpha);
	}

	void drawMarker(Chapter c, float alpha, float opened, float jiggle, boolean lit, float pulse) {
		Rectangle m = markers[c.ordinal()];
		float cx = m.x + m.width / 2, cy = m.y + m.height / 2, pop = 1 + 0.15f * MathUtils.sin(opened * MathUtils.PI);
		if (lit) {
			drawGlow(c, alpha * pulse);
		}
		float size = SEAL * pop;
		if (opened < 1) {
			batch.setColor(1, 1, 1, alpha * (1 - opened));
			batch.draw(assets.medallionLocked, cx - size / 2, cy - size / 2, size, size);
			Padlock.draw(batch, assets.padlock, cx, cy, PADLOCK, alpha * (1 - opened), jiggle);
		}
		if (opened > 0) {
			batch.setColor(1, 1, 1, alpha * opened);
			batch.draw(assets.medallion, cx - size / 2, cy - size / 2, size, size);
			batch.draw(assets.emblem(c.emblem), cx - EMBLEM / 2, cy - EMBLEM / 2, EMBLEM, EMBLEM);
		}
		batch.setColor(Color.WHITE);
	}

	void drawGlow(Chapter c, float alpha) {
		Rectangle m = markers[c.ordinal()];
		float cx = m.x + m.width / 2, cy = m.y + m.height / 2;
		paint.glow(cx - SEAL * 1.1f, cy - SEAL * 1.1f, SEAL * 2.2f, SEAL * 2.2f, Palette.EMBER, 0.35f * alpha);
	}

	void drawLabel(Campaign progress, Chapter c, float alpha, float opened) {
		Rectangle m = markers[c.ordinal()];
		float cx = m.x + m.width / 2, cy = m.y + m.height / 2;
		Color numeral = opened > 0 ? Palette.GOLD_LIGHT : Palette.MUTED;
		paint.centred(paint.serif(1.5f, numeral, alpha), ROMAN[c.ordinal()], cx, cy + SEAL / 2 + 34);
		if (opened < 1) {
			paint.centred(paint.ui(0.95f, Palette.MUTED, alpha * (1 - opened)), "Locked", cx, cy - SEAL / 2 - 12);
		}
		if (opened > 0) {
			paint.centred(paint.serif(1.2f, Palette.GOLD_LIGHT, alpha * opened), c.mode.label, cx, cy - SEAL / 2 - 10);
			batch.setColor(1, 1, 1, alpha * opened);
			for (int i = 0; i < PIPS; i++) {
				float px = cx + (i - (PIPS - 1) / 2f) * PIP_GAP - PIP / 2;
				batch.draw(done(progress, c, i) ? assets.pipOn : assets.pipOff, px, cy - SEAL / 2 - 48, PIP, PIP);
			}
			batch.setColor(Color.WHITE);
		}
	}
}
