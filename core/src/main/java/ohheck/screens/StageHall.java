package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.Stage;
import ohheck.campaign.TrickShots;
import ohheck.fx.FallingCards;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A chapter's hall: an arched door for each stage (table, trick shots, final table, duel) against the tavern's wall
 * (HallDressing), rising in one after another, the next one to play glowing, locked ones padlocked. The duel's door is
 * grander: studded and crowned (the crown standing above its arch), in an
 * aura of the champion's colour with sparks rising past it. Each door shows the seals it gives (three for the
 * trick shots), lit once won; a newly won seal is stamped down into its place. An opened door swings apart on a dark doorway of
 * mist and sparkles and the camera pans to it and dives through.
 */
final class StageHall {

	static final int STEPS = 4, TABLE = 0, SHOTS = 1, FINAL = 2, DUEL = 3;
	static final float DOOR_LENGTH = 1.0f;
	static final Tween DIVE = Tween.over(0.6f, Ease.IN).after(DOOR_LENGTH - 0.6f), DOOR_FLASH = Tween.over(0.2f, Ease.IN).after(DOOR_LENGTH - 0.2f);
	private static final float PLAQUE_W = 200, PLAQUE_H = 300, PLAQUE_GAP = 54, PADLOCK = 46, RISE_STAGGER = 0.08f, STAGE_ICON = 70;
	private static final float GLOW_W = 1.9f, GLOW_H = 1.6f, DIVE_SCALE = 9f, DOOR_SWING = 80f, SEAL_ICON = 22, SEAL_GAP = 28,
			STAMP_FROM = 2.8f;
	private static final float CROWN_W = 64, CROWN_H = 44, CROWN_SINK = 12;
	private static final Tween STAMP = Tween.over(0.35f, Ease.IN).after(0.7f);
	private static final Color GLOW = new Color(1f, 0.78f, 0.4f, 0.3f);
	private static final int DUEL_SPARKS = 14;
	private static final float AURA_W = 1.5f, AURA_H = 1.3f, SPARK_RISE = 0.22f, SPARK_SIZE = 16;
	private static final String[] NAMES = { "Table", "Trick shots", "Final table", "Duel" },
			LABELS = { "STAGE 1", "STAGE 2", "STAGE 3", "STAGE 4" };
	private static final Stage[] STAGE_AT = { Stage.TABLE, null, Stage.FINAL, Stage.DUEL };
	private static final Tween DOORS = Tween.over(0.5f, Ease.SMOOTH), PAN = Tween.over(0.7f, Ease.SMOOTH).after(0.2f),
			RISE_IN = Tween.over(0.45f, Ease.OUT);
	private static final float DOORWAY_DEPTH = 2000f, DOORWAY_FILL = 0.9f, DOORWAY_INSET = 12, DOORWAY_ARCH = 55, DOORWAY_SOFT = 46;
	private static final Color DOORWAY_DARK = new Color(0.05f, 0.04f, 0.04f, 1f);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final FallingCards doorway;
	private final HallDressing dressing;
	private final Rectangle[] arches = new Rectangle[STEPS];
	private final Rectangle opening = new Rectangle();
	private final Matrix4 zoom = new Matrix4(), still = new Matrix4(), doorwayFit = new Matrix4();
	private final Vector2 zoomSpot = new Vector2(), screenCentre = new Vector2();
	private String shotsNote = "";
	private int door = -1, jiggling = -1, stamping = -1;
	private float riseFor, doorFor, jiggleFor = Padlock.JIGGLE.end(), stampFor, stampX, stampY;
	private boolean stampLanded;
	private final Color champion = new Color(Color.WHITE);
	private Campaign progress;
	private Chapter chapter;

	StageHall(Painter paint, FallingCards doorway) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.doorway = doorway;
		this.dressing = new HallDressing(paint);
		for (int i = 0; i < arches.length; i++) {
			arches[i] = new Rectangle();
		}
	}

	static Stage stageAt(int step) {
		return STAGE_AT[step];
	}

	static boolean open(Campaign progress, Chapter c, int step) {
		return STAGE_AT[step] == null ? progress.shotsOpen(c) : progress.open(c, STAGE_AT[step]);
	}

	private static boolean done(Campaign progress, Chapter c, int step) {
		return STAGE_AT[step] == null ? progress.allMade(c) : progress.won(c, STAGE_AT[step]);
	}

	void show(Chapter c, Campaign progress) {
		chapter = c;
		shotsNote = c == null ? "" : progress.madeIn(c) + " of " + TrickShots.of(c).size() + " made";
		riseFor = 0;
		door = -1;
	}

	void openDoor(int step) {
		door = step;
		doorFor = 0;
		doorway.fly(0, 0);
	}

	void jiggle(int step) {
		jiggling = step;
		jiggleFor = 0;
	}

	int door() {
		return door;
	}

	float doorFor() {
		return doorFor;
	}

	Rectangle arch(int step) {
		return arches[step];
	}

	int archAt(float x, float y) {
		for (int i = 0; i < STEPS; i++) {
			if (arches[i].contains(x, y)) {
				return i;
			}
		}
		return -1;
	}

	void stamp(int seal) {
		stamping = seal;
		stampFor = 0;
		stampLanded = false;
	}

	boolean stampLands(Vector2 at) {
		if (stamping < 0 || stampLanded || !STAMP.done(stampFor)) {
			return false;
		}
		stampLanded = true;
		at.set(stampX, stampY);
		return true;
	}

	int update(float dt, float w) {
		riseFor += dt;
		jiggleFor += dt;
		stampFor += dt;
		if (door < 0) {
			return -1;
		}
		doorFor += dt;
		float depth = DIVE.progress(doorFor) * DOORWAY_DEPTH;
		doorway.fly(depth, depth - DIVE.progress(doorFor - FallingCards.STREAK_STEP) * DOORWAY_DEPTH);
		doorway.update(dt, w, w * PLAQUE_H / PLAQUE_W);
		if (doorFor < DOOR_LENGTH) {
			return -1;
		}
		int through = door;
		door = -1;
		return through;
	}

	void draw(Campaign progress, float top, float w, float h, float time) {
		this.progress = progress;
		Chapter c = chapter;
		if (door >= 0) {
			Rectangle a = arches[door];
			float pan = PAN.progress(doorFor), scale = 1 + (DIVE_SCALE - 1) * DIVE.progress(doorFor);
			zoomSpot.set(a.x + a.width / 2, a.y + a.height * 0.45f);
			screenCentre.set(w / 2, h / 2);
			batch.setTransformMatrix(Painter.lookInto(zoom, zoomSpot, screenCentre, pan, scale));
		}
		dressing.drawWall(c, w, top);
		float span = STEPS * PLAQUE_W + (STEPS - 1) * PLAQUE_GAP, x0 = (w - span) / 2, base = (top - PLAQUE_H) / 2 - 14;
		int lit = nextStep(progress, c);
		Color.rgb888ToColor(champion, Cosmetic.of(c).sparkle);
		for (int i = 0; i < STEPS; i++) {
			float rise = RISE_IN.progress(riseFor - i * RISE_STAGGER), x = x0 + i * (PLAQUE_W + PLAQUE_GAP), y = base - (1 - rise) * 30;
			boolean open = open(progress, c, i);
			arches[i].set(x, y, PLAQUE_W, PLAQUE_H);
			paint.pressable(arches[i]);
			if (i == lit) {
				glow(x, y, time);
			}
			if (i == DUEL) {
				aura(x, y, time, open ? rise : rise * 0.45f);
			}
			if (i == door) {
				drawOpeningDoors(x, y, rise, w);
				face(i, true, rise * Math.max(0, 1 - 3 * DOORS.progress(doorFor)));
				continue;
			}
			batch.setColor(1, 1, 1, rise);
			batch.draw(plaque(i, open), x, y, PLAQUE_W, PLAQUE_H);
			batch.setColor(Color.WHITE);
			face(i, open, rise);
		}
		dressing.drawHangings(c, w, top, arches, time);
		batch.setTransformMatrix(still);
	}

	private static int nextStep(Campaign progress, Chapter c) {
		for (int i = 0; i < STEPS; i++) {
			if (open(progress, c, i) && !done(progress, c, i)) {
				return i;
			}
		}
		return -1;
	}

	private void glow(float x, float y, float time) {
		float gw = PLAQUE_W * GLOW_W, gh = PLAQUE_H * GLOW_H, pulse = 0.8f + 0.2f * MathUtils.sin(time * 2f);
		paint.glow(x + PLAQUE_W / 2 - gw / 2, y + PLAQUE_H / 2 - gh / 2, gw, gh, paint.faded(GLOW, pulse));
	}

	private Texture plaque(int step, boolean open) {
		if (step == DUEL) {
			return open ? assets.plaqueDuel : assets.plaqueDuelLocked;
		}
		return open ? assets.plaque : assets.plaqueLocked;
	}

	private void aura(float x, float y, float time, float alpha) {
		float aw = PLAQUE_W * AURA_W, ah = PLAQUE_H * AURA_H, pulse = 0.75f + 0.25f * MathUtils.sin(time * 1.6f);
		paint.glow(x + PLAQUE_W / 2 - aw / 2, y + PLAQUE_H / 2 - ah / 2, aw, ah, paint.faded(champion, 0.55f * pulse * alpha));
		for (int k = 0; k < DUEL_SPARKS; k++) {
			float phase = (time * SPARK_RISE + k * 0.618f) % 1f, side = (k * 0.37f) % 1f;
			float sx = x - 14 + side * (PLAQUE_W + 28), sy = y + phase * PLAQUE_H * 1.1f + MathUtils.sin(time * 2 + k) * 4;
			float size = SPARK_SIZE * (0.6f + 0.4f * ((k * 0.53f) % 1f));
			paint.glow(sx - size / 2, sy - size / 2, size, size, paint.faded(champion, alpha * MathUtils.sin(phase * MathUtils.PI)));
		}
	}

	private void face(int step, boolean open, float alpha) {
		Chapter c = chapter;
		float x = arches[step].x, y = arches[step].y, cx = x + PLAQUE_W / 2, iy = y + PLAQUE_H * 0.46f;
		paint.centred(paint.ui(0.8f, Palette.GOLD, alpha), LABELS[step], cx, y + PLAQUE_H - 40);
		paint.centred(paint.serif(1.4f, open ? Palette.GOLD_LIGHT : Palette.MUTED, alpha), NAMES[step], cx, y + PLAQUE_H - 66);
		drawSeals(step, cx, y + 26, alpha);
		if (step == DUEL) {
			batch.setColor(1, 1, 1, alpha);
			batch.draw(open ? assets.duelCrown : assets.duelCrownLocked, cx - CROWN_W / 2, y + PLAQUE_H - CROWN_SINK, CROWN_W, CROWN_H);
			batch.setColor(Color.WHITE);
		}
		if (open) {
			batch.setColor(1, 1, 1, alpha);
			batch.draw(icon(step), cx - STAGE_ICON / 2, iy - STAGE_ICON / 2, STAGE_ICON, STAGE_ICON);
			batch.setColor(Color.WHITE);
			boolean done = done(progress, c, step);
			paint.centred(paint.ui(0.95f, done ? Palette.GOLD : Palette.CREAM, alpha), note(progress, c, step), cx, y + 62);
			return;
		}
		Padlock.draw(paint, paint.box(cx - PADLOCK / 2, iy - PADLOCK / 2, PADLOCK, PADLOCK), alpha, step == jiggling ? Padlock.JIGGLE.progress(jiggleFor) : 1);
		paint.textIn(paint.ui(0.85f, Palette.MUTED, alpha), step == DUEL ? "Win the final table" : "Win the table first", paint.box(x + 16, y + 52, PLAQUE_W - 32, 20));
	}

	private void drawSeals(int step, float cx, float cy, float alpha) {
		Chapter c = chapter;
		int first = firstSeal(c, step);
		int count = step == SHOTS ? TrickShots.of(c).size() : 1;
		for (int k = 0; k < count; k++) {
			int seal = first + k;
			float sx = cx + (k - (count - 1) / 2f) * SEAL_GAP, size = SEAL_ICON, shade = 0.42f, a = alpha * 0.85f;
			if (progress.sealWon(c, seal)) {
				float in = seal == stamping ? STAMP.progress(stampFor) : 1;
				if (in > 0) {
					size = SEAL_ICON * (1 + (STAMP_FROM - 1) * (1 - in));
					shade = 1;
					a = alpha * in;
				}
			}
			if (seal == stamping) {
				stampX = sx;
				stampY = cy;
			}
			batch.setColor(shade, shade, shade, a);
			batch.draw(assets.emblem(c.emblem), sx - size / 2, cy - size / 2, size, size);
		}
		batch.setColor(Color.WHITE);
	}

	private String note(Campaign progress, Chapter c, int step) {
		if (step == SHOTS) {
			return shotsNote;
		}
		return done(progress, c, step) ? "Won" : "Play";
	}

	private Texture icon(int step) {
		if (step == SHOTS) {
			return assets.stepShots;
		}
		return STAGE_AT[step] == Stage.DUEL ? assets.stepDuel : assets.stepTable;
	}

	private void drawOpeningDoors(float x, float y, float alpha, float w) {
		float open = DOORS.progress(doorFor), leaf = PLAQUE_W / 2 * MathUtils.cosDeg(open * DOOR_SWING);
		Texture leaves = plaque(door, true);
		int tw = leaves.getWidth(), th = leaves.getHeight();
		batch.setColor(DOORWAY_DARK.r, DOORWAY_DARK.g, DOORWAY_DARK.b, alpha);
		batch.draw(leaves, x, y, PLAQUE_W, PLAQUE_H);
		float fit = PLAQUE_W * DOORWAY_FILL / w;
		boolean clipped = paint.clipTo(opening.set(x + DOORWAY_INSET, y + DOORWAY_INSET, PLAQUE_W - 2 * DOORWAY_INSET,
				PLAQUE_H - DOORWAY_INSET - DOORWAY_ARCH));
		doorwayFit.set(batch.getTransformMatrix()).translate(x + PLAQUE_W / 2, y + PLAQUE_H / 2, 0).scale(fit, fit, 1);
		batch.setTransformMatrix(doorwayFit);
		doorway.drawMist(batch, 0, 0);
		doorway.draw(batch, 0, 0);
		batch.setTransformMatrix(zoom);
		softenEdges(opening, alpha);
		if (clipped) {
			paint.unclip();
		}
		float shade = 1 - 0.45f * open;
		batch.setColor(shade, shade, shade, alpha);
		batch.draw(leaves, x, y, leaf, PLAQUE_H, 0, 0, tw / 2, th, false, false);
		batch.draw(leaves, x + PLAQUE_W - leaf, y, leaf, PLAQUE_H, tw / 2, 0, tw / 2, th, false, false);
		batch.setColor(Color.WHITE);
	}

	private void softenEdges(Rectangle r, float alpha) {
		int tw = assets.fadeDown.getWidth(), th = assets.fadeDown.getHeight();
		batch.setColor(DOORWAY_DARK.r, DOORWAY_DARK.g, DOORWAY_DARK.b, alpha);
		batch.draw(assets.fadeDown, r.x, r.y + r.height - DOORWAY_SOFT, r.width, DOORWAY_SOFT);
		batch.draw(assets.fadeDown, r.x + DOORWAY_SOFT, r.y, 0, 0, r.height, DOORWAY_SOFT, 1, 1, 90, 0, 0, tw, th, false, false);
		batch.draw(assets.fadeDown, r.x + r.width - DOORWAY_SOFT, r.y + r.height, 0, 0, r.height, DOORWAY_SOFT, 1, 1, -90, 0, 0, tw, th,
				false, false);
		batch.setColor(Color.WHITE);
	}

	private static int firstSeal(Chapter c, int step) {
		if (step == 0) {
			return 0;
		}
		return step == SHOTS ? 1 : step + TrickShots.of(c).size() - 1;
	}
}
