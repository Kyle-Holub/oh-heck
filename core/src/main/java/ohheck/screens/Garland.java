package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.ui.Assets;
import ohheck.ui.Painter;

/*
 * A rundown tavern's bunting: a string of flags sagging from either side to the middle of the ceiling, every other one
 * in the chapter's colour and one lost, all swaying a little.
 */
final class Garland {

	private static final float CLEAR = 42, CLOTH_SHADE = 0.55f, FLAG = 22, FLAG_STEP = 52, SAG_LEFT = 34, SAG_RIGHT = 26, STRING_DROP = 4, FLAG_SWAY = 3,
			FLAG_SWAY_RATE = 1.7f, FLAG_EMBLEM = 9, FLAG_EMBLEM_AT = 0.38f, ROPE = 1.5f;
	private static final int ROPE_STEPS = 12, LOST_FLAG = 5;
	private static final Color PLAIN_CLOTH = new Color(0.36f, 0.26f, 0.16f, 1), ROPE_COLOUR = new Color(0.47f, 0.36f, 0.22f, 1),
			STITCHING = new Color(0.88f, 0.78f, 0.59f, 1);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Color cloth = new Color();
	private final Vector2 at = new Vector2(), emblemAt = new Vector2();
	private final Vector2 from = new Vector2(), to = new Vector2();
	private float swagLeft, swagRight, swagY, swagSag;

	Garland(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
	}

	void draw(Chapter c, float w, float top, float time) {
		dyeCloth(c);
		drawBunting(c, 0, w / 2 - CLEAR, top, time);
		drawBunting(c, w / 2 + CLEAR, w, top, time);
	}

	private void dyeCloth(Chapter c) {
		Color.rgb888ToColor(cloth, Cosmetic.of(c).sparkle);
		cloth.mul(CLOTH_SHADE, CLOTH_SHADE, CLOTH_SHADE, 1).a = 1;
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
