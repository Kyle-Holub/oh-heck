package ohheck.table;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.Match;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A campaign table's challenge, popped up out of its button above Menu for a few seconds: the goal, and the count so
 * far or that it is met. Tapping the button or the note again while it shows sends it away early, as opening the
 * stopwatch does, and opening it sends the stopwatch away, since the two would overlap. It opens by itself, more briefly, when the challenge is met.
 */
final class ChallengePopup {

	private static final float SHOWN = 4.25f, ANNOUNCED = 2.75f, DROP_TIME = 0.25f;
	private static final float PAD = 14, LINE_GAP = 8, LIFT = 8, RISE = 16, GOAL = 1.0f, COUNT = 0.9f;
	private static final Tween POP = Tween.over(0.25f, Ease.OUT), DROP = Tween.over(DROP_TIME, Ease.IN);

	private final Painter paint;
	private final Rectangle note = new Rectangle();
	private float shownFor = SHOWN, lasts = SHOWN;

	ChallengePopup(Painter paint) {
		this.paint = paint;
	}

	void press() {
		if (showing()) {
			hide();
		} else {
			open(SHOWN);
		}
	}

	void announce() {
		open(ANNOUNCED);
	}

	private void open(float length) {
		shownFor = 0;
		lasts = length;
	}

	void hide() {
		shownFor = Math.max(shownFor, lasts - DROP_TIME);
	}

	boolean tap(float x, float y, Rectangle button) {
		if (button.contains(x, y) || showing() && note.contains(x, y)) {
			press();
			return true;
		}
		return false;
	}

	boolean showing() {
		return shownFor < lasts;
	}

	String tag() {
		return showing() ? "challenge:" : "";
	}

	void update(float step) {
		shownFor += step;
	}

	void draw(ChallengeView c, Match m, Rectangle button, float screenW) {
		if (!showing() || c == null) {
			return;
		}
		float out = POP.progress(shownFor) * (1 - DROP.progress(shownFor - lasts + DROP_TIME));
		String goal = c.challenge.goal(c.chapter), count = c.progress(m);
		BitmapFont goalFont = paint.ui(GOAL, Palette.CREAM, out), countFont = paint.ui(COUNT, c.met(m) ? Palette.GOLD_LIGHT : Palette.GOLD, out);
		float goalW = width(goalFont, goal), goalH = paint.glyphs.height, countW = width(countFont, count), countH = paint.glyphs.height;
		float w = Math.max(goalW, countW) + 2 * PAD, h = goalH + countH + LINE_GAP + 2 * PAD;
		float x = Math.min(button.x + button.width - w, screenW - TableLayout.EDGE - w);
		note.set(x, button.y + button.height + LIFT - (1 - out) * RISE, w, h);
		paint.fade(out);
		paint.frame(paint.assets.panel, note.x, note.y, note.width, note.height);
		paint.fade(1f);
		goalFont.draw(paint.batch, goal, note.x + PAD, note.y + note.height - PAD);
		countFont.draw(paint.batch, count, note.x + PAD, note.y + PAD + countH);
	}

	private float width(BitmapFont f, String s) {
		paint.glyphs.setText(f, s);
		return paint.glyphs.width;
	}
}
