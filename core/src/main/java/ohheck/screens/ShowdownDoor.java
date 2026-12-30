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
import ohheck.fx.Darkness;
import ohheck.platform.Audio;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Quad;

/*
 * The champion's door, round the corner from chapter 1's tables: a heavy pair of leaves shut by a padlocked bar, his
 * light at the seams, with a socket in its frame for every seal it takes and a slate that keeps the tally. The first
 * time you come with all it asks, the last seals are stamped in, the padlock gives, the bar crashes down and the
 * lanterns catch. From then on a tap swings it open and you go through. Placed, like TavernHall, from the middle of
 * the floor line.
 */
final class ShowdownDoor {

	private static final float LEAVES_W = 208, LEAVES_H = 282, FRAME_W = 320, FRAME_H = 332;
	private static final int ON_LINTEL = 4, LATE_SEALS = 3, MOTES = 34, PUFFS = 26;
	private static final float POST_X = 122, POST_FOOT = 30, POST_STEP = 63, LINTEL_Y = 303, LINTEL_STEP = 46, SOCKET = 32, SEAL = 29;
	private static final float BAR_W = 322, BAR_H = 50, BAR_Y = 128, BAR_DROP = 123, PADLOCK = 48, BRACKET_X = 78, BRACKET_W = 16, BRACKET_H = 38,
			RATTLE = 3, RATTLES = 4;
	private static final Color BRACKET = new Color(0.137f, 0.125f, 0.106f, 1f), BEHIND = new Color(0.027f, 0.08f, 0.05f, 1f),
			CHALK = new Color(0.89f, 0.9f, 0.875f, 0.9f), DUST = new Color(0.59f, 0.47f, 0.31f, 1f);
	private static final float CROWN_Y = 342, CROWN_W = 64, CROWN_H = 44, CROWN_TURN = 4;
	private static final float SLATE_X = 248, SLATE_Y = 164, SLATE_W = 200, SLATE_H = 136, TALLY_W = 10, TALLY_GROUP = 56, TALLY_H = 30,
			TALLY_LINE = 2.6f;
	private static final float LANTERN_X = 196, LANTERN_Y = 222, LANTERN_REACH = 620, CANDLE_LEFT = -344, CANDLE_RIGHT = 432;
	private static final float DARK_SHUT = 0.64f, DARK_LIT = 0.3f, TITLE_SIZE = 1.6f, LINE_SIZE = 1.1f;
	private static final float FIRST_STAMP = 0.4f, STAMP_EVERY = 0.4f, UNLATCHES = 1.7f, FALLS = 1.75f, LANDS = 2.17f, OVER = 4.2f,
			SETTLES = 1.6f;
	private static final float[] LANTERNS_CATCH = { 2.3f, 2.55f };
	private static final Tween BRIGHTENS = Tween.over(0.4f, Ease.SMOOTH).after(2.4f), RETITLED = Tween.over(0.4f, Ease.SMOOTH).after(3.1f),
			SEAM_WAKES = Tween.over(0.8f, Ease.SMOOTH).after(1.8f), HOT = Tween.over(0.3f, Ease.OUT);
	private static final Tween SWINGS = Tween.over(1.5f, Ease.SMOOTH).after(0.35f), ZOOMS = Tween.over(1.6f, Ease.SMOOTH).after(0.8f),
			WHITENS = Tween.over(0.6f, Ease.SMOOTH).after(1.8f);
	private static final float THROUGH = 2.4f, SEAM_SHUT = 0.3f, SWING = 0.82f, LEAF_SHADE = 0.55f, ZOOM = 2, ZOOM_AT = 138, SHAKE = 3,
			SHAKE_FOR = 0.28f;

	private enum Phase {
		SHUT, UNLOCKING, OPEN, ENTERING
	}

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Audio audio;
	private final HallDressing dressing;
	private final Darkness darkness = new Darkness();
	private final Lantern[] lanterns = new Lantern[2];
	private final Matrix4 room = new Matrix4(), scene = new Matrix4();
	private final Vector2 socket = new Vector2(), from = new Vector2(), to = new Vector2();
	private final Rectangle at = new Rectangle(), area = new Rectangle();
	private final Color light = new Color(Color.WHITE);
	private final Quad quad = new Quad();
	private Chapter chapter;
	private Phase phase = Phase.SHUT;
	private int seals, asked;
	private float phaseFor, rattleFor = Padlock.JIGGLE.end(), time;
	private String title = "", line = "", count = "";

	ShowdownDoor(Painter paint, Audio audio) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.audio = audio;
		dressing = new HallDressing(paint);
		for (int i = 0; i < lanterns.length; i++) {
			lanterns[i] = new Lantern(paint, i);
		}
	}

	void show(Chapter c, Campaign progress, boolean barSeenOff) {
		chapter = c;
		asked = c.showdownSeals;
		seals = Math.min(asked, progress.seals(c));
		Color.rgb888ToColor(light, Cosmetic.of(c).sparkle);
		count = seals + " of " + asked + " seals";
		boolean ready = progress.ready(c, Door.DUEL);
		enter(ready && barSeenOff ? Phase.OPEN : Phase.SHUT);
		if (!ready) {
			title = "The showdown";
			line = lockedLine(progress);
		}
	}

	private String lockedLine(Campaign progress) {
		int left = asked - seals;
		if (left > 0) {
			return left == 1 ? "1 more seal and the bar comes off" : left + " more seals and the bar comes off";
		}
		return progress.finalTableDone(chapter) ? "" : "Play the Final table and the bar comes off";
	}

	private void enter(Phase next) {
		phase = next;
		phaseFor = 0;
		title = next == Phase.OPEN ? "Showdown" : "The showdown";
		line = switch (next) {
		case OPEN -> "Tap the door to face " + chapter.champion().name;
		case UNLOCKING -> "Off comes the bar";
		case SHUT, ENTERING -> "";
		};
	}

	void unlock() {
		enter(Phase.UNLOCKING);
	}

	void go() {
		enter(Phase.ENTERING);
		audio.play(Audio.Effect.DOOR);
	}

	void rattle() {
		rattleFor = 0;
		Padlock.rattle(audio);
	}

	boolean busy() {
		return phase == Phase.UNLOCKING || phase == Phase.ENTERING;
	}

	boolean entering() {
		return phase == Phase.ENTERING;
	}

	boolean opensAt(float x, float y) {
		return at.contains(x, y);
	}

	boolean open() {
		return phase == Phase.OPEN;
	}

	String tag() {
		return "showdown:" + switch (phase) {
		case SHUT -> "shut";
		case UNLOCKING -> phaseFor < LANDS ? "unlocking" : "unlocked";
		case OPEN -> "open";
		case ENTERING -> "entering";
		};
	}

	boolean update(float dt) {
		rattleFor += dt;
		float before = phaseFor;
		phaseFor += dt;
		if (phase == Phase.UNLOCKING) {
			soundTheUnlocking(before);
			if (phaseFor >= OVER) {
				enter(Phase.OPEN);
			}
		}
		if (phase == Phase.ENTERING && passes(before, ZOOMS.start())) {
			audio.play(Audio.Effect.WHOOSH);
		}
		return phase == Phase.ENTERING && phaseFor >= THROUGH;
	}

	private boolean passes(float before, float moment) {
		return before < moment && phaseFor >= moment;
	}

	private void soundTheUnlocking(float before) {
		for (int i = 0; i < LATE_SEALS; i++) {
			if (passes(before, FIRST_STAMP + i * STAMP_EVERY)) {
				audio.play(Audio.Effect.STAMP);
				audio.buzz(Audio.Buzz.TAP);
			}
		}
		if (passes(before, UNLATCHES)) {
			audio.play(Audio.Effect.LATCH);
		}
		if (passes(before, LANDS)) {
			audio.play(Audio.Effect.THUMP);
			audio.play(Audio.Effect.CRACK);
			audio.buzz(Audio.Buzz.THUD);
		}
		for (float moment : LANTERNS_CATCH) {
			if (passes(before, moment)) {
				audio.play(Audio.Effect.WHUMP);
			}
		}
	}

	private float shownBy(Tween change) {
		return switch (phase) {
		case SHUT -> 0;
		case UNLOCKING -> change.progress(phaseFor);
		case OPEN, ENTERING -> 1;
		};
	}

	private float lit(int lantern) {
		return shownBy(BRIGHTENS.after(LANTERNS_CATCH[lantern]));
	}

	private float opened() {
		return phase == Phase.ENTERING ? SWINGS.progress(phaseFor) : 0;
	}

	void draw(float top, float w, float now) {
		time = now;
		float fit = Math.min(1, w / TavernHall.DESIGN_W), into = phase == Phase.ENTERING ? ZOOMS.progress(phaseFor) : 0, zoom = 1 + ZOOM * into;
		room.set(batch.getTransformMatrix());
		scene.set(room).translate(w / 2 + shake(), TavernHall.FLOOR_H + ZOOM_AT, 0).scale(zoom, zoom, 1).translate(-w / 2, -TavernHall.FLOOR_H - ZOOM_AT, 0);
		batch.setTransformMatrix(scene);
		TavernHall.drawWall(paint, w, top);
		batch.setTransformMatrix(scene.translate(w / 2, TavernHall.FLOOR_H, 0).scale(fit, fit, 1));
		at.set(w / 2 - FRAME_W / 2 * fit, TavernHall.FLOOR_H, FRAME_W * fit, FRAME_H * fit);
		paint.pressable(at);
		drawDoor();
		drawFrame();
		drawRoom();
		drawSlate();
		drawBar();
		drawDarkness(area.set(-w / 2 / fit, -TavernHall.FLOOR_H / fit, w / fit, top / fit));
		drawLights();
		batch.setTransformMatrix(room);
		dressing.drawGarland(chapter, w, top, time);
		Lantern.motes(paint, MOTES, w, top, time);
		drawWords(w, 1 - Math.min(1, into * 4));
		if (phase == Phase.ENTERING) {
			paint.rect(0, 0, w, top, paint.faded(Palette.LAMP, WHITENS.progress(phaseFor)));
		}
	}

	private float shake() {
		float since = phaseFor - LANDS;
		return phase == Phase.UNLOCKING && since > 0 && since < SHAKE_FOR ? SHAKE * MathUtils.sin(since * 90) * (1 - since / SHAKE_FOR) : 0;
	}

	private float seam() {
		return Ease.lerp(SEAM_SHUT, 1, shownBy(SEAM_WAKES));
	}

	private void drawDoor() {
		float open = opened(), seam = seam();
		paint.rect(-LEAVES_W / 2, 0, LEAVES_W, LEAVES_H, BEHIND);
		paint.glowAt(0, 128, LEAVES_W, LEAVES_H, paint.faded(light, seam));
		paint.glowAt(0, 108, Math.min(LEAVES_W, 160 + 200 * open), LEAVES_H, paint.faded(Lantern.GOLD, 0.6f * seam));
		paint.glowAt(0, 108, 60 + 60 * open, 150 + 90 * open, paint.faded(Color.WHITE, 0.3f + 0.3f * open));
		Texture leaves = assets.championsLeaves.get();
		float half = LEAVES_W / 2, leaf = half * (1 - open * SWING), shade = 1 - LEAF_SHADE * open;
		int tw = leaves.getWidth() / 2, th = leaves.getHeight();
		batch.setColor(shade, shade, shade, 1);
		batch.draw(leaves, -half, 0, leaf - 1, LEAVES_H, 0, 0, tw, th, false, false);
		batch.draw(leaves, half - leaf + 1, 0, leaf - 1, LEAVES_H, tw, 0, tw, th, false, false);
		batch.setColor(Color.WHITE);
	}

	private Vector2 socketAt(int i) {
		int each = (asked - ON_LINTEL) / 2;
		if (i < each) {
			return socket.set(-POST_X, POST_FOOT + i * POST_STEP);
		}
		if (i < each + ON_LINTEL) {
			return socket.set((i - each - (ON_LINTEL - 1) / 2f) * LINTEL_STEP, LINTEL_Y);
		}
		return socket.set(POST_X, POST_FOOT + (asked - 1 - i) * POST_STEP);
	}

	private float pressed(int i) {
		int late = i - (asked - LATE_SEALS);
		if (phase != Phase.UNLOCKING || late < 0) {
			return 1;
		}
		return HOT.progress(phaseFor - FIRST_STAMP - late * STAMP_EVERY + HOT.end());
	}

	private void drawFrame() {
		batch.draw(assets.championsFrame.get(), -FRAME_W / 2, 0, FRAME_W, FRAME_H);
		for (int i = 0; i < asked; i++) {
			Vector2 s = socketAt(i);
			paint.centred(assets.sealSocket, s.x, s.y, SOCKET);
			if (i < seals) {
				TavernHall.drawSeal(paint, s.x, s.y, SEAL, pressed(i));
			}
		}
		Texture crown = shownBy(BRIGHTENS) > 0.5f ? assets.duelCrown : assets.duelCrownLocked;
		paint.turned(crown, paint.box(3 - CROWN_W / 2, CROWN_Y - CROWN_H / 2, CROWN_W, CROWN_H), CROWN_TURN);
	}

	private void drawRoom() {
		batch.draw(assets.tavernShelf, -468, 121, 214, 185);
		batch.draw(assets.tavernBarrels, -490, -12, 180, 170);
		batch.draw(assets.tavernTable, 256, -6, 220, 100);
		batch.draw(assets.tavernCarpet, -145, -TavernHall.FLOOR_H, 290, TavernHall.FLOOR_H);
		batch.draw(assets.slate, SLATE_X, SLATE_Y, SLATE_W, SLATE_H);
	}

	private void drawSlate() {
		float x = SLATE_X + SLATE_W / 2;
		if (shownBy(RETITLED) > 0.5f) {
			paint.centred(paint.ui(1.2f, CHALK), "Tonight", x, 272);
			paint.centred(paint.serif(1.6f, CHALK), chapter.champion().name, x, 246);
			paint.centred(paint.ui(1.1f, CHALK), "against you", x, 212);
			return;
		}
		paint.centred(paint.serif(1.3f, CHALK), "Seals", x, 276);
		float left = x - (groupStart(asked - 1) + TALLY_W * ((asked - 1) % 5)) / 2;
		for (int i = 0; i < asked; i++) {
			tally(i, left + groupStart(i) + TALLY_W * (i % 5));
		}
		batch.setColor(Color.WHITE);
		paint.centred(paint.ui(1.1f, CHALK), count, x, 206);
	}

	private static float groupStart(int i) {
		return i / 5 * TALLY_GROUP;
	}

	private void tally(int i, float x) {
		float foot = 216 + i * 7 % 4;
		paint.tint(CHALK, i < seals ? 0.92f : 0.16f);
		if (i % 5 < 4) {
			paint.line(from.set(x + i * 5 % 3 - 1, foot), to.set(x, foot + TALLY_H), TALLY_LINE);
		} else {
			paint.line(from.set(x - 45, foot + 4), to.set(x - 4, foot + TALLY_H - 5), TALLY_LINE);
		}
	}

	private float barFallen() {
		return switch (phase) {
		case SHUT -> -1;
		case UNLOCKING -> phaseFor - FALLS;
		case OPEN, ENTERING -> SETTLES;
		};
	}

	private void drawBar() {
		float fallen = barFallen(), falling = Math.max(0, fallen), landing = LANDS - FALLS;
		for (int side = -1; side <= 1; side += 2) {
			paint.rect(side * BRACKET_X - BRACKET_W / 2, BAR_Y - BRACKET_H / 2 - 1, BRACKET_W, BRACKET_H, paint.faded(BRACKET, 1 - opened()));
		}
		if (fallen >= SETTLES) {
			return;
		}
		float bounce = 14 * Math.abs(MathUtils.sin((falling - landing) * 9)) * (float) Math.exp(-(falling - landing) * 6);
		float drop = falling < landing ? BAR_DROP * falling * falling / (landing * landing) : BAR_DROP - bounce;
		float jiggled = Padlock.JIGGLE.progress(rattleFor), shaken = RATTLE * MathUtils.sin(jiggled * RATTLES * MathUtils.PI2) * (1 - jiggled);
		float alpha = MathUtils.clamp((SETTLES - falling) * 2, 0, 1), y = BAR_Y - drop + shaken;
		batch.setColor(1, 1, 1, alpha);
		paint.turned(assets.doorBar, paint.box(-BAR_W / 2, y - BAR_H / 2, BAR_W, BAR_H), -5 * Math.min(1, falling * 3));
		batch.setColor(Color.WHITE);
		if (falling == 0) {
			paint.centred(assets.padlock, 0, y - 12 + shaken, PADLOCK);
		}
	}

	private void drawDarkness(Rectangle whole) {
		float lit = shownBy(BRIGHTENS), open = opened();
		darkness.fall(Ease.lerp(DARK_SHUT, DARK_LIT, lit));
		darkness.light(0, 148, Ease.lerp(520, 700, lit), Ease.lerp(480, 600, lit), Ease.lerp(0.75f, 1, lit));
		for (int i = 0; i < lanterns.length; i++) {
			lanterns[i].hang(i == 0 ? -LANTERN_X : LANTERN_X, LANTERN_Y);
			lanterns[i].light(darkness, LANTERN_REACH, lit(i), time);
		}
		darkness.light(CANDLE_LEFT, 102, 300, 260, 0.95f);
		darkness.light(CANDLE_RIGHT, 92, 300, 260, 0.95f);
		darkness.light(SLATE_X + SLATE_W / 2, SLATE_Y + SLATE_H / 2, 300, 220, 0.75f);
		darkness.light(0, 138, 1200 * open, 1000 * open, open);
		darkness.draw(paint, whole);
	}

	private void drawLights() {
		float seam = seam() * (0.88f + 0.12f * MathUtils.sin(time * 2.6f)), open = opened(), shut = 1 - open, lit = shownBy(BRIGHTENS);
		for (int i = 0; i < lanterns.length; i++) {
			lanterns[i].draw(lit(i), time);
		}
		paint.glowAt(0, 128, 60 + 50 * seam, 330, paint.faded(light, 0.85f * seam * shut));
		paint.glowAt(0, 118, 7 + 5 * seam, 270, paint.faded(Lantern.GOLD, 0.6f * seam * shut));
		paint.glowAt(0, -4, 360, 56, paint.faded(light, 0.8f * seam));
		candle(CANDLE_LEFT, 102, 0);
		candle(CANDLE_RIGHT, 92, 1);
		for (int i = 0; i < seals; i++) {
			Vector2 s = socketAt(i);
			float bright = 0.14f + lit * (0.16f + 0.1f * MathUtils.sin(time * 2 - i * 0.5f));
			paint.glowAt(s.x, s.y, 46, paint.faded(Lantern.GOLD, bright * pressed(i)));
		}
		paint.glowAt(0, CROWN_Y, 150, 80, paint.faded(Lantern.GOLD, 0.35f * lit));
		if (open > 0) {
			paint.glowAt(0, 118, 520 * open, paint.faded(Lantern.GOLD, 0.55f * open));
			paint.glowAt(0, 128, 420 * open, 460 * open, paint.faded(light, 0.35f * open));
			paint.glowAt(0, 108, 170 * open, 250 * open, paint.faded(Color.WHITE, 0.7f * open));
		}
		dust(phaseFor - LANDS);
	}

	private void candle(float x, float y, int i) {
		float f = 0.88f + 0.12f * MathUtils.sin(time * 9 + i * 4);
		paint.glowAt(x, y, 120 * f, paint.faded(Lantern.GLOW, 0.5f));
		paint.glowAt(x, y, 11, 22 * f, paint.faded(Lantern.GOLD, 1));
		paint.glowAt(x, y - 2, 6, 12, Color.WHITE);
	}

	private void dust(float since) {
		if (phase != Phase.UNLOCKING || since < 0 || since > 1.4f) {
			return;
		}
		for (int i = 0; i < PUFFS; i++) {
			float across = (i * 0.618f % 1 - 0.5f) * 330, size = (26 + 40 * (i * 0.381f % 1)) * (1 + since);
			paint.tint(DUST, 0.4f * (1 - since / 1.4f));
			paint.centred(assets.glow, across + across * 0.3f * since, 4 + (20 + 40 * (i * 0.27f % 1)) * since, size, size * 0.7f);
		}
		batch.setColor(Color.WHITE);
	}

	private void drawWords(float w, float alpha) {
		if (alpha <= 0) {
			return;
		}
		float dark = Color.toFloatBits(0.03f, 0.016f, 0.008f, 0.75f * alpha), clear = Color.toFloatBits(0.03f, 0.016f, 0.008f, 0);
		quad.corner(0, 0, dark, 0, 0).corner(0, 66, clear, 0, 1).corner(w, 66, clear, 1, 1).corner(w, 0, dark, 1, 0).draw(batch, assets.white);
		paint.centred(paint.serif(TITLE_SIZE, Palette.GOLD_LIGHT, alpha), title, w / 2, 48);
		paint.centred(paint.ui(LINE_SIZE, Palette.CREAM, alpha), line, w / 2, 21);
	}
}
