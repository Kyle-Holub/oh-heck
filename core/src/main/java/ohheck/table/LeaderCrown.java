package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.Match;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The small crown beside the leader's score, from the first hand scored. When the lead changes it flies across to the new leader as
 * the score card's rows swap. Tied leaders each wear one, and a trick shot, a single hand, has none.
 */
final class LeaderCrown {

	static final Tween FLY = Tween.over(0.7f, Ease.SMOOTH).after(ScoreCard.SWAP_FROM);
	private static final Tween FLASH = Tween.over(0.5f, Ease.LINEAR).after(FLY.end());
	private static final float W = 27, H = 18.5f, TILT = 8, SPIN = -30, GROW = 0.7f, SWERVE = 110, FALL = 30;
	private static final float SCORE_GAP = 5, DROP = 19, GLOW_W = 100, GLOW_H = 76, GLOW = 0.5f;
	private static final int NOBODY = -1;

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;
	private final Vector2 spot = new Vector2();
	private final Rectangle area = new Rectangle();

	LeaderCrown(Painter paint, TableScene scene) {
		this.paint = paint;
		this.scene = scene;
		this.layout = scene.layout();
	}

	static boolean leads(Match m, int seat, boolean beforeLastHand) {
		if (m.handsScored() <= (beforeLastHand ? 1 : 0)) {
			return false;
		}
		int mine = score(m, seat, beforeLastHand);
		for (int other = 0; other < m.players(); other++) {
			if (score(m, other, beforeLastHand) > mine) {
				return false;
			}
		}
		return true;
	}

	private static int score(Match m, int seat, boolean beforeLastHand) {
		return m.score(seat) - (beforeLastHand ? m.lastHandPoints(seat) : 0);
	}

	private static int firstLeaderBefore(Match m) {
		for (int seat = 0; seat < m.players(); seat++) {
			if (leads(m, seat, true)) {
				return seat;
			}
		}
		return NOBODY;
	}

	static boolean moves(Match m) {
		for (int seat = 0; seat < m.players(); seat++) {
			if (leads(m, seat, false) && !leads(m, seat, true)) {
				return true;
			}
		}
		return false;
	}

	void drawResting() {
		Match m = scene.match();
		if (scene.shot() != null) {
			return;
		}
		boolean before = TableDrawing.scorePending(scene.flow()) || scene.state() == TableState.RESULTS && scene.stateTime() < FLY.start();
		boolean flying = flying();
		for (int seat = 0; seat < m.players(); seat++) {
			if (leads(m, seat, before) && (!flying || leads(m, seat, true))) {
				home(seat, spot);
				drawAt(spot.x, spot.y, 0);
			}
		}
	}

	private boolean flying() {
		return scene.state() == TableState.RESULTS && FLY.active(scene.stateTime());
	}

	void drawFlying() {
		if (scene.state() != TableState.RESULTS || scene.reviewing() != OverlayTargets.REVIEW_CLOSED) {
			return;
		}
		Match m = scene.match();
		int from = firstLeaderBefore(m);
		for (int seat = 0; seat < m.players(); seat++) {
			if (leads(m, seat, false) && !leads(m, seat, true)) {
				fly(from, seat, scene.stateTime());
			}
		}
	}

	private void fly(int from, int to, float t) {
		home(to, spot);
		float x = spot.x, y = spot.y;
		if (FLASH.active(t)) {
			paint.glowAt(x, y, GLOW_W, GLOW_H, paint.faded(Palette.GOLD_LIGHT, GLOW * (1 - FLASH.progress(t))));
		}
		if (!FLY.active(t)) {
			return;
		}
		float p = FLY.progress(t), bump = MathUtils.sin(p * MathUtils.PI);
		if (from == NOBODY) {
			paint.batch.setColor(1, 1, 1, p);
			drawAt(x, y + FALL * (1 - p), 0);
			paint.batch.setColor(Color.WHITE);
			return;
		}
		home(from, spot);
		drawAt(MathUtils.lerp(spot.x, x, p) + bump * SWERVE, MathUtils.lerp(spot.y, y, p), bump);
	}

	private void home(int seat, Vector2 out) {
		paint.glyphs.setText(paint.ui(PlayerPanel.NAME_TEXT), Numbers.text(TableDrawing.scoreShown(scene.flow(), scene.match(), seat)));
		float right = layout.panelX(seat) + TableLayout.PANEL_W - PlayerPanel.INSET;
		out.set(right - paint.glyphs.width - SCORE_GAP - W / 2, layout.panelTop(seat) - DROP);
	}

	private void drawAt(float x, float y, float bump) {
		float w = W * (1 + GROW * bump), h = H * (1 + GROW * bump);
		paint.turned(paint.assets.duelCrown, area.set(x - w / 2, y - h / 2, w, h), TILT + SPIN * bump);
	}
}
