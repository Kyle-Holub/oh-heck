package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.rules.RuleSet;
import ohheck.table.CardSprite.Pose;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* The hand tally and the bid tracker. */
public final class Counters {

	public static final float TALLY_H = 36f, TALLY_W = 6f, TALLY_STEP = 12f;
	private static final float TALLY_GATE_GAP = 16, TALLY_GLOW = 6;
	private static final float[] TALLY_LEAN = { 3f, -2f, 4f, -1f, 0f, 2f, -3f, 1f };
	public static final float TRACKER_GAP = 4, TRACKER_MAX_W = 21, TRACKER_BELOW_TALLY = 10;

	private final Painter paint;
	private final TextureRegion stroke;
	private final Color ink = new Color();
	private final Pose pose = new Pose();
	private float left, top;

	public Counters(Painter paint) {
		this.paint = paint;
		this.stroke = new TextureRegion(paint.assets.stroke);
	}

	public Counters at(float left, float top) {
		this.left = left;
		this.top = top;
		return this;
	}

	public void tally(int marks, int done, float pulse, float alarm, Rectangle bounds) {
		Color ink = this.ink.set(Palette.GOLD).lerp(Palette.RED, alarm);
		float right = left;
		for (int i = 0; i < marks; i++) {
			int gate = i / 5, k = i % 5;
			float gateX = left + gate * (4 * TALLY_STEP + TALLY_GATE_GAP);
			float cx, cy = top - TALLY_H / 2, len = TALLY_H, rot;
			if (k == 4) {
				cx = gateX + 1.5f * TALLY_STEP;
				len = 4 * TALLY_STEP + 8;
				rot = -52;
			} else {
				cx = gateX + k * TALLY_STEP;
				rot = TALLY_LEAN[i % TALLY_LEAN.length];
			}
			right = Math.max(right, cx + TALLY_W);
			if (i == done) {
				mark(stroke(cx, cy, TALLY_W + TALLY_GLOW, len + TALLY_GLOW, rot), Palette.GOLD_LIGHT, 0.18f + 0.22f * pulse);
				mark(stroke(cx, cy, TALLY_W, len, rot), Palette.GOLD_LIGHT, 1f);
			} else if (i < done) {
				mark(stroke(cx, cy, TALLY_W, len, rot), ink, 1f);
			} else {
				mark(stroke(cx, cy, TALLY_W, len, rot), Palette.MUTED, 0.28f);
			}
		}
		bounds.set(left - TALLY_W, top - TALLY_H, right - left + TALLY_W, TALLY_H);
	}

	private Pose stroke(float cx, float cy, float w, float h, float rot) {
		return pose.at(cx - w / 2, cy - h / 2, w, h).turn(rot, 0, 0);
	}

	public float tracker(float avail, int n, int total, Rectangle bounds) {
		int filled = Math.min(total, n), count = Math.max(total, n);
		int rows = n > RuleSet.USUAL_CARDS ? 2 : 1, perRow = (count + rows - 1) / rows;
		float iw = Math.min(TRACKER_MAX_W, avail / perRow - TRACKER_GAP), ih = iw * 18f / 14f;
		for (int i = 0; i < count; i++) {
			Texture t = trackerMark(i, filled, n);
			paint.batch.draw(t, left + (i % perRow) * (iw + TRACKER_GAP), top - ih - (i / perRow) * (ih + TRACKER_GAP), iw, ih);
		}
		float height = rows * ih + (rows - 1) * TRACKER_GAP;
		bounds.set(left, top - height, Math.min(count, perRow) * (iw + TRACKER_GAP) - TRACKER_GAP, height);
		return height;
	}

	private void mark(Pose p, Color c, float alpha) {
		paint.batch.setColor(c.r, c.g, c.b, alpha);
		paint.batch.draw(stroke, p.x, p.y, p.w / 2, p.h / 2, p.w, p.h, 1f, 1f, p.rot);
		paint.batch.setColor(Color.WHITE);
	}

	public static float pulse(float time) {
		return 0.5f + 0.5f * MathUtils.sin(time * 3f);
	}

	private Texture trackerMark(int i, int filled, int bid) {
		if (i < filled) {
			return paint.assets.bidTaken;
		}
		return i < bid ? paint.assets.bidOpen : paint.assets.bidOver;
	}
}
