package ohheck.table;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.players.Seating;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * The end-of-hand score card: a row per player with their bid, tricks, points and total, best first, the points
 * marked when momentum doubled them or bags cost them. As it appears the rows stand in the order they had before
 * the hand, the totals count up by the hand's points, then any player who overtook another hops past them into
 * their new place.
 */
final class ScoreCard {

	static final float W = 540, H = 262;
	private static final float ROW = 26, TITLE_DROP = 14, HEAD_DROP = 52, NUMERAL_H = 26, NUMERAL_X = 8, NUMERAL_Y = 8;
	private static final float[] COLS = { 22, 62, 255, 315, 380, 465 };
	private static final String[] HEAD = { "", "Player", "Bid", "Won", "Points", "Total" };
	private static final String SET = "  (set)", DOUBLED = "x2", BAGS = "bags";
	private static final float NOTE_GAP = 6, ROW_INSET = 12, ROW_ABOVE = 5, POINTS_X = 18;
	static final float COUNT_FROM = 0.6f, COUNT_LEN = 0.9f;
	static final float SWAP_FROM = 1.8f;
	private static final float HOP = 10;
	private static final Tween COUNT = Tween.over(COUNT_LEN, Ease.SMOOTH).after(COUNT_FROM), SWAP = Tween.over(0.4f, Ease.SMOOTH).after(SWAP_FROM);
	private final int[] before = new int[Seating.SEATS];

	record Row(int seat, int place, String name, boolean made, int bid, int won, int points, boolean doubled, boolean paidBags, int total) {

		int before() {
			return total - points;
		}
	}

	private final Painter paint;

	ScoreCard(Painter paint) {
		this.paint = paint;
	}

	float draw(float cx, float cy, String title, List<Row> rows, float t) {
		float px = cx - W / 2, py = cy - H / 2;
		paint.frame(paint.assets.panel, px, py, W, H);
		paint.text(paint.ui(1.3f, Palette.CREAM), title, cx, py + H - TITLE_DROP, true);
		BitmapFont f = paint.ui(1.1f);
		float y = py + H - HEAD_DROP;
		f.setColor(Palette.MUTED);
		for (int c = 0; c < COLS.length; c++) {
			f.draw(paint.batch, HEAD[c], px + COLS[c], y);
		}
		float count = COUNT.progress(t);
		float swap = SWAP.progress(t);
		for (int i = 0; i < rows.size(); i++) {
			before[i] = placeBefore(rows, i);
		}
		for (int i = 0; i < rows.size(); i++) {
			Row r = rows.get(i);
			float at = MathUtils.lerp(before[i], i, swap), hop = before[i] != i ? MathUtils.sin(swap * MathUtils.PI) * HOP : 0;
			float ry = y - ROW * (at + 1) + hop;
			f.setColor(Palette.MUTED);
			f.draw(paint.batch, swap >= 1 ? Wording.ordinal(r.place) : Wording.ordinal(before[i] + 1), px + COLS[0], ry);
			drawRow(f, r, px, ry, Math.round(r.before() + r.points * count));
		}
		return py;
	}

	private static int placeBefore(List<Row> rows, int row) {
		int mine = rows.get(row).before(), place = 0;
		for (int other = 0; other < rows.size(); other++) {
			int theirs = rows.get(other).before();
			place += theirs > mine || theirs == mine && other < row ? 1 : 0;
		}
		return place;
	}

	Vector2 pointsSpot(float cx, float cy, int row, Vector2 out) {
		return out.set(cx - W / 2 + COLS[4] + POINTS_X, cy + H / 2 - HEAD_DROP - ROW * (before[row] + 1) - NUMERAL_Y);
	}

	static Rectangle rowArea(float cx, float cy, int row, Rectangle out) {
		float px = cx - W / 2, top = cy + H / 2 - HEAD_DROP - ROW * (row + 1) + ROW_ABOVE;
		return out.set(px + ROW_INSET, top - ROW, W - 2 * ROW_INSET, ROW);
	}

	private void drawRow(BitmapFont t, Row r, float px, float y, int total) {
		t.setColor(r.made ? Palette.CREAM : Palette.RED);
		t.draw(paint.batch, r.made ? r.name : r.name + SET, px + COLS[1], y);
		paint.numeral(r.bid, px + COLS[2] + NUMERAL_X, y - NUMERAL_Y, NUMERAL_H, Color.WHITE);
		t.draw(paint.batch, Numbers.text(r.won), px + COLS[3], y);
		t.draw(paint.batch, Numbers.signed(r.points), px + COLS[4], y);
		paint.glyphs.setText(t, Numbers.signed(r.points));
		float after = px + COLS[4] + paint.glyphs.width + NOTE_GAP;
		if (r.doubled) {
			after = note(t, DOUBLED, Palette.GOLD_LIGHT, after, y);
		}
		if (r.paidBags) {
			note(t, BAGS, Palette.RED, after, y);
		}
		t.setColor(r.place == 1 ? Palette.GOLD : Palette.CREAM);
		t.draw(paint.batch, Numbers.text(total), px + COLS[5], y);
	}

	private float note(BitmapFont t, String text, Color c, float x, float y) {
		t.setColor(c);
		t.draw(paint.batch, text, x, y);
		paint.glyphs.setText(t, text);
		return x + paint.glyphs.width + NOTE_GAP;
	}
}
