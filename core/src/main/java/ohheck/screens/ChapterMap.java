package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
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
 * brass road between them (BrassRoad), under the light of a lamp held over the current chapter; past the lamp's shade
 * the table is dark. Beyond the fourth tavern, a screen to the right, a second map holds the Gauntlet, where the road
 * ends; as it is unveiled, its medallion drops in and the chapters' emblems fly to it from their taverns. The first map
 * can lie tilted away and below the view, as if seen lying on the table before the eye drops to it. Marker positions
 * are fractions of the screen, the Gauntlet's past 1. The labels are drawn apart from the medallions, after the
 * lamplight, so the far chapters stay readable in the shade, and so is the gold medallion of a complete chapter, which
 * has a glow of its own.
 */
final class ChapterMap {

	static final Spot[] SPOTS = { new Spot(0.15f, 0.36f), new Spot(0.38f, 0.66f), new Spot(0.62f, 0.34f), new Spot(0.85f, 0.64f),
			new Spot(1.5f, 0.5f) };
	static final int GAUNTLET = 4;
	static final float SEAL = 104;
	private static final float EMBLEM = 46, PADLOCK = 40, POP = 0.15f;
	private static final float MARKER_GLOW = 2.2f, EMBER_STRENGTH = 0.35f;
	private static final float COMPLETE_GLOW = 2, COMPLETE_STRENGTH = 0.3f;
	private static final float PIP = 16, COUNT_GAP = 6, COUNT_PAD_X = 14, COUNT_PAD_Y = 10, COUNT_DROP = 58;
	private static final float NUMERAL_RISE = 34, LOCKED_DROP = 12, STYLE_DROP = 10, NAME_RISE = 24, SOON_DROP = 4;
	private static final float TITLE_TEXT = 1.5f, NOTE_TEXT = 0.95f, STYLE_TEXT = 1.2f;
	private static final float LAMP = 2.6f, LAMP_GLOW = 4.6f, LAMP_STRENGTH = 0.3f;
	private static final float GAUNTLET_EMBLEM = 26, ARENA_RING = 84, SLAM = 2.6f, FLIGHT_ARC = 90, FLIGHT_GLOW = 0.6f;
	private static final String GAUNTLET_NAME = "The Gauntlet", COMING_SOON = "Coming soon", LOCKED = "Locked";
	static final Color PRESSED = new Color(0.45f, 0.11f, 0.17f, 1f);
	private static final Color LAMPLIGHT = new Color(1f, 0.74f, 0.4f, 1f);

	record Spot(float across, float up) {
	}

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Rectangle[] markers = new Rectangle[SPOTS.length];
	private final String[] counts = new String[Chapter.values().length];
	private final int[] counted = new int[Chapter.values().length];
	private final BrassRoad road;
	private final MapSheet sheet;
	private float w, top;

	ChapterMap(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.road = new BrassRoad(paint);
		this.sheet = new MapSheet(batch);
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
		for (int i = 0; i < SPOTS.length; i++) {
			markers[i].set(SPOTS[i].across() * w - SEAL / 2, SPOTS[i].up() * top - SEAL / 2, SEAL, SEAL);
		}
		road.lay(markers, w, top);
	}

	Rectangle marker(Chapter c) {
		return markers[c.ordinal()];
	}

	Rectangle gauntlet() {
		return markers[GAUNTLET];
	}

	void drawMap(float tilt, float distance, float light, float drop) {
		sheet.at(w / 2, top / 2 + drop).tilted(tilt, distance).lit(light).draw(assets.campaignMap.get(), w, top);
	}

	void drawGauntletMap() {
		sheet.at(w * 1.5f, top / 2).tilted(0, MapSheet.FOCAL).lit(1).draw(assets.gauntletMap.get(), w, top);
	}

	void drawTrail(Campaign progress, float inked, float ahead) {
		road.draw(progress, inked, ahead);
	}

	Vector2 roadTip(float ahead, Vector2 tip) {
		return road.tip(ahead, tip);
	}

	void drawLamp(float at, float alpha, float tilt, float distance, float drop) {
		int from = MathUtils.clamp((int) Math.floor(at), 0, markers.length - 1), to = Math.min(markers.length - 1, from + 1);
		float k = MathUtils.clamp(at - from, 0, 1);
		Rectangle a = markers[from], b = markers[to];
		float mx = MathUtils.lerp(a.x, b.x, k) + a.width / 2 - w / 2, my = MathUtils.lerp(a.y, b.y, k) + a.height / 2 - top / 2;
		float cos = MathUtils.cosDeg(tilt), z = distance + my * MathUtils.sinDeg(tilt), near = MapSheet.FOCAL / z;
		float x = w / 2 + mx * near, y = top / 2 + drop + my * cos * near, size = w * LAMP * near;
		batch.setColor(1, 1, 1, alpha);
		paint.centred(assets.lampShade, x, y, size, size * cos);
		batch.setColor(Color.WHITE);
		float glow = SEAL * LAMP_GLOW * near;
		paint.glowAt(x, y, glow, glow * cos, paint.faded(LAMPLIGHT, LAMP_STRENGTH * alpha));
	}

	void drawMarker(Chapter c, float alpha, float opened, float jiggle, float glow) {
		Rectangle m = markers[c.ordinal()];
		float cx = Painter.midX(m), cy = Painter.midY(m), pop = 1 + POP * MathUtils.sin(opened * MathUtils.PI);
		if (glow > 0) {
			drawGlow(c, alpha * glow);
		}
		float size = SEAL * pop;
		if (opened < 1) {
			batch.setColor(1, 1, 1, alpha * (1 - opened));
			paint.centred(assets.medallionLocked, cx, cy, size);
			Padlock.draw(paint, paint.box(cx - PADLOCK / 2, cy - PADLOCK / 2, PADLOCK, PADLOCK), alpha * (1 - opened), jiggle);
		}
		if (opened > 0) {
			batch.setColor(1, 1, 1, alpha * opened);
			paint.centred(assets.medallion, cx, cy, size);
			paint.centred(assets.emblem(c.emblem), cx, cy, EMBLEM);
		}
		batch.setColor(Color.WHITE);
	}

	void drawComplete(Chapter c, float alpha) {
		Rectangle m = markers[c.ordinal()];
		float cx = Painter.midX(m), cy = Painter.midY(m);
		paint.glowAt(cx, cy, SEAL * COMPLETE_GLOW, paint.faded(Palette.EMBER, COMPLETE_STRENGTH * alpha));
		batch.setColor(1, 1, 1, alpha);
		paint.centred(assets.medallionGold, cx, cy, SEAL);
		paint.tint(PRESSED, alpha);
		paint.centred(assets.emblem(c.emblem), cx, cy, EMBLEM);
		batch.setColor(Color.WHITE);
	}

	void drawGauntlet(float alpha, float glow, float landed, float[] gathered) {
		Rectangle m = markers[GAUNTLET];
		float cx = Painter.midX(m), cy = Painter.midY(m);
		if (glow > 0) {
			emberGlow(m, alpha * glow);
		}
		float size = SEAL * MathUtils.lerp(SLAM, 1, landed);
		batch.setColor(1, 1, 1, alpha * landed);
		paint.centred(assets.medallion, cx, cy, size);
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
		float x = MathUtils.lerp(Painter.midX(from), ex, k), y = MathUtils.lerp(Painter.midY(from), ey, k);
		y += FLIGHT_ARC * MathUtils.sin(k * MathUtils.PI);
		float size = MathUtils.lerp(EMBLEM, GAUNTLET_EMBLEM, k);
		if (k < 1) {
			paint.glowAt(x, y, size * 2, paint.faded(Palette.EMBER, FLIGHT_GLOW * alpha));
		}
		batch.setColor(1, 1, 1, alpha);
		paint.centred(assets.emblem(c.emblem), x, y, size);
	}

	void drawGauntletLabel(float alpha) {
		Rectangle m = markers[GAUNTLET];
		float cx = Painter.midX(m), cy = Painter.midY(m);
		paint.centred(paint.serif(TITLE_TEXT, Palette.GOLD_LIGHT, alpha), GAUNTLET_NAME, cx, cy + ARENA_RING + NAME_RISE);
		paint.centred(paint.ui(NOTE_TEXT, Palette.MUTED, alpha), COMING_SOON, cx, cy - ARENA_RING - SOON_DROP);
	}

	void drawGlow(Chapter c, float alpha) {
		emberGlow(markers[c.ordinal()], alpha);
	}

	private void emberGlow(Rectangle marker, float alpha) {
		paint.glowAt(Painter.midX(marker), Painter.midY(marker), SEAL * MARKER_GLOW, paint.faded(Palette.EMBER, EMBER_STRENGTH * alpha));
	}

	void drawLabel(Campaign progress, Chapter c, float alpha, float opened) {
		Rectangle m = markers[c.ordinal()];
		float cx = Painter.midX(m), cy = Painter.midY(m);
		Color numeral = opened > 0 ? Palette.GOLD_LIGHT : Palette.MUTED;
		paint.centred(paint.serif(TITLE_TEXT, numeral, alpha), c.numeral(), cx, cy + SEAL / 2 + NUMERAL_RISE);
		if (opened < 1) {
			paint.centred(paint.ui(NOTE_TEXT, Palette.MUTED, alpha * (1 - opened)), LOCKED, cx, cy - SEAL / 2 - LOCKED_DROP);
		}
		if (opened > 0) {
			paint.centred(paint.serif(STYLE_TEXT, Palette.GOLD_LIGHT, alpha * opened), c.mode.label, cx, cy - SEAL / 2 - STYLE_DROP);
			drawCount(progress, c, alpha * opened, cx, cy - SEAL / 2 - COUNT_DROP);
		}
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
