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
import ohheck.campaign.Door;
import ohheck.campaign.Stage;
import ohheck.campaign.TableChallenge;
import ohheck.fx.FallingCards;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * A chapter's hall: an arched door for each of the chapter's doors (Table 1, Table 2, the final table and the duel)
 * against the tavern's wall (HallDressing), rising in one after another, the next one to play glowing, locked ones
 * padlocked; a padlock springs off and drops away as its door lights up, once the game before it is played. The duel's
 * door is grander: studded and crowned (the crown standing above its arch), in an aura of the champion's colour with
 * sparks rising past it. Each door shows the seals it gives, lit once won, and under an open door your best places; a
 * table's challenge seal sits in a gilt ring at the end of its row, its goal written above, once that table has been
 * played or opened after Table 1. New seals are stamped down into their places. An
 * opened door swings apart on a dark doorway of mist and sparkles and the camera pans to it and dives through.
 */
final class StageHall {

	static final int STEPS = 4, FIRST = 0, SECOND = 1, THIRD = 2, DUEL = 3;
	static final float DOOR_LENGTH = 1.0f;
	static final Tween DIVE = Tween.over(0.6f, Ease.IN).after(DOOR_LENGTH - 0.6f), DOOR_FLASH = Tween.over(0.2f, Ease.IN).after(DOOR_LENGTH - 0.2f);
	private static final float PLAQUE_W = 200, PLAQUE_H = 300, PLAQUE_GAP = 44, PADLOCK = 46, RISE_STAGGER = 0.08f, STAGE_ICON = 70;
	private static final float GLOW_W = 1.9f, GLOW_H = 1.6f, DIVE_SCALE = 9f, DOOR_SWING = 80f, SEAL_ICON = 22, SEAL_GAP = 28,
			STAMP_FROM = 2.8f;
	private static final float CROWN_W = 64, CROWN_H = 44, CROWN_SINK = 12;
	private static final Tween STAMP = Tween.over(0.35f, Ease.IN).after(0.7f), SPRING = Tween.over(0.25f, Ease.OUT).after(0.5f),
			DROP = Tween.over(0.55f, Ease.IN).after(0.75f);
	private static final float SPRING_RISE = 26, SPRING_TURN = 24, DROP_FALL = 160, READY_GLOW = 2.6f;
	private static final float RING = 32, RING_GAP = 44, RULE_W = 2, RULE_H = 18, NOTE_Y = 88, NOTE_ALONE_Y = 74, GOAL_Y = 62, SEALS_Y = 36, LOCK_Y = 74,
			LOCK_ALONE_Y = 64;
	private static final Color GLOW = new Color(1f, 0.78f, 0.4f, 0.3f);
	private static final int DUEL_SPARKS = 14;
	private static final float AURA_W = 1.5f, AURA_H = 1.3f, SPARK_RISE = 0.22f, SPARK_SIZE = 16;
	private static final String[] LABELS = { "I", "II", "III", "IV" };
	private static final float NOTE_TEXT = 0.95f, GOAL_TEXT = 0.75f, TEXT_INSET = 16;
	private static final String PLAY = "Play", WON = "Won", BEST_SEPARATOR = " · ";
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
	private final String[] notes = new String[STEPS], lockLines = new String[STEPS], goals = new String[STEPS];
	private int door = -1, jiggling = -1, stamping, unlocking = -1;
	private float riseFor, doorFor, jiggleFor = Padlock.JIGGLE.end(), stampFor, stampX, stampY, unlockFor;
	private boolean stampLanded, unlockSprung;
	private float time;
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

	private Door doorAt(int step) {
		return chapter.doors().get(step);
	}

	void show(Chapter c, Campaign progress) {
		chapter = c;
		riseFor = 0;
		door = -1;
		for (int i = 0; c != null && i < STEPS; i++) {
			Door d = c.doors().get(i);
			lockLines[i] = lockLine(progress, c, d);
			String note = note(progress, c, d), goal = goal(progress, c, d);
			boolean unplayed = PLAY.equals(note) && goal != null;
			notes[i] = unplayed ? goal : note;
			goals[i] = unplayed ? null : goal;
		}
	}

	void unlock(int step) {
		unlocking = step;
		unlockFor = 0;
		unlockSprung = false;
	}

	boolean unlockSprings(Vector2 at) {
		if (unlocking < 0 || unlockSprung || !SPRING.done(unlockFor)) {
			return false;
		}
		unlockSprung = true;
		Rectangle a = arches[unlocking];
		at.set(a.x + PLAQUE_W / 2, a.y + PLAQUE_H * 0.46f);
		return true;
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

	void stamp(int seals) {
		stamping = seals;
		stampFor = 0;
		stampLanded = false;
	}

	boolean stampLands(Vector2 at) {
		if (stamping == 0 || stampLanded || !STAMP.done(stampFor)) {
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
		unlockFor += dt;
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
		this.time = time;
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
			boolean open = progress.ready(c, doorAt(i));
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
			Door d = c.doors().get(i);
			if (progress.ready(c, d) && !progress.done(c, d)) {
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
		float x = arches[step].x, y = arches[step].y, cx = x + PLAQUE_W / 2, iy = y + PLAQUE_H * 0.46f;
		heading(step, open, cx, y + PLAQUE_H, alpha);
		drawSeals(step, cx, y + SEALS_Y, alpha);
		if (goals[step] != null) {
			paint.textIn(paint.ui(fitted(GOAL_TEXT, goals[step]), met(step) ? Palette.GOLD_LIGHT : Palette.MUTED, alpha), goals[step],
					paint.box(x + TEXT_INSET, y + GOAL_Y - 10, PLAQUE_W - 2 * TEXT_INSET, 20));
		}
		if (step == DUEL) {
			batch.setColor(1, 1, 1, alpha);
			batch.draw(open ? assets.duelCrown : assets.duelCrownLocked, cx - CROWN_W / 2, y + PLAQUE_H - CROWN_SINK, CROWN_W, CROWN_H);
			batch.setColor(Color.WHITE);
		}
		if (open) {
			float shown = step == unlocking ? alpha * SPRING.progress(unlockFor) : alpha;
			batch.setColor(1, 1, 1, shown);
			batch.draw(icon(step), cx - STAGE_ICON / 2, iy - STAGE_ICON / 2, STAGE_ICON, STAGE_ICON);
			batch.setColor(Color.WHITE);
			boolean done = progress.done(chapter, doorAt(step));
			paint.centred(paint.ui(fitted(NOTE_TEXT, notes[step]), done ? Palette.GOLD : Palette.CREAM, shown), notes[step], cx,
					y + lineY(step, NOTE_Y, NOTE_ALONE_Y));
			if (step == unlocking) {
				dropPadlock(cx, iy, alpha);
			}
			return;
		}
		Padlock.draw(paint, paint.box(cx - PADLOCK / 2, iy - PADLOCK / 2, PADLOCK, PADLOCK), alpha,
				step == jiggling ? Padlock.JIGGLE.progress(jiggleFor) : 1);
		paint.textIn(paint.ui(0.85f, Palette.MUTED, alpha), lockLines[step], paint.box(x + 16, y + lineY(step, LOCK_Y, LOCK_ALONE_Y), PLAQUE_W - 32, 20));
	}

	private void heading(int step, boolean open, float cx, float top, float alpha) {
		paint.centred(paint.ui(0.8f, open ? Palette.GOLD : Palette.MUTED, alpha), LABELS[step], cx, top - 40);
		paint.centred(paint.serif(1.4f, open ? Palette.GOLD_LIGHT : Palette.MUTED, alpha), doorAt(step).title, cx, top - 66);
	}

	private float fitted(float size, String line) {
		paint.glyphs.setText(paint.ui(size), line);
		float room = PLAQUE_W - 2 * TEXT_INSET;
		return paint.glyphs.width > room ? size * room / paint.glyphs.width : size;
	}

	private float lineY(int step, float overGoal, float alone) {
		return goals[step] == null ? alone : overGoal;
	}

	private boolean met(int step) {
		return progress.met(TableChallenge.on(chapter, doorAt(step)));
	}

	private void readyGlow(float cx, float cy, float alpha, float time) {
		float size = PADLOCK * READY_GLOW, pulse = 0.65f + 0.35f * MathUtils.sin(time * 3f);
		paint.glow(cx - size / 2, cy - size / 2, size, size, paint.faded(GLOW, 2.5f * alpha * pulse));
	}

	private void dropPadlock(float cx, float cy, float alpha) {
		float spring = SPRING.progress(unlockFor), drop = DROP.progress(unlockFor), gone = 1 - drop;
		if (gone <= 0) {
			return;
		}
		float lift = SPRING_RISE * spring - DROP_FALL * drop, size = PADLOCK;
		readyGlow(cx, cy, alpha * (1 - spring), time);
		batch.setColor(1, 1, 1, alpha * gone);
		batch.draw(assets.padlock, cx - size / 2, cy - size / 2 + lift, size / 2, size / 2, size, size, 1, 1, SPRING_TURN * spring + 90 * drop, 0,
				0, assets.padlock.getWidth(), assets.padlock.getHeight(), false, false);
		batch.setColor(Color.WHITE);
	}

	private void drawSeals(int step, float cx, float cy, float alpha) {
		Chapter c = chapter;
		int first = progress.firstSeal(c, doorAt(step)), count = progress.slots(c, doorAt(step)), places = count;
		boolean ringed = TableChallenge.on(c, doorAt(step)) != null;
		if (ringed) {
			places--;
		}
		if (ringed) {
			drawRing(sealX(cx, places, places, true), cy, alpha);
		}
		boolean stampHere = false;
		for (int k = 0; k < count; k++) {
			float sx = sealX(cx, k, places, ringed);
			if (drawSeal(first + k, sx, cy, alpha) && !stampHere) {
				stampHere = true;
				stampX = sx;
				stampY = cy;
			}
		}
		batch.setColor(Color.WHITE);
	}

	private boolean drawSeal(int seal, float sx, float cy, float alpha) {
		boolean stamped = (stamping & 1 << seal) != 0;
		float size = SEAL_ICON, shade = 0.42f, a = alpha * 0.85f;
		if (progress.sealWon(chapter, seal)) {
			float in = stamped ? STAMP.progress(stampFor) : 1;
			if (in > 0) {
				size = SEAL_ICON * (1 + (STAMP_FROM - 1) * (1 - in));
				shade = 1;
				a = alpha * in;
			}
		}
		batch.setColor(shade, shade, shade, a);
		batch.draw(assets.emblem(chapter.emblem), sx - size / 2, cy - size / 2, size, size);
		return stamped;
	}

	private static float sealX(float cx, int k, int places, boolean ringed) {
		float shift = ringed ? RING_GAP / 2 : 0;
		if (k < places) {
			return cx + (k - (places - 1) / 2f) * SEAL_GAP - shift;
		}
		return cx + ((places - 1) / 2f) * SEAL_GAP - shift + RING_GAP;
	}

	private void drawRing(float ringX, float cy, float alpha) {
		paint.rect(ringX - RING_GAP / 2 - RULE_W / 2, cy - RULE_H / 2, RULE_W, RULE_H, paint.faded(Palette.GOLD, 0.45f * alpha));
		batch.setColor(1, 1, 1, alpha);
		batch.draw(assets.giltRing, ringX - RING / 2, cy - RING / 2, RING, RING);
		batch.setColor(Color.WHITE);
	}

	private static String goal(Campaign progress, Chapter c, Door d) {
		TableChallenge t = TableChallenge.on(c, d);
		return t == null || !progress.ready(c, d) ? null : t.goal(c);
	}

	private static String note(Campaign progress, Chapter c, Door d) {
		if (d == Door.DUEL) {
			return progress.done(c, d) ? WON : PLAY;
		}
		return bestPlaces(progress, c, d);
	}

	private static String bestPlaces(Campaign progress, Chapter c, Door d) {
		StringBuilder sb = new StringBuilder();
		for (Stage s : d.stages) {
			if (progress.played(c, s)) {
				sb.append(sb.length() > 0 ? BEST_SEPARATOR : "").append(Wording.ordinal(progress.best(c, s)));
			}
		}
		return sb.length() > 0 ? sb.toString() : PLAY;
	}

	private static String lockLine(Campaign progress, Chapter c, Door d) {
		return switch (d) {
		case SECOND -> "Play Table 1 first";
		case SITTING -> "Play Table 2 first";
		case DUEL -> duelLockLine(progress, c);
		case FIRST -> "";
		};
	}

	private static String duelLockLine(Campaign progress, Chapter c) {
		if (!progress.finalTableDone(c)) {
			return "Finish the final table";
		}
		int missing = Campaign.SHOWDOWN_SEALS - progress.seals(c);
		return missing == 1 ? "1 more seal" : missing + " more seals";
	}

	private Texture icon(int step) {
		return switch (doorAt(step)) {
		case DUEL -> assets.stepDuel;
		default -> assets.stepTable;
		};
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
}
