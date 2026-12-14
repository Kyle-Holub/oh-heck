package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The campaign's map, inlaid in a walnut tavern table: a tavern for each chapter, marked by a brass medallion, and the
 * brass road between them (polished gold past a cleared chapter, dull ahead), under the light of a lamp held over the
 * current chapter; past the lamp's shade the table is dark. Beyond the fourth tavern, a screen to the right, a second
 * map holds the Gauntlet, where the road ends; that last stretch of road shows only once every chapter is cleared, and
 * can be part laid as the Gauntlet is unveiled, its medallion dropping in and the chapters' emblems flying to it from
 * their taverns. The first map can lie tilted away and below the view, as if seen lying
 * on the table before the eye drops to it, and its road can be part laid. Marker positions are fractions of the
 * screen, the Gauntlet's past 1. The labels are drawn apart from the medallions, after the lamplight, so the far
 * chapters stay readable in the shade.
 */
final class ChapterMap {

	private static final float[][] AT = { { 0.15f, 0.36f }, { 0.38f, 0.66f }, { 0.62f, 0.34f }, { 0.85f, 0.64f }, { 1.5f, 0.5f } };
	private static final float[] TRAIL_FROM = { 0.02f, 0.12f };
	private static final int GAUNTLET = 4;
	private static final String[] ROMAN = { "I", "II", "III", "IV" };
	private static final float SEAL = 104, EMBLEM = 46, PADLOCK = 40, FOCAL = 700f, ROAD = 4.5f, GROOVE = 7, STEP = 5, PIP = 16,
			PIP_GAP = 19, COUNT_GAP = 6, COUNT_PAD_X = 14, COUNT_PAD_Y = 10, COUNT_DROP = 58, LAMP = 2.6f, LAMP_GLOW = 4.6f, GAUNTLET_EMBLEM = 26, ARENA_RING = 84, SLAM = 2.6f, FLIGHT_ARC = 90;
	private static final String GAUNTLET_NAME = "The Gauntlet", COMING_SOON = "Coming soon", LOCKED = "Locked";
	private static final int STRIPS = 16, MAX_DOTS = 1600, PER_SEGMENT = 120;
	private static final Color GROOVE_SHADE = new Color(0.06f, 0.035f, 0.02f, 0.8f), BRASS_DULL = new Color(0.54f, 0.41f, 0.19f, 1f),
			LAMPLIGHT = new Color(1f, 0.74f, 0.4f, 1f);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Rectangle[] markers = new Rectangle[AT.length];
	private final String[] counts = new String[Chapter.values().length];
	private final int[] counted = new int[Chapter.values().length];
	private final float[] dotX = new float[MAX_DOTS], dotY = new float[MAX_DOTS];
	private final int[] dotLeg = new int[MAX_DOTS];
	private final boolean[] hidden = new boolean[MAX_DOTS];
	private final float[] quad = new float[20];
	private final Color tint = new Color();
	private int dots, aheadFrom;
	private float w, top;
	private float mapX, mapY, tiltCos, tiltSin, mapDistance, mapColour;

	ChapterMap(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		for (int i = 0; i < markers.length; i++) {
			markers[i] = new Rectangle();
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
		for (int leg = -1; leg < GAUNTLET; leg++) {
			for (int k = 0; k < PER_SEGMENT; k++) {
				float t = (float) k / PER_SEGMENT;
				float x = spline(leg, t, 0) * w, y = spline(leg, t, 1) * top;
				if (Float.isNaN(lastX) || Math.hypot(x - lastX, y - lastY) >= STEP) {
					addDot(x, y, leg);
					lastX = x;
					lastY = y;
				}
			}
		}
	}

	private void addDot(float x, float y, int leg) {
		if (dots >= MAX_DOTS) {
			return;
		}
		dotX[dots] = x;
		dotY[dots] = y;
		hidden[dots] = nearMarker(x, y);
		if (leg < GAUNTLET - 1) {
			aheadFrom = dots + 1;
		}
		dotLeg[dots++] = leg;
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
		if (i < 0) {
			return TRAIL_FROM[axis];
		}
		return AT[Math.min(i, GAUNTLET)][axis];
	}

	Rectangle marker(Chapter c) {
		return markers[c.ordinal()];
	}

	Rectangle gauntlet() {
		return markers[GAUNTLET];
	}

	float gauntletLamp() {
		return GAUNTLET;
	}

	void drawMap(float tilt, float distance, float light, float drop) {
		mapX = w / 2;
		mapY = top / 2 + drop;
		tiltCos = MathUtils.cosDeg(tilt);
		tiltSin = MathUtils.sinDeg(tilt);
		mapDistance = distance;
		mapColour = tint.set(light, light, light, 1).toFloatBits();
		strips(assets.campaignMap);
	}

	void drawGauntletMap() {
		mapX = w * 1.5f;
		mapY = top / 2;
		tiltCos = 1;
		tiltSin = 0;
		mapDistance = FOCAL;
		mapColour = Color.WHITE_FLOAT_BITS;
		strips(assets.gauntletMap);
	}

	private void strips(Texture map) {
		for (int k = 0; k < STRIPS; k++) {
			float y0 = -top / 2 + top * k / STRIPS, y1 = -top / 2 + top * (k + 1) / STRIPS;
			corner(0, -w / 2, y0, 0, 1 - (float) k / STRIPS);
			corner(5, w / 2, y0, 1, 1 - (float) k / STRIPS);
			corner(10, w / 2, y1, 1, 1 - (float) (k + 1) / STRIPS);
			corner(15, -w / 2, y1, 0, 1 - (float) (k + 1) / STRIPS);
			batch.draw(map, quad, 0, 20);
		}
	}

	private void corner(int o, float x, float y, float u, float v) {
		float z = mapDistance + y * tiltSin;
		quad[o] = mapX + FOCAL * x / z;
		quad[o + 1] = mapY + FOCAL * y * tiltCos / z;
		quad[o + 2] = mapColour;
		quad[o + 3] = u;
		quad[o + 4] = v;
	}

	void drawTrail(Campaign progress, float inked, float ahead) {
		int shown = Math.min((int) (dots * inked), aheadEnd(ahead));
		for (int i = 0; i + 1 < shown; i++) {
			if (visible(progress, i)) {
				segment(i, 1.5f, -2, GROOVE, GROOVE_SHADE);
			}
		}
		for (int i = 0; i + 1 < shown; i++) {
			if (visible(progress, i)) {
				segment(i, 0, 0, ROAD, walked(progress, i) ? Palette.GOLD_LIGHT : BRASS_DULL);
			}
		}
		batch.setColor(Color.WHITE);
	}

	private int aheadEnd(float ahead) {
		return aheadFrom + Math.round(ahead * (dots - aheadFrom));
	}

	Vector2 roadTip(float ahead, Vector2 tip) {
		int i = MathUtils.clamp(aheadEnd(ahead) - 1, 0, dots - 1);
		return tip.set(dotX[i], dotY[i]);
	}

	private boolean visible(Campaign progress, int segment) {
		int leg = dotLeg[segment];
		boolean leadsOnMap = leg < 0 || leg >= GAUNTLET - 1 || progress.onMap(Chapter.values()[leg + 1]);
		return leadsOnMap && !hidden[segment] && !hidden[segment + 1];
	}

	private boolean walked(Campaign progress, int segment) {
		int leg = dotLeg[segment];
		return leg < 0 || progress.cleared(Chapter.values()[leg]);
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
		paint.glow(x - glow / 2, y - glow * cos / 2, glow, glow * cos, paint.faded(LAMPLIGHT, 0.3f * alpha));
	}

	void drawMarker(Chapter c, float alpha, float opened, float jiggle, float glow) {
		Rectangle m = markers[c.ordinal()];
		float cx = m.x + m.width / 2, cy = m.y + m.height / 2, pop = 1 + 0.15f * MathUtils.sin(opened * MathUtils.PI);
		if (glow > 0) {
			drawGlow(c, alpha * glow);
		}
		float size = SEAL * pop;
		if (opened < 1) {
			batch.setColor(1, 1, 1, alpha * (1 - opened));
			batch.draw(assets.medallionLocked, cx - size / 2, cy - size / 2, size, size);
			Padlock.draw(paint, paint.box(cx - PADLOCK / 2, cy - PADLOCK / 2, PADLOCK, PADLOCK), alpha * (1 - opened), jiggle);
		}
		if (opened > 0) {
			batch.setColor(1, 1, 1, alpha * opened);
			batch.draw(assets.medallion, cx - size / 2, cy - size / 2, size, size);
			batch.draw(assets.emblem(c.emblem), cx - EMBLEM / 2, cy - EMBLEM / 2, EMBLEM, EMBLEM);
		}
		batch.setColor(Color.WHITE);
	}

	void drawGauntlet(float alpha, float glow, float landed, float[] gathered) {
		Rectangle m = markers[GAUNTLET];
		float cx = m.x + m.width / 2, cy = m.y + m.height / 2;
		if (glow > 0) {
			paint.glow(cx - SEAL * 1.1f, cy - SEAL * 1.1f, SEAL * 2.2f, SEAL * 2.2f, paint.faded(Palette.EMBER, 0.35f * alpha * glow));
		}
		float size = SEAL * MathUtils.lerp(SLAM, 1, landed);
		batch.setColor(1, 1, 1, alpha * landed);
		batch.draw(assets.medallion, cx - size / 2, cy - size / 2, size, size);
		for (Chapter c : Chapter.values()) {
			if (gathered[c.ordinal()] > 0) {
				drawGatheredEmblem(c, cx, cy, gathered[c.ordinal()], alpha);
			}
		}
		batch.setColor(Color.WHITE);
	}

	private void drawGatheredEmblem(Chapter c, float cx, float cy, float k, float alpha) {
		Rectangle from = markers[c.ordinal()];
		float ex = cx + (c.ordinal() % 2 - 0.5f) * GAUNTLET_EMBLEM, ey = cy - (c.ordinal() / 2 - 0.5f) * GAUNTLET_EMBLEM;
		float x = MathUtils.lerp(from.x + from.width / 2, ex, k), y = MathUtils.lerp(from.y + from.height / 2, ey, k);
		y += FLIGHT_ARC * MathUtils.sin(k * MathUtils.PI);
		float size = MathUtils.lerp(EMBLEM, GAUNTLET_EMBLEM, k);
		if (k < 1) {
			paint.glow(x - size, y - size, size * 2, size * 2, paint.faded(Palette.EMBER, 0.6f * alpha));
		}
		batch.setColor(1, 1, 1, alpha);
		batch.draw(assets.emblem(c.emblem), x - size / 2, y - size / 2, size, size);
	}

	void drawGauntletLabel(float alpha) {
		Rectangle m = markers[GAUNTLET];
		float cx = m.x + m.width / 2, cy = m.y + m.height / 2;
		paint.centred(paint.serif(1.5f, Palette.GOLD_LIGHT, alpha), GAUNTLET_NAME, cx, cy + ARENA_RING + 24);
		paint.centred(paint.ui(0.95f, Palette.MUTED, alpha), COMING_SOON, cx, cy - ARENA_RING - 4);
	}

	void drawGlow(Chapter c, float alpha) {
		Rectangle m = markers[c.ordinal()];
		float cx = m.x + m.width / 2, cy = m.y + m.height / 2;
		paint.glow(cx - SEAL * 1.1f, cy - SEAL * 1.1f, SEAL * 2.2f, SEAL * 2.2f, paint.faded(Palette.EMBER, 0.35f * alpha));
	}

	void drawLabel(Campaign progress, Chapter c, float alpha, float opened) {
		Rectangle m = markers[c.ordinal()];
		float cx = m.x + m.width / 2, cy = m.y + m.height / 2;
		Color numeral = opened > 0 ? Palette.GOLD_LIGHT : Palette.MUTED;
		paint.centred(paint.serif(1.5f, numeral, alpha), ROMAN[c.ordinal()], cx, cy + SEAL / 2 + 34);
		if (opened < 1) {
			paint.centred(paint.ui(0.95f, Palette.MUTED, alpha * (1 - opened)), LOCKED, cx, cy - SEAL / 2 - 12);
		}
		if (opened > 0) {
			paint.centred(paint.serif(1.2f, Palette.GOLD_LIGHT, alpha * opened), c.mode.label, cx, cy - SEAL / 2 - 10);
			if (c.openHands()) {
				drawCount(progress, c, alpha * opened, cx, cy - SEAL / 2 - COUNT_DROP);
			} else {
				drawPips(progress, c, alpha * opened, cx, cy - SEAL / 2 - 50);
			}
		}
	}

	private void drawPips(Campaign progress, Chapter c, float alpha, float cx, float y) {
		int earned = progress.seals(c), seals = progress.maxSeals(c);
		for (int i = 0; i < seals; i++) {
			float px = cx + (i - (seals - 1) / 2f) * PIP_GAP - PIP / 2, shade = i < earned ? 1 : 0.45f;
			batch.setColor(shade, shade, shade, alpha * (i < earned ? 1 : 0.85f));
			batch.draw(assets.emblem(c.emblem), px, y, PIP, PIP);
		}
		batch.setColor(Color.WHITE);
	}

	private void drawCount(Campaign progress, Chapter c, float alpha, float cx, float y) {
		String count = countLine(progress, c);
		BitmapFont f = paint.ui(1.0f, Palette.GOLD_LIGHT, alpha);
		paint.glyphs.setText(f, count);
		float width = PIP + COUNT_GAP + paint.glyphs.width, x = cx - width / 2;
		batch.setColor(1, 1, 1, alpha);
		assets.panel.draw(batch, x - COUNT_PAD_X, y - COUNT_PAD_Y, width + 2 * COUNT_PAD_X, PIP + 2 * COUNT_PAD_Y);
		batch.draw(assets.emblem(c.emblem), x, y, PIP, PIP);
		batch.setColor(Color.WHITE);
		f.draw(batch, count, x + PIP + COUNT_GAP, y + PIP / 2 + paint.glyphs.height / 2);
	}

	private String countLine(Campaign progress, Chapter c) {
		int earned = progress.seals(c);
		if (counted[c.ordinal()] != earned || counts[c.ordinal()] == null) {
			counted[c.ordinal()] = earned;
			counts[c.ordinal()] = earned + " / " + progress.maxSeals(c);
		}
		return counts[c.ordinal()];
	}
}
