package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* A hand's points on their way home: each player's lift off the score card and fly to their placard, whose score rolls up as they land. */
final class PointsFlight {

	private static final float STAGGER = 0.12f, ARC = 46, TEXT = 1.5f, TEXT_RISE = 9, HALO_W = 96, HALO_H = 60, HALO = 0.5f, FLASH = 0.7f;
	private static final float SCORE_INSET = 24, SCORE_DROP = 20;
	private static final Tween FLY = Tween.over(0.65f, Ease.SMOOTH).after(0.35f), ROLL = Tween.over(0.4f, Ease.SMOOTH).after(FLY.end()),
			FADE = Tween.over(0.5f, Ease.LINEAR).after(FLY.end());

	private final Painter paint;
	private final TableLayout layout;

	PointsFlight(Painter paint, TableLayout layout) {
		this.paint = paint;
		this.layout = layout;
	}

	static float landsAt(int seat) {
		return FLY.end() + seat * STAGGER;
	}

	static int shown(int score, int points, int seat, float t) {
		return score - Math.round(points * (1 - ROLL.progress(t - seat * STAGGER)));
	}

	void draw(int seat, int points, Vector2 from, float t) {
		float since = t - seat * STAGGER;
		if (points == 0 || since <= FLY.start() || FADE.done(since)) {
			return;
		}
		Color c = points < 0 ? Palette.RED : Palette.GOLD_LIGHT;
		float homeX = layout.panelX(seat) + TableLayout.PANEL_W - SCORE_INSET, homeY = layout.panelTop(seat) - SCORE_DROP;
		if (FLY.done(since)) {
			paint.glowAt(homeX, homeY, HALO_W, HALO_H, paint.faded(c, FLASH * (1 - FADE.progress(since))));
			return;
		}
		float p = FLY.progress(since), x = MathUtils.lerp(from.x, homeX, p);
		float y = MathUtils.lerp(from.y, homeY, p) + MathUtils.sin(p * MathUtils.PI) * ARC;
		paint.glowAt(x, y, HALO_W, HALO_H, paint.faded(c, HALO));
		paint.centred(paint.ui(TEXT, c), Numbers.signed(points), x, y + TEXT_RISE);
	}
}
