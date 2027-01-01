package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.campaign.Chapter;
import ohheck.fx.Darkness;
import ohheck.ui.Assets;
import ohheck.ui.HallArt;
import ohheck.ui.Painter;

/*
 * A champion's door in the corner of his tavern: a heavy pair of leaves shut by a padlocked bar, his light at the seams,
 * between two lanterns and two candles, and a slate that keeps the tally of seals. Chapter 1's has bunting over it.
 * Placed, like the Hall, from the middle of the floor line.
 */
final class RoomScene implements DoorScene {

	private static final float LEAVES_W = 208, LEAVES_H = 282, FRAME_W = 320, FRAME_H = 332;
	private static final int ON_LINTEL = 4, MOTES = 34, PUFFS = 26;
	private static final float POST_X = 122, POST_FOOT = 30, POST_STEP = 63, LINTEL_Y = 303, LINTEL_STEP = 46, SOCKET = 32, SEAL = 29;
	private static final float BAR_W = 322, BAR_H = 50, BAR_Y = 128, BAR_DROP = 123, PADLOCK = 48, BRACKET_X = 78, BRACKET_W = 16, BRACKET_H = 38;
	private static final Color BEHIND = new Color(0.027f, 0.05f, 0.05f, 1f), CHALK = new Color(0.89f, 0.9f, 0.875f, 0.9f),
			DUST = new Color(0.59f, 0.47f, 0.31f, 1f);
	private static final float CROWN_Y = 342, CROWN_W = 64, CROWN_H = 44, CROWN_TURN = 4;
	private static final float SLATE_X = 348, SLATE_Y = 232, SLATE_TITLE_Y = 276, TALLY_W = 10, TALLY_GROUP = 56, TALLY_H = 44, TALLY_LINE = 2.6f;
	private static final float LANTERN_X = 196, LANTERN_Y = 222, LANTERN_REACH = 620, CANDLE_LEFT = -344, CANDLE_RIGHT = 432;
	private static final float DARK_SHUT = 0.64f, DARK_LIT = 0.3f, SWING = 0.82f, LEAF_SHADE = 0.55f, ZOOM = 2, ZOOM_AT = 138;

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Garland garland;
	private final Darkness darkness = new Darkness();
	private final Lantern[] lanterns = new Lantern[2];
	private final Matrix4 room = new Matrix4(), scene = new Matrix4();
	private final Vector2 socket = new Vector2(), from = new Vector2(), to = new Vector2();
	private final Rectangle at = new Rectangle(), area = new Rectangle();
	private HallArt art;
	private HallLook look;
	private ShowdownDoor door;
	private float time;

	RoomScene(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		garland = new Garland(paint);
		for (int i = 0; i < lanterns.length; i++) {
			lanterns[i] = new Lantern(paint, i);
		}
	}

	@Override
	public void show(Chapter c) {
		art = assets.hall(c);
		look = HallLook.of(c);
	}

	@Override
	public Rectangle at() {
		return at;
	}

	@Override
	public void draw(ShowdownDoor showdown, float top, float w, float now) {
		door = showdown;
		time = now;
		float fit = Math.min(1, w / Hall.DESIGN_W), zoom = 1 + ZOOM * door.entered();
		room.set(batch.getTransformMatrix());
		scene.set(room).translate(w / 2 + door.shaken(), Hall.FLOOR_H + ZOOM_AT, 0).scale(zoom, zoom, 1).translate(-w / 2, -Hall.FLOOR_H - ZOOM_AT, 0);
		batch.setTransformMatrix(scene);
		at.set(w / 2 - FRAME_W / 2 * fit, Hall.FLOOR_H, FRAME_W * fit, FRAME_H * fit);
		paint.pressable(at);
		batch.setTransformMatrix(scene.translate(w / 2, Hall.FLOOR_H, 0).scale(fit, fit, 1));
		area.set(-w / 2 / fit, -Hall.FLOOR_H / fit, w / fit, top / fit);
		Hall.drawWall(paint, art.room.get(), area, 0);
		drawDoor();
		drawFrame();
		drawTally();
		drawBar();
		drawDarkness();
		drawLights();
		batch.setTransformMatrix(room);
		if (look == HallLook.RUNDOWN) {
			garland.draw(door.chapter(), w, top, time);
		}
		Lantern.motes(paint, MOTES, w, top, time);
	}

	private void drawDoor() {
		float open = door.opened(), seam = door.seam();
		paint.rect(-LEAVES_W / 2, 0, LEAVES_W, LEAVES_H, BEHIND);
		paint.glowAt(0, 128, LEAVES_W, LEAVES_H, paint.faded(door.light(), seam));
		paint.glowAt(0, 108, Math.min(LEAVES_W, 160 + 200 * open), LEAVES_H, paint.faded(Lantern.GOLD, 0.6f * seam));
		paint.glowAt(0, 108, 60 + 60 * open, 150 + 90 * open, paint.faded(Color.WHITE, 0.3f + 0.3f * open));
		float leaf = 1 - open * SWING, shade = 1 - LEAF_SHADE * open;
		batch.setColor(shade, shade, shade, 1);
		drawLeaves(paint, art.championsLeaves.get(), paint.box(-LEAVES_W / 2, 0, LEAVES_W, LEAVES_H), leaf);
		batch.setColor(Color.WHITE);
	}

	static void drawLeaves(Painter paint, Texture leaves, Rectangle r, float shown) {
		float half = r.width / 2, leaf = half * shown, x = r.x, y = r.y, h = r.height;
		int tw = leaves.getWidth() / 2, th = leaves.getHeight();
		paint.batch.draw(leaves, x, y, leaf - 1, h, 0, 0, tw, th, false, false);
		paint.batch.draw(leaves, x + 2 * half - leaf + 1, y, leaf - 1, h, tw, 0, tw, th, false, false);
	}

	private Vector2 socketAt(int i) {
		int asked = door.asked(), each = (asked - ON_LINTEL) / 2;
		if (i < each) {
			return socket.set(-POST_X, POST_FOOT + i * POST_STEP);
		}
		if (i < each + ON_LINTEL) {
			return socket.set((i - each - (ON_LINTEL - 1) / 2f) * LINTEL_STEP, LINTEL_Y);
		}
		return socket.set(POST_X, POST_FOOT + (asked - 1 - i) * POST_STEP);
	}

	private void drawFrame() {
		batch.draw(art.championsFrame.get(), -FRAME_W / 2, 0, FRAME_W, FRAME_H);
		for (int i = 0; i < door.asked(); i++) {
			Vector2 s = socketAt(i);
			paint.centred(assets.sealSocket, s.x, s.y, SOCKET);
			if (i < door.seals()) {
				Hall.drawSeal(paint, door.chapter(), s, SEAL, door.pressed(i));
			}
		}
		Texture crown = door.brightened() > 0.5f ? assets.duelCrown : assets.duelCrownLocked;
		paint.turned(crown, paint.box(3 - CROWN_W / 2, CROWN_Y - CROWN_H / 2, CROWN_W, CROWN_H), look.lean(CROWN_TURN, true));
	}

	private void drawTally() {
		int asked = door.asked();
		paint.centred(paint.serif(1.3f, CHALK), "Seals", SLATE_X, SLATE_TITLE_Y);
		float left = SLATE_X - (groupStart(asked - 1) + TALLY_W * ((asked - 1) % 5)) / 2;
		for (int i = 0; i < asked; i++) {
			tally(i, left + groupStart(i) + TALLY_W * (i % 5));
		}
		batch.setColor(Color.WHITE);
	}

	private static float groupStart(int i) {
		return i / 5 * TALLY_GROUP;
	}

	private void tally(int i, float x) {
		float foot = 194 + i * 7 % 4;
		paint.tint(CHALK, i < door.seals() ? 0.92f : 0.16f);
		if (i % 5 < 4) {
			paint.line(from.set(x + i * 5 % 3 - 1, foot), to.set(x, foot + TALLY_H), TALLY_LINE);
		} else {
			paint.line(from.set(x - 45, foot + 4), to.set(x - 4, foot + TALLY_H - 6), TALLY_LINE);
		}
	}

	private void drawBar() {
		float fallen = door.sinceFalling(), falling = Math.max(0, fallen), landing = ShowdownDoor.LANDS - ShowdownDoor.FALLS;
		for (int side = -1; side <= 1; side += 2) {
			paint.rect(side * BRACKET_X - BRACKET_W / 2, BAR_Y - BRACKET_H / 2 - 1, BRACKET_W, BRACKET_H, paint.faded(look.metal, 1 - door.opened()));
		}
		if (fallen >= ShowdownDoor.SETTLES) {
			return;
		}
		float bounce = 14 * Math.abs(MathUtils.sin((falling - landing) * 9)) * (float) Math.exp(-(falling - landing) * 6);
		float drop = falling < landing ? BAR_DROP * falling * falling / (landing * landing) : BAR_DROP - bounce;
		float alpha = MathUtils.clamp((ShowdownDoor.SETTLES - falling) * 2, 0, 1), y = BAR_Y - drop + door.rattled();
		batch.setColor(1, 1, 1, alpha);
		paint.turned(art.bar, paint.box(-BAR_W / 2, y - BAR_H / 2, BAR_W, BAR_H), -5 * Math.min(1, falling * 3));
		batch.setColor(Color.WHITE);
		if (falling == 0) {
			paint.centred(assets.padlock, 0, y - 12 + door.rattled(), PADLOCK);
		}
	}

	private void drawDarkness() {
		float lit = door.brightened(), open = door.opened();
		darkness.fall(Ease.lerp(DARK_SHUT, DARK_LIT, lit));
		darkness.light(0, 148, Ease.lerp(520, 700, lit), Ease.lerp(480, 600, lit), Ease.lerp(0.75f, 1, lit));
		for (int i = 0; i < lanterns.length; i++) {
			lanterns[i].hang(art.lantern, look.metal, i == 0 ? -LANTERN_X : LANTERN_X, LANTERN_Y);
			lanterns[i].light(darkness, LANTERN_REACH, door.lit(i), time);
		}
		darkness.light(CANDLE_LEFT, 102, 300, 260, 0.95f);
		darkness.light(CANDLE_RIGHT, 92, 300, 260, 0.95f);
		darkness.light(SLATE_X, SLATE_Y, 300, 220, 0.75f);
		darkness.light(0, 138, 1200 * open, 1000 * open, open);
		darkness.draw(paint, area);
	}

	private void drawLights() {
		float seam = door.seam() * (0.88f + 0.12f * MathUtils.sin(time * 2.6f)), open = door.opened(), shut = 1 - open, lit = door.brightened();
		Color light = door.light();
		for (int i = 0; i < lanterns.length; i++) {
			lanterns[i].draw(door.lit(i), time);
		}
		paint.glowAt(0, 128, 60 + 50 * seam, 330, paint.faded(light, 0.85f * seam * shut));
		paint.glowAt(0, 118, 7 + 5 * seam, 270, paint.faded(Lantern.GOLD, 0.6f * seam * shut));
		paint.glowAt(0, -4, 360, 56, paint.faded(light, 0.8f * seam));
		candle(CANDLE_LEFT, 102, 0);
		candle(CANDLE_RIGHT, 92, 1);
		for (int i = 0; i < door.seals(); i++) {
			Vector2 s = socketAt(i);
			float bright = 0.14f + lit * (0.16f + 0.1f * MathUtils.sin(time * 2 - i * 0.5f));
			paint.glowAt(s.x, s.y, 46, paint.faded(Lantern.GOLD, bright * door.pressed(i)));
		}
		paint.glowAt(0, CROWN_Y, 150, 80, paint.faded(Lantern.GOLD, 0.35f * lit));
		if (open > 0) {
			paint.glowAt(0, 118, 520 * open, paint.faded(Lantern.GOLD, 0.55f * open));
			paint.glowAt(0, 128, 420 * open, 460 * open, paint.faded(light, 0.35f * open));
			paint.glowAt(0, 108, 170 * open, 250 * open, paint.faded(Color.WHITE, 0.7f * open));
		}
		dust(door.sinceLanding());
	}

	private void candle(float x, float y, int i) {
		float f = 0.88f + 0.12f * MathUtils.sin(time * 9 + i * 4);
		paint.glowAt(x, y, 120 * f, paint.faded(Lantern.GLOW, 0.5f));
		paint.glowAt(x, y, 11, 22 * f, paint.faded(Lantern.GOLD, 1));
		paint.glowAt(x, y - 2, 6, 12, Color.WHITE);
	}

	private void dust(float since) {
		if (since < 0 || since > 1.4f) {
			return;
		}
		for (int i = 0; i < PUFFS; i++) {
			float across = (i * 0.618f % 1 - 0.5f) * 330, size = (26 + 40 * (i * 0.381f % 1)) * (1 + since);
			paint.tint(DUST, 0.4f * (1 - since / 1.4f));
			paint.centred(assets.glow, across + across * 0.3f * since, 4 + (20 + 40 * (i * 0.27f % 1)) * since, size, size * 0.7f);
		}
		batch.setColor(Color.WHITE);
	}
}
