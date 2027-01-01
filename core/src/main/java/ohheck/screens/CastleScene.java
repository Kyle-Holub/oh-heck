package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.campaign.Chapter;
import ohheck.fx.Darkness;
import ohheck.rules.Card;
import ohheck.ui.Assets;
import ohheck.ui.HallArt;
import ohheck.ui.Painter;

/*
 * The last champion's door: a great portal at the head of a castle's stairs, chained and dark but for a few candles. Once
 * its seals are all set the chains burst, its braziers catch, light streams from behind it and cards drift round it.
 * Laid out from the middle of the portal and up from the foot of the screen, in the units of the picture it was designed
 * on (tools/castle_art.py), which SCALE brings to the game's.
 */
final class CastleScene implements DoorScene {

	private static final float SCALE = 424f / 480, ART_W = 1300, ART_H = 424;
	private static final float HALF = 132, SPRING = 284, FOOT = 96, RING = 20, HIGH = SPRING - FOOT + HALF, MIDDLE = 232;
	private static final int ON_POST = 2, CARDS = 22, LINKS = 22, FLYING = 44, CANDLES = 6, TONGUES = 14, MOTES = 44, PUFFS = 12;
	private static final float SEAL = 32, CROWN_Y = 446, CROWN_W = 92, CROWN_H = 62, BANNER_X = 380, BANNER_W = 97, BANNER_H = 299, WINDOW_X = 366, WINDOW_Y = 300;
	private static final float SMALL_X = 212, SMALL_Y = 130, BIG_X = 392, BIG_Y = 78, BIG = 1.5f, BOWL_W = 63, BOWL_H = 68;
	private static final float RAYS = 1300, CHAIN_X = HALF + 8, CHAIN_HIGH = 356, CHAIN_LOW = 150, CHAIN_SAG = 12, LINK_W = 21, LINK_H = 15, PADLOCK = 78;
	private static final float DARK_SHUT = 0.78f, DARK_LIT = 0.42f, SWING = 0.86f, LEAF_SHADE = 0.6f, ZOOM = 2.4f, GRAVITY = 450, FLIGHT = 2.2f;
	private static final Color BEHIND = new Color(0.07f, 0.045f, 0.015f, 1f);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Darkness darkness = new Darkness();
	private final Matrix4 room = new Matrix4(), scene = new Matrix4();
	private final Vector2 spot = new Vector2();
	private final Rectangle at = new Rectangle(), area = new Rectangle();
	private final TextureRegion flat, edge;
	private HallArt art;
	private ShowdownDoor door;
	private float time;

	CastleScene(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		Texture chain = assets.castleChain;
		flat = new TextureRegion(chain, 0, 0, chain.getWidth() / 2, chain.getHeight());
		edge = new TextureRegion(chain, chain.getWidth() / 2, 0, chain.getWidth() / 2, chain.getHeight());
	}

	@Override
	public void show(Chapter c) {
		art = assets.hall(c);
		assets.castleBanner.prepare();
	}

	@Override
	public Rectangle at() {
		return at;
	}

	@Override
	public void draw(ShowdownDoor showdown, float top, float w, float now) {
		door = showdown;
		time = now;
		float zoom = 1 + ZOOM * door.entered(), lookAt = MIDDLE * SCALE;
		at.set(w / 2 - HALF * SCALE, FOOT * SCALE, 2 * HALF * SCALE, HIGH * SCALE);
		paint.pressable(at);
		room.set(batch.getTransformMatrix());
		scene.set(room).translate(w / 2 + door.shaken(), lookAt, 0).scale(zoom * SCALE, zoom * SCALE, 1).translate(0, -MIDDLE, 0);
		batch.setTransformMatrix(scene);
		area.set(-w / 2 / SCALE, 0, w / SCALE, top / SCALE);
		whole(art.room.get());
		glowBehind();
		drawCards(false);
		drawDoor();
		whole(art.championsFrame.get());
		drawSeals();
		drawFurniture();
		drawDarkness();
		drawLights();
		drawCards(true);
		drawChains();
		drawMist();
		batch.setTransformMatrix(room);
		Lantern.motes(paint, MOTES, w, top, time);
	}

	private void whole(Texture t) {
		batch.draw(t, -ART_W / 2 / SCALE, 0, ART_W / SCALE, ART_H / SCALE);
	}

	private void glowBehind() {
		float lit = door.brightened();
		for (int side = -1; side <= 1; side += 2) {
			paint.glowAt(side * WINDOW_X, WINDOW_Y, 150, 380, paint.faded(door.light(), 0.25f + 0.4f * lit));
		}
		paint.lighting(true);
		float bright = Math.min(1, 0.08f + 0.5f * lit + 0.4f * door.opened());
		rays(RAYS, time * 1.7f, SPRING, bright);
		rays(RAYS * 0.77f, -time * 2.4f, SPRING, bright);
		paint.lighting(false);
	}

	private void rays(float size, float turn, float y, float alpha) {
		paint.tint(door.light(), alpha);
		paint.turned(assets.castleRays, paint.box(-size / 2, y - size / 2, size, size), turn);
		batch.setColor(Color.WHITE);
	}

	private void drawDoor() {
		float open = door.opened(), seam = door.seam(), shade = 1 - LEAF_SHADE * open;
		paint.rect(-HALF, FOOT, 2 * HALF, HIGH, BEHIND);
		paint.glowAt(0, MIDDLE, 2 * HALF, HIGH * 1.3f, paint.faded(door.light(), seam));
		paint.glowAt(0, MIDDLE, 120 + 140 * open, 380, paint.faded(Color.WHITE, 0.4f + 0.5f * open));
		batch.setColor(shade, shade, shade, 1);
		RoomScene.drawLeaves(paint, art.championsLeaves.get(), paint.box(-HALF, FOOT, 2 * HALF, HIGH), 1 - SWING * open);
		batch.setColor(Color.WHITE);
	}

	private Vector2 socketAt(int i) {
		int each = door.asked() / 2, side = i < each ? -1 : 1, k = Math.min(i, door.asked() - 1 - i);
		float r = HALF + RING;
		if (k < ON_POST) {
			return spot.set(side * r, FOOT + 34 + k * 70);
		}
		float a = (k - ON_POST) * 54f / (each - ON_POST - 1) + 10;
		return spot.set(side * r * MathUtils.cosDeg(a), SPRING + r * MathUtils.sinDeg(a));
	}

	private void drawSeals() {
		for (int i = 0; i < door.seals(); i++) {
			Hall.drawSeal(paint, door.chapter(), socketAt(i), SEAL, door.pressed(i));
		}
	}

	private void drawFurniture() {
		for (int side = -1; side <= 1; side += 2) {
			float sway = 1.1f * MathUtils.sin(time * 0.9f + side);
			paint.hanging(assets.castleBanner.get(), paint.box(side * BANNER_X - BANNER_W / 2, ART_H / SCALE - BANNER_H + 6, BANNER_W, BANNER_H), sway);
			bowl(side * SMALL_X, SMALL_Y, 1);
			bowl(side * BIG_X, BIG_Y, BIG);
		}
		float lit = door.brightened(), size = Ease.lerp(0.9f, 1.1f, lit), y = CROWN_Y + 2.5f * lit * MathUtils.sin(time * 1.1f);
		paint.centred(lit > 0.5f ? assets.duelCrown : assets.duelCrownLocked, 0, y, CROWN_W * size, CROWN_H * size);
	}

	private void bowl(float x, float rim, float size) {
		batch.draw(assets.castleBrazier, x - BOWL_W / 2 * size, rim - BOWL_H * size, BOWL_W * size, BOWL_H * size);
	}

	private void drawDarkness() {
		float lit = door.brightened(), open = door.opened();
		darkness.fall(Ease.lerp(DARK_SHUT, DARK_LIT, lit));
		darkness.light(0, 250, Ease.lerp(520, 860, lit), Ease.lerp(560, 820, lit), Ease.lerp(0.75f, 1, lit));
		for (int side = -1; side <= 1; side += 2) {
			darkness.light(side * SMALL_X, SMALL_Y + 40, 520, 560, door.lit(0));
			darkness.light(side * BIG_X, BIG_Y + 50, 760, 800, door.lit(1));
			darkness.light(side * 200, FOOT - 6, 260, 130, 0.6f);
		}
		darkness.light(0, CROWN_Y, 420, 240, 0.9f * lit);
		darkness.light(0, 50, 700, 200, 0.35f + 0.4f * lit);
		darkness.light(0, MIDDLE, 1500 * open, 1300 * open, open);
		darkness.draw(paint, area);
	}

	private void drawLights() {
		float lit = door.brightened(), open = door.opened(), shut = 1 - open, seam = door.seam() * (0.85f + 0.15f * MathUtils.sin(time * 3));
		Color light = door.light();
		paint.glowAt(0, MIDDLE + 8, 60 + 80 * seam, 460, paint.faded(light, 0.65f * seam * shut));
		paint.glowAt(0, MIDDLE, 8 + 8 * seam, 380, paint.faded(Color.WHITE, 0.7f * seam * shut));
		paint.glowAt(0, FOOT - 8, 300 + 340 * lit, 64, paint.faded(light, 0.45f * seam + 0.3f * open));
		for (int i = 0; i < door.seals(); i++) {
			Vector2 s = socketAt(i);
			paint.glowAt(s.x, s.y, 62, paint.faded(Lantern.GOLD, (0.2f + lit * (0.2f + 0.16f * MathUtils.sin(time * 2.2f - i * 0.5f))) * door.pressed(i)));
		}
		paint.glowAt(0, CROWN_Y, 250, 140, paint.faded(Lantern.GOLD, 0.5f * lit));
		for (int k = 0; k < CANDLES; k++) {
			candle(-1, k, lit);
			candle(1, k, lit);
		}
		for (int side = -1; side <= 1; side += 2) {
			fire(side * SMALL_X, SMALL_Y, 0.9f, door.lit(0));
			fire(side * BIG_X, BIG_Y, 1.35f, door.lit(1));
		}
		if (open > 0) {
			paint.glowAt(0, MIDDLE, 900 * open, paint.faded(light, 0.8f * open));
			paint.glowAt(0, MIDDLE, 500 * open, 640 * open, paint.faded(Color.WHITE, 0.8f * open));
		}
	}

	private void candle(int side, int k, float lit) {
		float alight = k % 3 == 0 ? Math.max(0.6f, lit) : lit;
		if (alight <= 0) {
			return;
		}
		float x = side * (150 + k * 31), y = FOOT + 4 - k * k * 1.15f - k * 7.4f + 9 + k * 1.6f, f = 0.85f + 0.15f * MathUtils.sin(time * 8 + k * 3 + side);
		paint.glowAt(x, y, 46 + k * 5, paint.faded(Lantern.GLOW, 0.6f * alight * f));
		paint.glowAt(x, y, 7 + k, 13 + k, paint.faded(Color.WHITE, alight));
	}

	private void fire(float x, float rim, float size, float lit) {
		if (lit <= 0) {
			return;
		}
		float f = 0.88f + 0.08f * MathUtils.sin(time * 11 + x) + 0.05f * MathUtils.sin(time * 23 + x * 2);
		paint.glowAt(x, rim + 24 * size, 250 * size * f, paint.faded(Lantern.GLOW, 0.5f * lit));
		for (int i = 0; i < TONGUES; i++) {
			float life = (time * (0.9f + 0.5f * scatter(i, 0.618f)) + scatter(i, 0.381f)) % 1, wide = (1 - life) * 32 * size * lit;
			float drift = MathUtils.sin(time * 5 + i * 2 + x) * 7 * size * life + (scatter(i, 0.27f) - 0.5f) * 24 * size * (1 - life);
			paint.glowAt(x + drift, rim + life * 66 * size * f, wide, wide * 1.5f, paint.faded(burning(life), (1 - life) * 0.75f * lit));
		}
	}

	private static Color burning(float life) {
		if (life < 0.25f) {
			return Color.WHITE;
		}
		return life < 0.55f ? Lantern.GOLD : Lantern.GLOW;
	}

	private void drawCards(boolean before) {
		float shown = door.brightened();
		if (shown <= 0) {
			return;
		}
		for (int i = 0; i < CARDS; i++) {
			float around = scatter(i, 0.618f) * 360 + time * 9, near = MathUtils.sinDeg(around), x = MathUtils.cosDeg(around) * (270 + 230 * scatter(i, 0.381f));
			float aside = MathUtils.clamp((Math.abs(x) - 205) / 40, 0, 1);
			if (near > 0 != before || aside == 0) {
				continue;
			}
			float size = (0.5f + 0.4f * scatter(i, 0.27f)) * (1 + 0.35f * near), down = (scatter(i, 0.755f) + time * 0.02f * (1 + size)) % 1;
			drawCard(i, spot.set(x, 430 * (1 - down) + 10), size, shown * aside * Math.min(1, 2.4f * MathUtils.sin(down * MathUtils.PI)));
		}
		batch.setColor(Color.WHITE);
	}

	private void drawCard(int i, Vector2 to, float size, float alpha) {
		float facing = MathUtils.cos(time * 0.9f + i * 2), cw = Assets.CARD_W * size, ch = Assets.CARD_H * size, turn = 28 * MathUtils.sin(time * 0.5f + i);
		TextureRegion side = facing > 0 ? assets.face(Card.ofIndex(i * 7 % Card.COUNT)) : assets.back();
		batch.setColor(1, 1, 1, alpha);
		batch.draw(side, to.x - cw / 2, to.y - ch / 2, cw / 2, ch / 2, cw, ch, Math.abs(facing), 1, turn);
	}

	private void drawChains() {
		float since = door.sinceLanding();
		if (since < 0 && door.sinceFalling() < ShowdownDoor.SETTLES) {
			chain(1, door.rattled() * 2);
			chain(-1, door.rattled() * 2);
			paint.centred(assets.padlock, 0, MIDDLE + 12 + door.rattled() * 2, PADLOCK);
		} else if (since >= 0 && since < FLIGHT) {
			for (int i = 0; i < FLYING; i++) {
				flyingLink(i, since);
			}
		}
		batch.setColor(Color.WHITE);
	}

	private void chain(int way, float shake) {
		float lean = way * MathUtils.atan2(CHAIN_LOW - CHAIN_HIGH, 2 * CHAIN_X) * MathUtils.radDeg;
		for (int k = 0; k <= LINKS; k++) {
			float t = k / (LINKS + 0f), y = Ease.lerp(CHAIN_HIGH, CHAIN_LOW, t) - MathUtils.sin(t * MathUtils.PI) * (CHAIN_SAG + shake);
			link(k, way * Ease.lerp(-CHAIN_X, CHAIN_X, t), y, lean);
		}
	}

	private void link(int k, float x, float y, float turn) {
		batch.draw(k % 2 == 0 ? flat : edge, x - LINK_W / 2, y - LINK_H / 2, LINK_W / 2, LINK_H / 2, LINK_W, LINK_H, 1, 1, turn);
	}

	private void flyingLink(int i, float since) {
		float x = (scatter(i, 0.618f) - 0.5f) * (270 + 760 * since), y = 150 + 210 * scatter(i, 0.381f) + 190 * scatter(i, 0.27f) * since - GRAVITY * since * since;
		batch.setColor(1, 1, 1, MathUtils.clamp(FLIGHT - since, 0, 1));
		link(i, x, y, scatter(i, 0.755f) * 360 + (scatter(i, 0.53f) - 0.5f) * 800 * since);
	}

	private void drawMist() {
		for (int i = 0; i < PUFFS; i++) {
			float across = ((time * 0.035f + scatter(i, 0.381f)) % 1 - 0.5f) * 1400;
			paint.glowAt(across, 26 + 16 * MathUtils.sin(i * 3), 420, 96, paint.faded(door.light(), 0.05f + 0.07f * door.brightened()));
		}
	}

	private static float scatter(int i, float step) {
		return (i * step + 0.13f) % 1f;
	}
}
