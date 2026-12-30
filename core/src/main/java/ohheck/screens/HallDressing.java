package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The wall behind a chapter's doors and what hangs on it, under a lamp that lights its middle. A rundown tavern
 * (chapters 1 and 2) has rough planks between dark beams, and a string of bunting sagging from either side to the
 * chapter's sign, a medallion hung crooked on two ropes, one flag lost. An upscale one (3 and 4) has soot-stained brick
 * over a dark dado, and a brass rail under the ceiling, the sign hung square from it on chains and velvet pennants in
 * the gaps between the doors (but the middle one, where the sign is) and at either end. The cloth is the chapter's
 * colour, and everything hanging sways a little.
 */
final class HallDressing {

	private static final float PLANK_TILE = 300, BRICK_TILE = 170, FLOOR_H = 34, BEAM_H = 12, DADO_H = 40, WALL_LIGHT = 0.55f,
			CLOTH_SHADE = 0.55f, SOOT_H = 150, SOOT = 0.85f, LAMP_Y = 0.6f, LAMP_W = 1.7f, LAMP_H = 2.4f;
	private static final float SIGN = 74, SIGN_DROP = 44, SIGN_CLEAR = 42, ANCHOR = 30, ATTACH_X = 0.28f, ATTACH_Y = 0.42f,
			SIGN_GLOW = 2.6f, SIGN_EMBLEM = 0.45f, CHAINS_CLOSER = 0.7f, CROOKED = -4, LOOSE_SWAY = 3, SQUARE_SWAY = 1.5f,
			SIGN_SWAY_RATE = 1.1f;
	private static final float FLAG = 22, FLAG_STEP = 52, SAG_LEFT = 34, SAG_RIGHT = 26, STRING_DROP = 4, FLAG_SWAY = 3,
			FLAG_SWAY_RATE = 1.7f, FLAG_EMBLEM = 9, FLAG_EMBLEM_AT = 0.38f, ROPE = 1.5f;
	private static final int ROPE_STEPS = 12, LOST_FLAG = 5;
	private static final float RAIL_DROP = 8, RAIL_H = 4, RAIL_INSET = 10, KNOB = 12, PENNANT_W = 30, PENNANT_H = 112,
			PENNANT_EMBLEM = 20, PENNANT_EMBLEM_AT = 0.4f, PENNANT_SWAY = 1.6f, PENNANT_SWAY_RATE = 1.3f, CHAIN = 1.5f;
	private static final Color BEAM = new Color(0.16f, 0.1f, 0.055f, 1), FLOOR = new Color(0.14f, 0.086f, 0.047f, 1),
			DADO = new Color(0.12f, 0.067f, 0.043f, 1), SOOT_COLOUR = new Color(0.03f, 0.025f, 0.02f, 1),
			PLAIN_CLOTH = new Color(0.36f, 0.26f, 0.16f, 1), ROPE_COLOUR = new Color(0.47f, 0.36f, 0.22f, 1),
			STITCHING = new Color(0.88f, 0.78f, 0.59f, 1), SIGN_LIGHT = new Color(1f, 0.75f, 0.4f, 0.4f),
			BRASS_DARK = new Color(0.55f, 0.41f, 0.17f, 1);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Color cloth = new Color();
	private final Vector2 at = new Vector2(), emblemAt = new Vector2(), anchor = new Vector2(), attach = new Vector2();
	private final Vector2 from = new Vector2(), to = new Vector2();
	private float swagLeft, swagRight, swagY, swagSag;

	HallDressing(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
	}

	void drawWall(Chapter c, float w, float top) {
		Texture wall = c.upscale() ? assets.hallBrick : assets.hallPlanks;
		float tile = c.upscale() ? BRICK_TILE : PLANK_TILE;
		batch.setColor(WALL_LIGHT, WALL_LIGHT, WALL_LIGHT, 1);
		batch.draw(wall, 0, FLOOR_H, w, top - FLOOR_H, 0, 0, w / tile, (top - FLOOR_H) / tile);
		batch.setColor(Color.WHITE);
		if (c.upscale()) {
			paint.rect(0, FLOOR_H, w, DADO_H, DADO);
			paint.rect(0, FLOOR_H + DADO_H, w, 2, BRASS_DARK);
			batch.setColor(SOOT_COLOUR.r, SOOT_COLOUR.g, SOOT_COLOUR.b, SOOT);
			batch.draw(assets.fadeDown, 0, top - SOOT_H, w, SOOT_H);
		} else {
			paint.rect(0, top - BEAM_H, w, BEAM_H, BEAM);
			paint.rect(0, FLOOR_H, w, BEAM_H, BEAM);
		}
		paint.rect(0, 0, w, FLOOR_H, FLOOR);
		batch.setColor(Color.WHITE);
		paint.centred(assets.lampShade, w / 2, top * LAMP_Y, w * LAMP_W, top * LAMP_H);
	}

	void drawGarland(Chapter c, float w, float top, float time) {
		dyeCloth(c);
		drawBunting(c, 0, w / 2 - SIGN_CLEAR, top, time);
		drawBunting(c, w / 2 + SIGN_CLEAR, w, top, time);
	}

	private void dyeCloth(Chapter c) {
		Color.rgb888ToColor(cloth, Cosmetic.of(c).sparkle);
		cloth.mul(CLOTH_SHADE, CLOTH_SHADE, CLOTH_SHADE, 1).a = 1;
	}

	void drawHangings(Chapter c, float w, float top, Rectangle[] doors, float time) {
		if (c.upscale()) {
			dyeCloth(c);
			drawRail(c, w, top, doors, time);
			drawSign(c, w / 2, top - RAIL_DROP, SQUARE_SWAY * MathUtils.sin(time * SIGN_SWAY_RATE));
		} else {
			drawGarland(c, w, top, time);
			drawSign(c, w / 2, top, CROOKED + LOOSE_SWAY * MathUtils.sin(time * SIGN_SWAY_RATE));
		}
	}

	private void drawBunting(Chapter c, float left, float right, float top, float time) {
		boolean rightSide = left > 0;
		stretch(left, right, top, rightSide);
		drawRope();
		int flags = Math.max(1, Math.round((right - left) / FLAG_STEP));
		for (int k = 0; k < flags; k++) {
			if (rightSide && k == LOST_FLAG) {
				continue;
			}
			drawFlag(c, k, flags, time);
		}
	}

	private void stretch(float left, float right, float top, boolean rightSide) {
		swagLeft = left;
		swagRight = right;
		swagY = top - STRING_DROP;
		swagSag = rightSide ? SAG_RIGHT : SAG_LEFT;
	}

	private void drawRope() {
		for (int k = 0; k < ROPE_STEPS; k++) {
			batch.setColor(ROPE_COLOUR);
			paint.line(swag((float) k / ROPE_STEPS, from), swag((k + 1f) / ROPE_STEPS, to), ROPE);
		}
	}

	private void drawFlag(Chapter c, int k, int flags, float time) {
		swag((float) k / flags, from);
		swag((k + 1f) / flags, to);
		at.set(from).add(to).scl(0.5f);
		float slope = MathUtils.atan2(to.y - from.y, to.x - from.x) * MathUtils.radDeg;
		float rot = slope + tilt(k) + FLAG_SWAY * MathUtils.sin(time * FLAG_SWAY_RATE + k);
		boolean ours = k % 2 == 0;
		batch.setColor(ours ? cloth : PLAIN_CLOTH);
		hang(assets.buntingFlag, at, FLAG, FLAG, rot);
		if (ours) {
			below(at, FLAG * FLAG_EMBLEM_AT, rot, emblemAt);
			centred(assets.emblem(c.emblem), emblemAt, FLAG_EMBLEM, rot, STITCHING);
		}
	}

	private static float tilt(int k) {
		return (k * 37 % 11 - 5) * 0.8f;
	}

	private Vector2 swag(float t, Vector2 out) {
		return out.set(MathUtils.lerp(swagLeft, swagRight, t), swagY - swagSag * MathUtils.sin(t * MathUtils.PI));
	}

	private void drawRail(Chapter c, float w, float top, Rectangle[] doors, float time) {
		float y = top - RAIL_DROP;
		paint.rect(RAIL_INSET, y - RAIL_H / 2, w - 2 * RAIL_INSET, RAIL_H, BRASS_DARK);
		paint.rect(RAIL_INSET, y + RAIL_H / 2 - 1, w - 2 * RAIL_INSET, 1, Palette.GOLD_LIGHT);
		paint.centred(assets.brassKnob, RAIL_INSET, y, KNOB);
		paint.centred(assets.brassKnob, w - RAIL_INSET, y, KNOB);
		int middle = doors.length / 2 - 1;
		for (int i = 0; i + 1 < doors.length; i++) {
			if (i != middle) {
				pennant(c, (doors[i].x + doors[i].width + doors[i + 1].x) / 2, y, time, i);
			}
		}
		endPennants(c, w, y, doors, time);
	}

	private void endPennants(Chapter c, float w, float y, Rectangle[] doors, float time) {
		float leftEnd = doors[0].x, rightEnd = w - doors[doors.length - 1].x - doors[doors.length - 1].width;
		if (leftEnd > PENNANT_W) {
			pennant(c, leftEnd / 2, y, time, -1);
		}
		if (rightEnd > PENNANT_W) {
			pennant(c, w - rightEnd / 2, y, time, doors.length);
		}
	}

	private void pennant(Chapter c, float x, float y, float time, int k) {
		float rot = PENNANT_SWAY * MathUtils.sin(time * PENNANT_SWAY_RATE + k);
		at.set(x, y);
		batch.setColor(cloth);
		hang(assets.pennant, at, PENNANT_W, PENNANT_H, rot);
		float trim = PENNANT_H * assets.pennantTrim.getHeight() / assets.pennant.getHeight();
		hang(assets.pennantTrim, at, PENNANT_W, trim, rot);
		below(at, PENNANT_H * PENNANT_EMBLEM_AT, rot, emblemAt);
		centred(assets.emblem(c.emblem), emblemAt, PENNANT_EMBLEM, rot, Color.WHITE);
	}

	private void drawSign(Chapter c, float x, float hangFrom, float rot) {
		boolean chains = c.upscale();
		float drop = SIGN_DROP - SIGN / 2;
		at.set(x, hangFrom - drop);
		below(at, SIGN / 2, rot, emblemAt);
		float glow = SIGN * SIGN_GLOW;
		paint.glowAt(emblemAt.x, emblemAt.y, glow, SIGN_LIGHT);
		for (int side = -1; side <= 1; side += 2) {
			attach.set(side * SIGN * ATTACH_X, SIGN * ATTACH_Y).rotateDeg(rot).add(emblemAt);
			anchor.set(x + side * ANCHOR * (chains ? CHAINS_CLOSER : 1), hangFrom);
			batch.setColor(chains ? Palette.GOLD : ROPE_COLOUR);
			paint.line(anchor, attach, chains ? CHAIN : ROPE);
		}
		centred(assets.medallion, emblemAt, SIGN, rot, Color.WHITE);
		centred(assets.emblem(c.emblem), emblemAt, SIGN * SIGN_EMBLEM, rot, Color.WHITE);
	}

	private static void below(Vector2 top, float distance, float rot, Vector2 out) {
		out.set(0, -distance).rotateDeg(rot).add(top);
	}

	private void hang(Texture t, Vector2 top, float width, float height, float rot) {
		paint.hanging(t, paint.box(top.x - width / 2, top.y - height, width, height), rot);
		batch.setColor(Color.WHITE);
	}

	private void centred(Texture t, Vector2 centre, float size, float rot, Color tint) {
		batch.setColor(tint);
		paint.turned(t, paint.box(centre.x - size / 2, centre.y - size / 2, size, size), rot);
		batch.setColor(Color.WHITE);
	}
}
