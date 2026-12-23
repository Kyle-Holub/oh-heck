package ohheck.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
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
 * The road across the campaign's map from tavern to tavern: polished gold past a cleared chapter, dull ahead. Its last
 * stretch, to the Gauntlet, shows only once every chapter is cleared, and can be part laid; so can the whole road.
 */
final class BrassRoad {

	private static final ChapterMap.Spot COMES_FROM = new ChapterMap.Spot(0.02f, 0.12f);
	private static final float ROAD = 4.5f, GROOVE = 7, GROOVE_X = 1.5f, GROOVE_Y = -2, JOIN_OVERLAP = 0.6f;
	private static final float STEP = 5;
	private static final int PER_SEGMENT = 120;
	private static final float MARKER_REACH_SQUARED = ChapterMap.SEAL * ChapterMap.SEAL * 0.25f;
	private static final Color GROOVE_SHADE = new Color(0.06f, 0.035f, 0.02f, 0.8f), BRASS_DULL = new Color(0.54f, 0.41f, 0.19f, 1f);

	private record Dot(float x, float y, int leg, boolean hidden) {
	}

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final List<Dot> dots = new ArrayList<Dot>();
	private int aheadFrom;

	BrassRoad(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
	}

	void lay(Rectangle[] markers, float w, float top) {
		dots.clear();
		float lastX = Float.NaN, lastY = 0;
		for (int leg = -1; leg < ChapterMap.GAUNTLET; leg++) {
			ChapterMap.Spot p0 = point(leg - 1), p1 = point(leg), p2 = point(leg + 1), p3 = point(leg + 2);
			for (int k = 0; k < PER_SEGMENT; k++) {
				float t = (float) k / PER_SEGMENT;
				float x = curve(p0.across(), p1.across(), p2.across(), p3.across(), t) * w;
				float y = curve(p0.up(), p1.up(), p2.up(), p3.up(), t) * top;
				if (Float.isNaN(lastX) || Math.hypot(x - lastX, y - lastY) >= STEP) {
					addDot(x, y, leg, nearMarker(markers, x, y));
					lastX = x;
					lastY = y;
				}
			}
		}
	}

	private void addDot(float x, float y, int leg, boolean hidden) {
		if (leg < ChapterMap.GAUNTLET - 1) {
			aheadFrom = dots.size() + 1;
		}
		dots.add(new Dot(x, y, leg, hidden));
	}

	private static boolean nearMarker(Rectangle[] markers, float x, float y) {
		for (Rectangle m : markers) {
			float dx = x - Painter.midX(m), dy = y - Painter.midY(m);
			if (dx * dx + dy * dy < MARKER_REACH_SQUARED) {
				return true;
			}
		}
		return false;
	}

	private static float curve(float p0, float p1, float p2, float p3, float t) {
		float t2 = t * t, t3 = t2 * t;
		return 0.5f * (2 * p1 + (p2 - p0) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (3 * p1 - p0 - 3 * p2 + p3) * t3);
	}

	private static ChapterMap.Spot point(int i) {
		if (i < 0) {
			return COMES_FROM;
		}
		return ChapterMap.SPOTS[Math.min(i, ChapterMap.GAUNTLET)];
	}

	void draw(Campaign progress, float inked, float ahead) {
		int shown = Math.min((int) (dots.size() * inked), aheadEnd(ahead));
		for (int i = 0; i + 1 < shown; i++) {
			if (visible(progress, i)) {
				segment(i, GROOVE_X, GROOVE_Y, GROOVE, GROOVE_SHADE);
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
		return aheadFrom + Math.round(ahead * (dots.size() - aheadFrom));
	}

	Vector2 tip(float ahead, Vector2 tip) {
		Dot end = dots.get(MathUtils.clamp(aheadEnd(ahead) - 1, 0, dots.size() - 1));
		return tip.set(end.x(), end.y());
	}

	private boolean visible(Campaign progress, int segment) {
		Dot from = dots.get(segment);
		int leg = from.leg();
		boolean leadsOnMap = leg < 0 || leg >= ChapterMap.GAUNTLET - 1 || progress.onMap(Chapter.values()[leg + 1]);
		return leadsOnMap && !from.hidden() && !dots.get(segment + 1).hidden();
	}

	private boolean walked(Campaign progress, int segment) {
		int leg = dots.get(segment).leg();
		return leg < 0 || progress.cleared(Chapter.values()[leg]);
	}

	private void segment(int i, float dx, float dy, float width, Color c) {
		Dot from = dots.get(i), to = dots.get(i + 1);
		float x0 = from.x() + dx, y0 = from.y() + dy, x1 = to.x() + dx, y1 = to.y() + dy;
		float length = (float) Math.hypot(x1 - x0, y1 - y0) + width * JOIN_OVERLAP;
		batch.setColor(c);
		float angle = MathUtils.atan2(y1 - y0, x1 - x0) * MathUtils.radDeg;
		paint.turnedAbout(assets.white, paint.box(x0, y0 - width / 2, length, width), 0, width / 2, angle);
	}
}
