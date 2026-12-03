package ohheck.table;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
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
	private static final float ROW_WRITE = 0.45f, SLATE_W = 440, SLATE_H = 300, BELL_W = 120, BELL_H = 128, ROW_H = 40,
			MARK = 30, DECK_SCALE = 0.85f, SWING = 22f;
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
	private final Color tint = new Color();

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
		paint.rect(0, 0, w, h, tint.set(0, 0, 0, 0.45f * Math.min(SLATE_IN.progress(t), 1 - SLATE_OUT.progress(t))));
		drawSlate(m, ranked, t, w / 2, layout.centreY());
		drawDeck(t, w / 2 + SLATE_W / 2 + 70, layout.centreY() - SLATE_H / 2 + 40);
		drawBell(t, w / 2, h);
	}

	private void drawBell(float t, float cx, float h) {
		float in = BELL_IN.progress(t), out = BELL_OUT.progress(t);
		if (in <= 0 || out >= 1) {
			return;
		}
		float top = h + BELL_H - (BELL_H + 40) * in + (BELL_H + 60) * out;
		float swing = SWING * MathUtils.sin(t * 9f) * (float) Math.exp(-t * 1.6f);
		paint.glow(cx - BELL_W * 1.5f, top - BELL_H * 1.4f, BELL_W * 3, BELL_H * 2, Palette.LAMP, 0.5f * in * (1 - out));
		batch.draw(assets.bell, cx - BELL_W / 2, top - BELL_H, BELL_W / 2, BELL_H, BELL_W, BELL_H, 1, 1, swing, 0, 0,
				assets.bell.getWidth(), assets.bell.getHeight(), false, false);
	}

	private void drawSlate(Match m, List<Integer> ranked, float t, float cx, float cy) {
		float in = SLATE_IN.progress(t), out = SLATE_OUT.progress(t);
		if (in <= 0 || out >= 1) {
			return;
		}
		float y = cy - SLATE_H / 2 + (1 - in) * (layout.h / 2 + SLATE_H) + out * (layout.h / 2 + SLATE_H), x = cx - SLATE_W / 2;
		batch.draw(assets.slate, x, y, SLATE_W, SLATE_H);
		BitmapFont title = paint.serif(1.5f, CHALK);
		paint.centred(title, TITLE, cx, y + SLATE_H - 30);
		float rowsTop = y + SLATE_H - 78;
		for (int i = 0; i < ranked.size(); i++) {
			float start = ROWS_FROM + i * ROW_EVERY, p = MathUtils.clamp((t - start) / ROW_WRITE, 0, 1);
			if (p <= 0) {
				continue;
			}
			int seat = ranked.get(i);
			float rowY = rowsTop - i * ROW_H, left = x + 70, right = x + SLATE_W - 50;
			writing.set(left - 4, rowY - ROW_H + 8, (right - left + 8) * p, ROW_H);
			if (paint.clipTo(writing)) {
				BitmapFont f = paint.serif(1.35f, CHALK);
				f.draw(batch, scene.cast().name(seat), left, rowY);
				paint.text(f, Numbers.text(Math.round(m.score(seat) * p)), right, rowY, false);
				paint.unclip();
			}
		}
		float marks = MARKS_IN.progress(t - marksAt(m));
		if (marks > 0) {
			batch.setColor(1, 1, 1, marks);
			float markX = x + 30;
			batch.draw(assets.chalkCrown, markX, rowsTop - 26, MARK, MARK * 0.75f);
			batch.draw(assets.chalkTankard, markX, rowsTop - (ranked.size() - 1) * ROW_H - 30, MARK, MARK);
			batch.setColor(Color.WHITE);
		}
	}

	private void drawDeck(float t, float cx, float cy) {
		float in = DECK_IN.progress(t), out = SLATE_OUT.progress(t);
		if (in <= 0 || out >= 1) {
			return;
		}
		float cw = Assets.CARD_W * DECK_SCALE, ch = Assets.CARD_H * DECK_SCALE, y = cy - (1 - in) * 60 + out * (layout.h / 2 + SLATE_H);
		art.stack(cx, y, 52, cw, ch, 0);
		float open = UNWRAP.progress(t), band = ch * 0.34f;
		if (open < 1) {
			paint.rect(cx - cw / 2 - 2 - open * 50, y - band / 2, cw / 2 + 2, band, tint.set(PAPER).mul(1, 1, 1, 1 - open));
			paint.rect(cx + open * 50, y - band / 2, cw / 2 + 2, band, tint.set(PAPER).mul(1, 1, 1, 1 - open));
		}
	}
}
