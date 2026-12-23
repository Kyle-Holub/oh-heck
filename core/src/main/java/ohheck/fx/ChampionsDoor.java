package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.ui.Assets;
import ohheck.ui.Painter;

/*
 * The heavy door at the end of the corridor, ajar, the champion's light leaking from the crack across the floor and
 * walls, with fog curling out of the doorway and sparks of that light drifting from it. It swings open as the walk
 * ends onto a dark room lit by one point of that light far back in it, motes twinkling between, and the fog and
 * sparks pour out. Everything is sized from the doorway as it looks from where you stand.
 */
final class ChampionsDoor {

	private static final float WIDTH = 220f, HEIGHT = 360f, FRAME = 18f, CRACK = 0.06f, AJAR = 0.2f, SWING_FROM = 0.8f;
	private static final float LIGHT_REACH = 700f, LIGHT_Y = HEIGHT * 0.4f, LIGHT_STRENGTH = 1.6f;
	private static final float ROOM = 1400f, ROOM_LIGHT_Y = 40f, CORE = 52f, HALO = 150f, FLARE = 680f, FLARE_FITS = 0.96f;
	private static final int MOTES = 40, WISPS = 16, SPARKS = 44;
	private static final float MOTE_SIZE = 14f, WISP_RATE = 0.12f, WISP_ALPHA = 0.5f, SPARK_RATE = 0.3f, SPARK_SIZE = 5f;
	private static final Color FRAME_WOOD = new Color(0.05f, 0.035f, 0.025f, 1f), MIST = new Color(0.55f, 0.55f, 0.6f, 1f);

	private final Painter paint;
	private final Assets assets;
	private final SpriteBatch batch;
	private final Color light = new Color(), mist = new Color();
	private final Rectangle doorway = new Rectangle();
	private float time, open, middle;

	ChampionsDoor(Painter paint) {
		this.paint = paint;
		this.assets = paint.assets;
		this.batch = paint.batch;
	}

	void lit(Color champion) {
		light.set(champion);
		mist.set(MIST).lerp(champion, 0.45f);
	}

	void update(float dt) {
		time += dt;
	}

	void approached(float walked) {
		if (walked < SWING_FROM) {
			open = MathUtils.lerp(CRACK, AJAR, walked / SWING_FROM);
		} else {
			open = MathUtils.lerp(AJAR, 1, Ease.IN.apply((walked - SWING_FROM) / (1 - SWING_FROM)));
		}
	}

	float lightAt(float across, float aboveFloor, float before) {
		float dx = across / LIGHT_REACH, dy = (aboveFloor - LIGHT_Y) / LIGHT_REACH, dz = before / LIGHT_REACH;
		float d2 = dx * dx + dy * dy + dz * dz;
		return LIGHT_STRENGTH * open / (1 + d2 * d2);
	}

	void draw(float cx, float eyeLevel, float depth) {
		float scale = Corridor.FOCAL / depth, unfogged = (float) Math.exp(-depth / (Corridor.FOG * 2));
		doorway.set(cx - WIDTH * scale / 2, eyeLevel - Corridor.HALF_H * scale, WIDTH * scale, HEIGHT * scale);
		middle = cx;
		drawFrame(FRAME * scale);
		drawRoom(eyeLevel, Corridor.FOCAL / (depth + ROOM), unfogged * (0.55f + 0.45f * open));
		drawLeaf();
		drawLeakingLight(unfogged);
		drawFog(unfogged);
		drawSparks(scale);
		batch.setColor(Color.WHITE);
	}

	private float gap() {
		return doorway.width * open;
	}

	private float gapMiddle() {
		return doorway.x + doorway.width - gap() / 2;
	}

	private void drawFrame(float thick) {
		batch.setColor(FRAME_WOOD);
		batch.draw(assets.white, doorway.x - thick, doorway.y, doorway.width + 2 * thick, doorway.height + thick);
	}

	private void drawLeaf() {
		float width = doorway.width - gap(), lit = 0.28f + 0.2f * open;
		if (width > 0.5f) {
			batch.setColor(lit, lit * 0.92f, lit * 0.85f, 1f);
			batch.draw(assets.tavernDoor, doorway.x, doorway.y, width, doorway.height);
		}
	}

	private void drawLeakingLight(float unfogged) {
		float shut = 1 - open, spill = gap() + doorway.width * 0.5f;
		paint.lighting(true);
		paint.tint(light, Math.min(1, 0.7f * unfogged + 0.3f) * shut * shut);
		paint.centred(assets.glow, gapMiddle(), doorway.y + doorway.height / 2, gap() + doorway.width * 0.3f, doorway.height * 1.1f);
		paint.tint(light, 0.8f * unfogged);
		paint.centred(assets.glow, gapMiddle(), doorway.y - doorway.height * 0.02f, spill * 2.4f, doorway.height * 0.4f);
		paint.lighting(false);
	}

	private void drawRoom(float eyeLevel, float scale, float strength) {
		batch.setColor(light.r * 0.1f, light.g * 0.1f, light.b * 0.1f, 1f);
		batch.draw(assets.white, doorway.x, doorway.y, doorway.width, doorway.height);
		paint.lighting(true);
		drawFarLight(eyeLevel, scale, strength);
		drawMotes(strength);
		paint.lighting(false);
	}

	private void drawFarLight(float eyeLevel, float scale, float strength) {
		float y = eyeLevel + ROOM_LIGHT_Y * scale, floor = eyeLevel - Corridor.HALF_H * scale;
		float flicker = 0.9f + 0.1f * MathUtils.sin(time * 7f) * MathUtils.sin(time * 2.3f + 1f);
		float pool = HALO * 4.8f * scale, halo = HALO * scale * flicker, flare = Math.min(FLARE * scale, doorway.width * FLARE_FITS) * flicker;
		paint.tint(light, strength * 0.2f);
		paint.centred(assets.glow, middle, floor, pool, pool * 0.06f);
		paint.tint(light, strength * 0.22f);
		paint.centred(assets.glow, middle, y, doorway.width * 1.2f, doorway.height * 1.2f);
		paint.tint(light, strength * 0.75f);
		paint.centred(assets.glow, middle, y, halo * 3.2f);
		paint.tint(light, strength);
		paint.centred(assets.glow, middle, y, halo);
		paint.tint(light, strength * 0.6f);
		paint.centred(assets.glow, middle, y, flare, halo * 0.12f);
		paint.centred(assets.glow, middle, y, halo * 0.08f, flare / 2);
		paint.tint(Color.WHITE, strength);
		paint.centred(assets.glow, middle, y, CORE * scale * flicker);
	}

	private void drawMotes(float strength) {
		for (int i = 0; i < MOTES; i++) {
			float across = 0.05f + 0.9f * scatter(i, 0.618f) + 0.03f * MathUtils.sin(time * 0.7f + i * 1.3f);
			float risen = (i * 0.381f + time * (0.015f + 0.01f * scatter(i, 0.27f))) % 1f;
			float twinkle = MathUtils.sin(time * (1.5f + (i % 5) * 0.6f) + i * 2.1f);
			float alpha = strength * twinkle * twinkle * MathUtils.sin(risen * MathUtils.PI);
			float size = MOTE_SIZE * (0.5f + scatter(i, 0.53f)) * doorway.width / WIDTH;
			float x = doorway.x + doorway.width * across, y = doorway.y + doorway.height * risen;
			paint.tint(light, alpha * 0.7f);
			paint.centred(assets.glow, x, y, size);
			paint.tint(Color.WHITE, alpha);
			paint.centred(assets.glow, x, y, size * 0.3f);
		}
	}

	private void drawFog(float unfogged) {
		float strength = WISP_ALPHA * (0.35f + 0.65f * open) * MathUtils.clamp(unfogged * 1.6f, 0.6f, 1);
		for (int i = 0; i < WISPS; i++) {
			float life = (time * WISP_RATE + i / (float) WISPS) % 1f, size = doorway.width * (1.2f + 2.6f * life);
			float across = eitherSide(i, 0.618f) * (0.3f + 1.4f * life) + 0.1f * MathUtils.sin(time * 0.5f + i);
			float up = 0.02f + 0.3f * scatter(i, 0.37f);
			paint.tint(mist, strength * MathUtils.sin(life * MathUtils.PI));
			paint.centred(assets.glow, gapMiddle() + doorway.width * across, doorway.y + doorway.height * up - size * 0.35f, size, size * 0.6f);
		}
	}

	private void drawSparks(float scale) {
		float spread = gap() + doorway.width * 0.1f, closeness = Math.max(0.6f, scale * 3f);
		paint.lighting(true);
		for (int i = 0; i < SPARKS; i++) {
			float life = (time * SPARK_RATE * (0.7f + (i * 0.29f) % 0.6f) + i * 0.618f) % 1f;
			float across = eitherSide(i, 0.41f) * (0.5f + life * (1.5f + 2f * open));
			float up = 0.1f + 0.75f * scatter(i, 0.73f) + 0.25f * life + 0.02f * MathUtils.sin(time * 3f + i);
			float size = SPARK_SIZE * (0.6f + 2.4f * life) * closeness, alpha = (0.4f + 0.6f * open) * MathUtils.sin(life * MathUtils.PI);
			float x = gapMiddle() + spread * across, y = doorway.y + doorway.height * up;
			paint.tint(light, alpha);
			paint.centred(assets.glow, x, y, size);
			paint.tint(Color.WHITE, alpha * 0.6f);
			paint.centred(assets.glow, x, y, size / 2);
		}
		paint.lighting(false);
	}

	private static float scatter(int i, float step) {
		return (i * step) % 1f;
	}

	private static float eitherSide(int i, float step) {
		return scatter(i, step) * 2 - 1;
	}
}
