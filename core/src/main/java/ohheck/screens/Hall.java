package ohheck.screens;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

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
import ohheck.campaign.Door;
import ohheck.campaign.TableChallenge;
import ohheck.fx.Darkness;
import ohheck.ui.Assets;
import ohheck.ui.HallArt;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Quad;

/*
 * A chapter's doors, to be tapped and gone through: one for each table under its hanging sign, lit by lanterns, in the
 * chapter's own pictures (HallArt) from a rundown tavern to a castle. Its seals are pressed into sockets over it, the
 * dare's in a gilt ring. The next door to play
 * stands ajar with light spilling out; one still locked is barred, padlocked and in shadow, until its bar drops away.
 * The showdown's door is not here but round the corner (ShowdownDoor). A door being opened is door(); update() returns
 * it once you are through. Everything is placed from the middle of the floor line, and shrinks to fit a narrow screen.
 */
final class Hall {

	static final float WALL_W = 1300, WALL_H = 372, FLOOR_H = 52, DESIGN_W = 1040;
	private static final float LEAF_W = 136, LEAF_H = 232, FRAME_W = 204, FRAME_H = 272, SIGN_W = 180, SIGN_H = 54;
	private static final float WIDEST_STEP = 290, DOORS_FILL = 998, SIGN_AT = 280, SIGN_SWAY = 1.3f, SIGN_SWAY_RATE = 1.1f, CHAIN_AT = 62,
			CHAIN = 2, TITLE_SIZE = 1.35f, TITLE_RISE = 34;
	private static final float SEALS_AT = 251, SEAL_STEP = 30, SOCKET = 32, SEAL = 26, EMBLEM = 10, DARE_RING = 34;
	private static final float BAR_AT = 138, BAR_W = 176, BAR_H = 28, BAR_TURN = 2.4f, PADLOCK = 38, BAR_FALL = 170, RATTLE = 3, RATTLES = 4;
	private static final float AJAR = 0.09f, AJAR_SWAY = 0.02f, SWING = 0.84f, LEAF_SHADE = 0.5f, DIVE_SCALE = 6, DIVE_AT = 110, THROUGH = 1.0f;
	private static final float LANTERN_AT = 218, LANTERN_REACH = 520, LOCKED_SHADE = 0.34f, HANDLE_SPILL = 8;
	private static final int MOTES = 30;
	private static final Tween OPENS = Tween.over(0.7f, Ease.SMOOTH), PAN = Tween.over(0.7f, Ease.SMOOTH).after(0.2f),
			DIVE = Tween.over(0.6f, Ease.IN).after(THROUGH - 0.6f), FLASH = Tween.over(0.2f, Ease.IN).after(THROUGH - 0.2f);
	private static final Color LIT_TOP = new Color(0.79f, 0.54f, 0.24f, 1f), LIT_FOOT = new Color(1f, 0.87f, 0.61f, 1f),
			DARK = new Color(0.04f, 0.02f, 0.012f, 1f);

	private enum Standing {
		LOCKED, NEXT, PLAYED
	}

	private static final class Doorway {
		final Rectangle at = new Rectangle();
		final Door door;
		final int picture;
		Standing standing = Standing.LOCKED;
		float middle;

		Doorway(Door door) {
			this.door = door;
			this.picture = switch (door) {
			case FIRST -> 0;
			case SECOND -> 1;
			case PARLEY -> 2;
			case SITTING, DUEL -> 3;
			};
		}
	}

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Stamp stamp = new Stamp();
	private final PadlockDrop padlock;
	private final Darkness darkness = new Darkness();
	private final Map<Door, Doorway> byDoor = new EnumMap<Door, Doorway>(Door.class);
	private final List<Doorway> doorways = new ArrayList<Doorway>();
	private final Lantern[] lanterns;
	private final Quad quad = new Quad();
	private final Matrix4 room = new Matrix4(), dive = new Matrix4();
	private final Vector2 spot = new Vector2(), centre = new Vector2(), from = new Vector2(), to = new Vector2();
	private final Rectangle area = new Rectangle();
	private Chapter chapter;
	private HallLook look;
	private HallArt art;
	private Campaign progress;
	private Doorway opening, jiggling;
	private float openFor, jiggleFor, time, ceiling;

	Hall(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		padlock = new PadlockDrop(paint);
		lanterns = new Lantern[Door.values().length];
		for (int i = 0; i < lanterns.length; i++) {
			lanterns[i] = new Lantern(paint, i);
		}
	}

	void show(Chapter c, Campaign progress) {
		chapter = c;
		this.progress = progress;
		opening = null;
		look = HallLook.of(c);
		art = assets.hall(c);
		art.prepare();
		doorways.clear();
		byDoor.clear();
		boolean nextFound = false;
		for (Door d : Door.IN_ORDER) {
			if (d == Door.DUEL) {
				continue;
			}
			Doorway way = new Doorway(d);
			way.standing = standing(d, nextFound);
			nextFound |= way.standing == Standing.NEXT;
			doorways.add(way);
			byDoor.put(d, way);
		}
	}

	private Standing standing(Door d, boolean nextFound) {
		if (!progress.ready(chapter, d)) {
			return Standing.LOCKED;
		}
		return progress.done(chapter, d) || nextFound ? Standing.PLAYED : Standing.NEXT;
	}

	void unlock(Door d) {
		if (byDoor.containsKey(d)) {
			padlock.unlock(doorways.indexOf(byDoor.get(d)));
		}
	}

	boolean unlockSprings(Vector2 at) {
		if (!padlock.springs()) {
			return false;
		}
		Rectangle door = doorways.get(padlock.unlocking()).at;
		at.set(Painter.midX(door), FLOOR_H + BAR_AT * door.width / FRAME_W);
		return true;
	}

	void openDoor(Door d) {
		opening = byDoor.get(d);
		openFor = 0;
	}

	void jiggle(Door d) {
		jiggling = byDoor.get(d);
		jiggleFor = 0;
	}

	Door door() {
		return opening == null ? null : opening.door;
	}

	Rectangle arch(Door d) {
		return byDoor.get(d).at;
	}

	float flash() {
		return opening == null ? 0 : FLASH.progress(openFor);
	}

	float diving() {
		return opening == null ? 0 : DIVE.progress(openFor);
	}

	Door doorAt(float x, float y) {
		for (Doorway way : doorways) {
			if (way.at.contains(x, y)) {
				return way.door;
			}
		}
		return null;
	}

	Stamp stamp() {
		return stamp;
	}

	Door update(float dt, float w) {
		stamp.update(dt);
		padlock.update(dt);
		jiggleFor += dt;
		openFor += dt;
		if (opening == null || openFor < THROUGH) {
			return null;
		}
		Door through = opening.door;
		opening = null;
		return through;
	}

	void draw(Campaign progress, float top, float w, float h, float time) {
		this.progress = progress;
		this.time = time;
		float fit = Math.min(1, w / DESIGN_W);
		placeRoom(w, h, fit);
		batch.setTransformMatrix(dive.set(room).translate(w / 2, FLOOR_H, 0).scale(fit, fit, 1));
		area.set(-w / 2 / fit, -FLOOR_H / fit, w / fit, top / fit);
		drawWall(paint, art.wall.get(), area, 0);
		ceiling = (top - FLOOR_H) / fit;
		placeDoors(w, fit);
		for (Doorway way : doorways) {
			drawDoorway(way);
		}
		drawDarkness(area);
		drawLights();
		batch.setTransformMatrix(room);
		Lantern.motes(paint, MOTES, w, top, time);
	}

	private void placeRoom(float w, float h, float fit) {
		room.set(batch.getTransformMatrix());
		if (opening != null) {
			spot.set(w / 2 + opening.middle * fit, FLOOR_H + DIVE_AT * fit);
			centre.set(w / 2, h / 2);
			Painter.lookInto(room, spot, centre, PAN.progress(openFor), 1 + (DIVE_SCALE - 1) * DIVE.progress(openFor));
		}
	}

	static void drawWall(Painter paint, Texture wall, Rectangle shown, float floor) {
		float across = Math.max(shown.width, WALL_W), x = shown.x + (shown.width - across) / 2;
		int rows = wall.getHeight(), floorRows = Math.round(rows * FLOOR_H / (WALL_H + FLOOR_H)), columns = wall.getWidth();
		paint.batch.draw(wall, x, floor, across, shown.y + shown.height - floor, 0, 0, columns, rows - floorRows, false, false);
		paint.batch.draw(wall, x, shown.y, across, floor - shown.y, 0, rows - floorRows, columns, floorRows, false, false);
	}

	private void placeDoors(float w, float fit) {
		int n = doorways.size();
		float step = Math.min(WIDEST_STEP, DOORS_FILL / n);
		for (int i = 0; i < n; i++) {
			Doorway way = doorways.get(i);
			way.middle = (i - (n - 1) / 2f) * step;
			way.at.set(w / 2 + (way.middle - FRAME_W / 2) * fit, FLOOR_H, FRAME_W * fit, (SIGN_AT + SIGN_H) * fit);
			paint.pressable(way.at);
			lanterns[i].hang(art.lantern, look.metal, way.middle + step / 2, LANTERN_AT);
		}
	}

	private float opened(Doorway way) {
		if (way == opening) {
			return Math.max(OPENS.progress(openFor), AJAR);
		}
		return way.standing == Standing.NEXT && !barred(way) ? AJAR + AJAR_SWAY * MathUtils.sin(time * 2) : 0;
	}

	private boolean unlocking(Doorway way) {
		return doorways.indexOf(way) == padlock.unlocking();
	}

	private boolean barred(Doorway way) {
		return way.standing == Standing.LOCKED || unlocking(way) && padlock.fallen() < 1;
	}

	private void drawDoorway(Doorway way) {
		float open = opened(way), left = way.middle - LEAF_W / 2;
		if (open > 0) {
			float foot = LIT_FOOT.toFloatBits(), head = LIT_TOP.toFloatBits();
			quad.corner(left, 0, foot, 0, 0).corner(left, LEAF_H, head, 0, 1).corner(left + LEAF_W, LEAF_H, head, 1, 1).corner(left + LEAF_W, 0, foot, 1, 0)
					.draw(batch, assets.white);
		} else {
			paint.rect(left, 0, LEAF_W, LEAF_H, DARK);
		}
		float shade = 1 - LEAF_SHADE * open;
		batch.setColor(shade, shade, shade, 1);
		piece(art.leaves.get(), way.picture, paint.box(left, 0, LEAF_W * (1 - open * SWING), LEAF_H));
		batch.setColor(Color.WHITE);
		piece(art.frames.get(), way.picture, paint.box(way.middle - FRAME_W / 2, 0, FRAME_W, FRAME_H));
		drawSeals(way);
		if (way != opening) {
			drawBar(way);
		}
		drawSign(way);
	}

	private void piece(Texture sheet, int picture, Rectangle r) {
		int each = sheet.getWidth() / Assets.TABLE_DOORS;
		batch.draw(sheet, r.x, r.y, r.width, r.height, picture * each, 0, each, sheet.getHeight(), false, false);
	}

	private float sealX(Doorway way, int k, int count) {
		return way.middle + (k - (count - 1) / 2f) * SEAL_STEP;
	}

	private void drawSeals(Doorway way) {
		int first = progress.firstSeal(chapter, way.door), count = Campaign.slots(chapter, way.door);
		boolean landed = false;
		for (int k = 0; k < count; k++) {
			float x = sealX(way, k, count);
			paint.centred(assets.sealSocket, x, SEALS_AT, SOCKET);
			if (k == count - 1 && TableChallenge.on(chapter, way.door) != null) {
				paint.centred(assets.giltRing, x, SEALS_AT, DARE_RING);
			}
			if (stamp.marks(first + k) && !landed) {
				landed = true;
				stamp.landAt(way.at.x + way.at.width / 2 + (x - way.middle) * way.at.width / FRAME_W, FLOOR_H + SEALS_AT * way.at.width / FRAME_W);
			}
			if (progress.sealWon(chapter, first + k)) {
				drawSeal(paint, chapter, spot.set(x, SEALS_AT), SEAL, stamp.pressed(first + k));
			}
		}
	}

	static void drawSeal(Painter paint, Chapter c, Vector2 at, float size, float pressed) {
		if (pressed <= 0) {
			return;
		}
		float now = Stamp.size(size, pressed);
		paint.batch.setColor(1, 1, 1, pressed);
		paint.centred(paint.assets.waxSeal, at.x, at.y, now);
		paint.centred(paint.assets.emblem(c.emblem), at.x, at.y, now * EMBLEM / SEAL);
		paint.batch.setColor(Color.WHITE);
	}

	private float rattle(Doorway way) {
		float t = way == jiggling ? Padlock.JIGGLE.progress(jiggleFor) : 1;
		return RATTLE * MathUtils.sin(t * RATTLES * MathUtils.PI2) * (1 - t);
	}

	private void drawBar(Doorway way) {
		if (!barred(way)) {
			return;
		}
		float fallen = unlocking(way) ? padlock.fallen() : 0, y = BAR_AT - BAR_FALL * fallen + rattle(way);
		float turn = look.lean(BAR_TURN, way.picture % 2 == 0), falling = way.picture % 2 == 0 ? BAR_TURN : -BAR_TURN;
		batch.setColor(1, 1, 1, 1 - fallen);
		paint.turned(art.bar, paint.box(way.middle - BAR_W / 2, y - BAR_H / 2, BAR_W, BAR_H), turn + 3 * fallen * falling);
		batch.setColor(Color.WHITE);
		if (unlocking(way)) {
			padlock.dropPadlock(way.middle, BAR_AT, 1, time);
		} else {
			paint.centred(assets.padlock, way.middle, y - 3, PADLOCK);
		}
	}

	private void drawSign(Doorway way) {
		float sway = SIGN_SWAY * MathUtils.sin(time * SIGN_SWAY_RATE + way.picture * 1.9f), hang = ceiling - SIGN_AT - SIGN_H;
		for (int side = -1; side <= 1; side += 2) {
			batch.setColor(look.chain);
			from.set(way.middle + side * CHAIN_AT, ceiling);
			to.set(way.middle + side * CHAIN_AT + MathUtils.sinDeg(sway) * hang, SIGN_AT + SIGN_H - 6);
			paint.line(from, to, CHAIN);
		}
		batch.setColor(Color.WHITE);
		Texture signs = art.signs.get();
		int each = signs.getWidth() / Assets.TABLE_DOORS;
		batch.draw(signs, way.middle - SIGN_W / 2, SIGN_AT, SIGN_W / 2, ceiling - SIGN_AT, SIGN_W, SIGN_H, 1, 1, sway, way.picture * each, 0, each,
				signs.getHeight(), false, false);
		paint.centred(paint.serif(TITLE_SIZE, way.standing == Standing.LOCKED ? Palette.MUTED : Palette.GOLD_LIGHT), way.door.title,
				way.middle + MathUtils.sinDeg(sway) * hang, SIGN_AT + TITLE_RISE);
	}

	private void drawDarkness(Rectangle whole) {
		darkness.fall(look.shade);
		for (int i = 0; i + 1 < doorways.size(); i++) {
			lanterns[i].light(darkness, LANTERN_REACH, 0.95f, time);
		}
		for (Doorway way : doorways) {
			switch (way.standing) {
			case NEXT -> darkness.light(way.middle, 128, 460, 560, 1);
			case PLAYED -> darkness.light(way.middle, 138, 330, 480, 0.6f);
			case LOCKED -> darkness.light(way.middle, BAR_AT, 200, 130, 0.8f);
			}
			darkness.light(way.middle, SIGN_AT + SIGN_H / 2, 230, 110, way.standing == Standing.LOCKED ? 0.5f : 0.95f);
		}
		if (opening != null) {
			float open = OPENS.progress(openFor);
			darkness.light(opening.middle, 118, 1300 * open, 1100 * open, open);
		}
		darkness.draw(paint, whole);
		for (Doorway way : doorways) {
			if (way.standing == Standing.LOCKED) {
				paint.rect(way.middle - LEAF_W / 2 - 26, 0, LEAF_W + 52, LEAF_H + 38, paint.faded(DARK, LOCKED_SHADE));
			}
		}
	}

	private void drawLights() {
		for (int i = 0; i + 1 < doorways.size(); i++) {
			lanterns[i].draw(1, time);
		}
		for (Doorway way : doorways) {
			glowOnSeals(way);
			if (way == opening) {
				float open = OPENS.progress(openFor);
				paint.glowAt(way.middle, 118, 420 * open, 460 * open, paint.faded(Lantern.GOLD, 0.7f * open));
				paint.glowAt(way.middle, 108, 150 * open, 240 * open, paint.faded(Color.WHITE, 0.6f * open));
			} else if (opened(way) > 0) {
				spill(way.middle, 0.8f + 0.2f * MathUtils.sin(time * 2.4f));
			}
		}
	}

	private void glowOnSeals(Doorway way) {
		int first = progress.firstSeal(chapter, way.door), count = Campaign.slots(chapter, way.door);
		for (int k = 0; k < count; k++) {
			if (progress.sealWon(chapter, first + k)) {
				float bright = 0.22f + 0.08f * MathUtils.sin(time * 2 + k);
				paint.glowAt(sealX(way, k, count), SEALS_AT, SEAL * 1.5f, paint.faded(Lantern.GOLD, bright * stamp.pressed(first + k)));
			}
		}
	}

	private void spill(float middle, float beat) {
		paint.glowAt(middle + LEAF_W / 2 - HANDLE_SPILL, 116, 46, 300, paint.faded(Lantern.GOLD, 0.8f * beat));
		paint.glowAt(middle, -3, 240, 36, paint.faded(Lantern.GLOW, 0.75f * beat));
		paint.glowAt(middle, 128, 330, 440, paint.faded(Lantern.GLOW, 0.17f * beat));
	}
}
