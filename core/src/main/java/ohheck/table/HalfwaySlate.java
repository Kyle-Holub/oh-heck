package ohheck.table;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The halfway bell, between the biggest hand of a game that goes up and down and the first smaller one: a brass bell
 * swings in and rings, the innkeeper's slate drops over the table and the standings are chalked up a name at a time,
 * the leader crowned and the last given a tankard, then a fresh deck is unwrapped for the way down and the slate lifts
 * away. A tap skips it.
 */
final class HalfwaySlate {

	static final float LENGTH = 6.4f, ROWS_FROM = 1.5f, ROW_EVERY = 0.55f;
	private static final float ROOM_DIM = 0.45f;
	private static final float SLATE_W = 440, SLATE_H = 300, TITLE_DROP = 30, TITLE_TEXT = 1.5f;
	private static final float ROW_WRITE = 0.45f, ROW_H = 40, ROWS_DROP = 78, NAMES_X = 70, SCORES_INSET = 50,
			CHALK_SPILL = 4, ROW_SINK = 8, ROW_TEXT = 1.35f;
	private static final float MARK = 30, MARKS_X = 30, CROWN_H = MARK * 0.75f, CROWN_DROP = 26, TANKARD_DROP = 30;
	private static final float BELL_W = 120, BELL_H = 128, BELL_HANGS = 40, BELL_LEAVES = 60, SWING = 22f, SWING_RATE = 9f,
			SWING_DIES = 1.6f, BELL_GLOW = 0.5f;
	private static final float DECK_SCALE = 0.85f, DECK_BESIDE = 70, DECK_RAISED = 40, DECK_SLIDE = 60, BAND_OF_DECK = 0.34f,
			BAND_OVERHANG = 2, WRAPPER_PARTS = 50;
	private static final Tween BELL_IN = Tween.over(0.45f, Ease.OUT), BELL_OUT = Tween.over(0.4f, Ease.IN).after(1.3f),
			SLATE_IN = Tween.over(0.5f, Ease.OUT).after(0.8f), SLATE_OUT = Tween.over(0.45f, Ease.IN).after(LENGTH - 0.45f),
			MARKS_IN = Tween.over(0.35f, Ease.OUT), DECK_IN = Tween.over(0.45f, Ease.OUT).after(4.3f),
			UNWRAP = Tween.over(0.5f, Ease.OUT).after(4.9f);
	private static final Color CHALK = new Color(0.93f, 0.93f, 0.9f, 1f), PAPER = new Color(0.86f, 0.8f, 0.66f, 1f);
	static final String TITLE = "Halfway";

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final CardArt art;
	private final TableScene scene;
	private final TableLayout layout;
	private final Rectangle writing = new Rectangle();
	private float slateX;

	HalfwaySlate(Painter paint, CardArt art, TableScene scene, TableLayout layout) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.art = art;
		this.scene = scene;
		this.layout = layout;
	}

	static int rows(Match m) {
		return m.players();
	}

	static float marksAt(Match m) {
		return ROWS_FROM + rows(m) * ROW_EVERY;
	}

	void draw(Match m, List<Integer> ranked, float t) {
		float w = layout.w, h = layout.h;
		paint.shade(w, h, Color.BLACK, ROOM_DIM * Math.min(SLATE_IN.progress(t), 1 - SLATE_OUT.progress(t)));
		drawSlate(m, ranked, t, w / 2, layout.centreY());
		drawDeck(t, w / 2 + SLATE_W / 2 + DECK_BESIDE, layout.centreY() - SLATE_H / 2 + DECK_RAISED);
		drawBell(t, w / 2, h);
	}

	private void drawBell(float t, float cx, float h) {
		float in = BELL_IN.progress(t), out = BELL_OUT.progress(t);
		if (in <= 0 || out >= 1) {
			return;
		}
		float top = h + BELL_H - (BELL_H + BELL_HANGS) * in + (BELL_H + BELL_LEAVES) * out;
		float swing = SWING * MathUtils.sin(t * SWING_RATE) * (float) Math.exp(-t * SWING_DIES);
		paint.glow(cx - BELL_W * 1.5f, top - BELL_H * 1.4f, BELL_W * 3, BELL_H * 2, paint.faded(Palette.LAMP, BELL_GLOW * in * (1 - out)));
		paint.hanging(assets.bell, paint.box(cx - BELL_W / 2, top - BELL_H, BELL_W, BELL_H), swing);
	}

	private void drawSlate(Match m, List<Integer> ranked, float t, float cx, float cy) {
		float in = SLATE_IN.progress(t), out = SLATE_OUT.progress(t);
		if (in <= 0 || out >= 1) {
			return;
		}
		float y = cy - SLATE_H / 2 + (1 - in) * offScreen() + out * offScreen();
		slateX = cx - SLATE_W / 2;
		batch.draw(assets.slate, slateX, y, SLATE_W, SLATE_H);
		BitmapFont title = paint.serif(TITLE_TEXT, CHALK);
		paint.centred(title, TITLE, cx, y + SLATE_H - TITLE_DROP);
		float rowsTop = y + SLATE_H - ROWS_DROP;
		drawRows(m, ranked, t, rowsTop);
		drawMarks(MARKS_IN.progress(t - marksAt(m)), rowsTop, ranked.size());
	}

	private void drawRows(Match m, List<Integer> ranked, float t, float rowsTop) {
		for (int i = 0; i < ranked.size(); i++) {
			float start = ROWS_FROM + i * ROW_EVERY, written = MathUtils.clamp((t - start) / ROW_WRITE, 0, 1);
			if (written > 0) {
				writeRow(m, ranked.get(i), rowsTop - i * ROW_H, written);
			}
		}
	}

	private void writeRow(Match m, int seat, float rowY, float written) {
		float left = slateX + NAMES_X, right = slateX + SLATE_W - SCORES_INSET;
		writing.set(left - CHALK_SPILL, rowY - ROW_H + ROW_SINK, (right - left + 2 * CHALK_SPILL) * written, ROW_H);
		if (paint.clipTo(writing)) {
			BitmapFont f = paint.serif(ROW_TEXT, CHALK);
			f.draw(batch, scene.cast().name(seat), left, rowY);
			paint.text(f, Numbers.text(Math.round(m.score(seat) * written)), right, rowY, false);
			paint.unclip();
		}
	}

	private void drawMarks(float shown, float rowsTop, int rows) {
		if (shown > 0) {
			batch.setColor(1, 1, 1, shown);
			float markX = slateX + MARKS_X;
			batch.draw(assets.chalkCrown, markX, rowsTop - CROWN_DROP, MARK, CROWN_H);
			batch.draw(assets.chalkTankard, markX, rowsTop - (rows - 1) * ROW_H - TANKARD_DROP, MARK, MARK);
			batch.setColor(Color.WHITE);
		}
	}

	private void drawDeck(float t, float cx, float cy) {
		float in = DECK_IN.progress(t), out = SLATE_OUT.progress(t);
		if (in <= 0 || out >= 1) {
			return;
		}
		float cw = Assets.CARD_W * DECK_SCALE, ch = Assets.CARD_H * DECK_SCALE, y = cy - (1 - in) * DECK_SLIDE + out * offScreen();
		art.sized(cw, ch).stack(cx, y, Card.COUNT, 0);
		float open = UNWRAP.progress(t), band = ch * BAND_OF_DECK;
		if (open < 1) {
			paint.rect(cx - cw / 2 - BAND_OVERHANG - open * WRAPPER_PARTS, y - band / 2, cw / 2 + BAND_OVERHANG, band, paint.faded(PAPER, 1 - open));
			paint.rect(cx + open * WRAPPER_PARTS, y - band / 2, cw / 2 + BAND_OVERHANG, band, paint.faded(PAPER, 1 - open));
		}
	}

	private float offScreen() {
		return layout.h / 2 + SLATE_H;
	}
}
