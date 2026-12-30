package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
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
import ohheck.fx.FallingCards;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Pulse;
import ohheck.ui.Wording;

/*
 * A chapter's hall: an arched door for each of the chapter's doors (Table 1, Table 2, the final table and the duel)
 * against the tavern's wall (HallDressing), rising in one after another, the next one to play glowing, locked ones
 * padlocked; a padlock springs off and drops away (PadlockDrop) as its door lights up, once the game before it is
 * played. The duel's door is grander: studded and crowned (the crown standing above its arch), in an aura of the
 * champion's colour with sparks rising past it. Each door shows the seals it gives (DoorSeals), and under an open door
 * your best places. A tapped door swings open and the camera dives through it (OpenDoorway).
 */
final class StageHall implements Hall {

	static final int STEPS = 4;
	static final float PLAQUE_W = 200, PLAQUE_H = 300, PADLOCK = 46;
	static final Color GLOW = new Color(1f, 0.78f, 0.4f, 0.3f);
	private static final float PLAQUE_GAP = 44, RISE_STAGGER = 0.08f, STAGE_ICON = 70;
	private static final float GLOW_W = 1.9f, GLOW_H = 1.6f;
	private static final float ROW_DROP = 14, RISE = 30, LOCKED_AURA = 0.45f, ICON_AT = PLAQUE_H * 0.46f;
	private static final float CROWN_W = 64, CROWN_H = 44, CROWN_SINK = 12;
	private static final float NUMERAL_DROP = 40, TITLE_DROP = 66, NOTE_ALONE_Y = 74, SEALS_Y = 36, LOCK_ALONE_Y = 64, LOCK_LINE_H = 20;
	private static final String[] LABELS = { "I", "II", "III", "IV" };
	private static final float NOTE_TEXT = 0.95f, TEXT_INSET = 16;
	private static final String PLAY = "Play", WON = "Won", BEST_SEPARATOR = " · ";
	private static final Tween RISE_IN = Tween.over(0.45f, Ease.OUT);
	private static final Pulse NEXT_GLOWS = new Pulse(0.8f, 0.2f, 2f);

	private static final class Arch {
		final Rectangle at = new Rectangle();
		String note, lockLine;
	}

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final OpenDoorway doorway;
	private final HallDressing dressing;
	private final DoorSeals seals;
	private final PadlockDrop padlock;
	private final Arch[] arches = new Arch[STEPS];
	private final Rectangle[] frames = new Rectangle[STEPS];
	private final Matrix4 still = new Matrix4();
	private int jiggling = -1, lit;
	private float riseFor, jiggleFor = Padlock.JIGGLE.end();
	private float time;
	private final Color champion = new Color(Color.WHITE);
	private Campaign progress;
	private Chapter chapter;

	StageHall(Painter paint, FallingCards doorway) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.doorway = new OpenDoorway(paint, doorway);
		this.dressing = new HallDressing(paint);
		this.seals = new DoorSeals(paint);
		this.padlock = new PadlockDrop(paint);
		for (int i = 0; i < arches.length; i++) {
			arches[i] = new Arch();
			frames[i] = arches[i].at;
		}
	}

	private Door doorAt(int step) {
		return chapter.doors().get(step);
	}

	private int stepTo(Door d) {
		return chapter.doors().indexOf(d);
	}

	@Override
	public void show(Chapter c, Campaign progress) {
		chapter = c;
		riseFor = 0;
		doorway.close();
		seals.show(c);
		for (int i = 0; i < STEPS; i++) {
			Door d = c.doors().get(i);
			arches[i].lockLine = lockLine(progress, c, d);
			arches[i].note = note(progress, c, d);
		}
	}

	@Override
	public void unlock(Door d) {
		padlock.unlock(stepTo(d));
	}

	@Override
	public boolean unlockSprings(Vector2 at) {
		if (!padlock.springs()) {
			return false;
		}
		Rectangle a = arches[padlock.unlocking()].at;
		at.set(a.x + PLAQUE_W / 2, a.y + ICON_AT);
		return true;
	}

	@Override
	public void openDoor(Door d) {
		doorway.open(stepTo(d));
	}

	@Override
	public void jiggle(Door d) {
		jiggling = stepTo(d);
		jiggleFor = 0;
	}

	@Override
	public Door door() {
		return doorway.door() < 0 ? null : doorAt(doorway.door());
	}

	@Override
	public float doorFor() {
		return doorway.doorFor();
	}

	@Override
	public Rectangle arch(Door d) {
		return arches[stepTo(d)].at;
	}

	@Override
	public Door doorAt(float x, float y) {
		for (int i = 0; i < STEPS; i++) {
			if (arches[i].at.contains(x, y)) {
				return doorAt(i);
			}
		}
		return null;
	}

	@Override
	public Stamp stamp() {
		return seals.stamp();
	}

	@Override
	public Door update(float dt, float w) {
		riseFor += dt;
		jiggleFor += dt;
		seals.update(dt);
		padlock.update(dt);
		int through = doorway.update(dt, w);
		return through < 0 ? null : doorAt(through);
	}

	@Override
	public void draw(Campaign progress, float top, float w, float h, float time) {
		this.progress = progress;
		this.time = time;
		Chapter c = chapter;
		int door = doorway.door();
		if (door >= 0) {
			doorway.zoomTo(arches[door].at, w, h);
		}
		dressing.drawWall(c, w, top);
		float span = STEPS * PLAQUE_W + (STEPS - 1) * PLAQUE_GAP, x0 = (w - span) / 2, base = (top - PLAQUE_H) / 2 - ROW_DROP;
		lit = nextStep(progress, c);
		Color.rgb888ToColor(champion, Cosmetic.of(c).sparkle);
		for (int i = 0; i < STEPS; i++) {
			drawDoor(i, x0 + i * (PLAQUE_W + PLAQUE_GAP), base, w);
		}
		dressing.drawHangings(c, w, top, frames, time);
		batch.setTransformMatrix(still);
	}

	private void drawDoor(int i, float x, float base, float w) {
		float rise = RISE_IN.progress(riseFor - i * RISE_STAGGER), y = base - (1 - rise) * RISE;
		boolean open = progress.ready(chapter, doorAt(i));
		Rectangle at = arches[i].at;
		at.set(x, y, PLAQUE_W, PLAQUE_H);
		paint.pressable(at);
		if (i == lit) {
			glow(x, y);
		}
		if (doorAt(i) == Door.DUEL) {
			paint.aura(at, champion, time, open ? rise : rise * LOCKED_AURA);
		}
		if (i == doorway.door()) {
			doorway.drawOpeningDoors(plaque(i, true), x, y, rise, w);
			face(i, true, rise * doorway.faceShown());
			return;
		}
		batch.setColor(1, 1, 1, rise);
		batch.draw(plaque(i, open), x, y, PLAQUE_W, PLAQUE_H);
		batch.setColor(Color.WHITE);
		face(i, open, rise);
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

	private void glow(float x, float y) {
		float gw = PLAQUE_W * GLOW_W, gh = PLAQUE_H * GLOW_H, pulse = NEXT_GLOWS.at(time);
		paint.glowAt(x + PLAQUE_W / 2, y + PLAQUE_H / 2, gw, gh, paint.faded(GLOW, pulse));
	}

	private Texture plaque(int step, boolean open) {
		if (doorAt(step) == Door.DUEL) {
			return open ? assets.plaqueDuel : assets.plaqueDuelLocked;
		}
		return open ? assets.plaque : assets.plaqueLocked;
	}

	private void face(int step, boolean open, float alpha) {
		float x = arches[step].at.x, y = arches[step].at.y, cx = x + PLAQUE_W / 2, iy = y + ICON_AT;
		heading(step, open, cx, y + PLAQUE_H, alpha);
		seals.draw(progress, doorAt(step), cx, y + SEALS_Y, alpha);
		if (doorAt(step) == Door.DUEL) {
			batch.setColor(1, 1, 1, alpha);
			batch.draw(open ? assets.duelCrown : assets.duelCrownLocked, cx - CROWN_W / 2, y + PLAQUE_H - CROWN_SINK, CROWN_W, CROWN_H);
			batch.setColor(Color.WHITE);
		}
		if (open) {
			openFace(step, cx, iy, alpha);
		} else {
			lockedFace(step, cx, iy, alpha);
		}
	}

	private void openFace(int step, float cx, float iy, float alpha) {
		float shown = step == padlock.unlocking() ? alpha * padlock.sprung() : alpha;
		batch.setColor(1, 1, 1, shown);
		paint.centred(icon(step), cx, iy, STAGE_ICON);
		batch.setColor(Color.WHITE);
		boolean done = progress.done(chapter, doorAt(step));
		String note = arches[step].note;
		float size = paint.fitted(paint.ui(NOTE_TEXT), note, NOTE_TEXT, PLAQUE_W - 2 * TEXT_INSET);
		paint.centred(paint.ui(size, done ? Palette.GOLD : Palette.CREAM, shown), note, cx, arches[step].at.y + NOTE_ALONE_Y);
		if (step == padlock.unlocking()) {
			padlock.dropPadlock(cx, iy, alpha, time);
		}
	}

	private void lockedFace(int step, float cx, float iy, float alpha) {
		Padlock.draw(paint, paint.box(cx - PADLOCK / 2, iy - PADLOCK / 2, PADLOCK, PADLOCK), alpha,
				step == jiggling ? Padlock.JIGGLE.progress(jiggleFor) : 1);
		Rectangle at = arches[step].at;
		paint.textIn(paint.ui(0.85f, Palette.MUTED, alpha), arches[step].lockLine,
				paint.box(at.x + TEXT_INSET, at.y + LOCK_ALONE_Y, PLAQUE_W - 2 * TEXT_INSET, LOCK_LINE_H));
	}

	private void heading(int step, boolean open, float cx, float top, float alpha) {
		paint.centred(paint.ui(0.8f, open ? Palette.GOLD : Palette.MUTED, alpha), LABELS[step], cx, top - NUMERAL_DROP);
		paint.centred(paint.serif(1.4f, open ? Palette.GOLD_LIGHT : Palette.MUTED, alpha), doorAt(step).title, cx, top - TITLE_DROP);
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
		case FIRST, PARLEY -> "";
		};
	}

	private static String duelLockLine(Campaign progress, Chapter c) {
		if (!progress.finalTableDone(c)) {
			return "Finish the final table";
		}
		int missing = c.showdownSeals - progress.seals(c);
		return missing == 1 ? "1 more seal" : missing + " more seals";
	}

	private Texture icon(int step) {
		return switch (doorAt(step)) {
		case DUEL -> assets.stepDuel;
		default -> assets.stepTable;
		};
	}
}
