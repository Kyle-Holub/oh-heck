package ohheck.table;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * A finished hand: how your bid came out, large over the table, a label by each player in turn as their placard reacts, yours dropping into place beside your
 * placard, and the score card, each player's points flying off it to their placard, with the button to look through the tricks.
 */
final class HandResults {

	private static final Tween END_IN = Tween.over(0.3f, Ease.LINEAR), LABEL_IN = Tween.over(0.2f, Ease.LINEAR);
	private static final float REACT_FROM = 0.35f, REACT_EVERY = 0.22f;
	private static final float END_SCALE = 0.95f, LABEL_BIG = 2.6f, LABEL_SMALL = 1.9f, LABEL_BESIDE = 16, LABEL_SHADOW = 2;
	private static final float TRICKS_W = 104, TRICKS_H = 36, TRICKS_RISE = 12, TRICKS_INSET = 18, TAP_NOTE_GAP = 16;
	private static final String SUDDEN_DEATH = "Sudden death", TAP_NOTE = "Tap to continue", TRICKS = "Tricks";

	private final Painter paint;
	private final TableScene scene;
	private final OverlayTargets targets;
	private final TableLayout layout;
	private final GameEndPanels ending;
	private final ScoreCard scoreCard;
	private final List<ScoreCard.Row> rows = new ArrayList<ScoreCard.Row>();
	private final PointsFlight points;
	private final Vector2 from = new Vector2();
	private Match rowsOf;
	private int rowsHand = -1;

	HandResults(Painter paint, TableScene scene, OverlayTargets targets, GameEndPanels ending) {
		this.paint = paint;
		this.scene = scene;
		this.targets = targets;
		this.layout = scene.layout();
		this.ending = ending;
		this.scoreCard = new ScoreCard(paint);
		this.points = new PointsFlight(paint, layout);
	}

	void drawEnd(float t) {
		float a = END_IN.progress(t);
		paint.art.art(scene.match().madeBid(Seating.YOU) ? paint.assets.bidTricksText : paint.assets.setText, layout.centreX(),
				layout.centreY(), END_SCALE, a);
		for (int seat = Seating.YOU + 1; seat < scene.match().players(); seat++) {
			drawTheirLabel(seat, LABEL_IN.progress(t - reactsAt(seat)));
		}
	}

	static float reactsAt(int seat) {
		return REACT_FROM + (seat - 1) * REACT_EVERY;
	}

	void drawLabels(float drop) {
		if (drop > 0) {
			drawYourLabel(drop, MathUtils.clamp(drop * 3f, 0, 1));
		}
		for (int seat = Seating.YOU + 1; seat < scene.match().players(); seat++) {
			drawTheirLabel(seat, 1f);
		}
	}

	private void drawYourLabel(float drop, float alpha) {
		boolean made = scene.match().madeBid(Seating.YOU);
		String label = Wording.handResult(made);
		float p = Ease.OUT.apply(drop);
		paint.glyphs.setText(paint.serif(LABEL_BIG), label);
		float fromX = layout.w / 2 - paint.glyphs.width / 2, fromY = layout.centreY() + paint.glyphs.height / 2;
		paint.glyphs.setText(paint.serif(LABEL_SMALL), label);
		float toX = layout.panelX(Seating.YOU) + TableLayout.PANEL_W + LABEL_BESIDE;
		float toY = layout.panelTop(Seating.YOU) - TableLayout.PANEL_H / 2 + paint.glyphs.height / 2;
		BitmapFont f = paint.serif(MathUtils.lerp(LABEL_BIG, LABEL_SMALL, p));
		drawLabel(f, made, MathUtils.lerp(fromX, toX, p), MathUtils.lerp(fromY, toY, p), alpha);
	}

	private void drawTheirLabel(int seat, float alpha) {
		boolean made = scene.match().madeBid(seat);
		BitmapFont f = paint.serif(LABEL_SMALL);
		paint.glyphs.setText(f, Wording.handResult(made));
		Vector2 fan = layout.fanOrigin(seat);
		float x = layout.spot(seat) == TableLayout.RIGHT ? fan.x - paint.glyphs.width : fan.x;
		drawLabel(f, made, x, fan.y + TableLayout.backH() / 2 + paint.glyphs.height / 2, alpha);
	}

	private void drawLabel(BitmapFont f, boolean made, float x, float y, float alpha) {
		String label = Wording.handResult(made);
		Color c = made ? Palette.GOLD : Palette.RED;
		f.setColor(0f, 0f, 0f, 0.8f * alpha);
		f.draw(paint.batch, label, x + LABEL_SHADOW, y - LABEL_SHADOW);
		f.setColor(c.r, c.g, c.b, alpha);
		f.draw(paint.batch, label, x, y);
	}

	void drawScores(float t) {
		String title = scene.match().suddenDeath() ? SUDDEN_DEATH : Wording.handResults(scene.match().handIndex() + 1);
		float py = scoreCard.draw(layout.w / 2, layout.centreY(), title, rows(), t);
		float right = layout.w / 2 + ScoreCard.W / 2 - TRICKS_INSET;
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.TRICKS), right - TRICKS_W / 2, py + TRICKS_RISE, TRICKS_W, TRICKS_H), TRICKS, paint.assets.buttonAlt);
		BitmapFont s = paint.ui(1f, Palette.GOLD);
		Rectangle win = targets.button(OverlayTargets.Button.FORCE_WIN);
		Rectangle leftmost = win.width > 0 ? win : targets.button(OverlayTargets.Button.MENU);
		paint.glyphs.setText(s, TAP_NOTE);
		paint.text(s, TAP_NOTE, leftmost.x - TAP_NOTE_GAP, leftmost.y + (leftmost.height + paint.glyphs.height) / 2, false);
		for (int i = 0; i < rows.size(); i++) {
			ScoreCard.Row r = rows.get(i);
			points.draw(r.seat(), r.points(), scoreCard.pointsSpot(layout.w / 2, layout.centreY(), i, from), t);
		}
	}

	private List<ScoreCard.Row> rows() {
		Match match = scene.match();
		if (rowsOf != match || rowsHand != match.handIndex()) {
			rowsOf = match;
			rowsHand = match.handIndex();
			rows.clear();
			for (int seat : ending.ranked()) {
				rows.add(new ScoreCard.Row(seat, match.placeOf(seat), scene.cast().name(seat), match.madeBid(seat), match.bid(seat),
						match.tricksWon(seat), match.lastHandPoints(seat), match.doubledLastHand(seat), match.paidForBagsLastHand(seat), match.score(seat)));
			}
		}
		return rows;
	}
}
