package ohheck.table;

import com.badlogic.gdx.graphics.g2d.BitmapFont;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The sign that drops in beside the trump card, and lifts away again.
 */
final class DroppedSign {

	private static final float SIGN_BESIDE = 14, SIGN_TOP = 10, SIGN_H = 44, SIGN_PAD = 18, SIGN_LENGTH = 2.8f;
	private static final float SIGN_TEXT = 1.3f;
	private static final Tween SIGN_IN = Tween.over(0.35f, Ease.OUT), SIGN_OUT = Tween.over(0.35f, Ease.IN);

	private final Painter paint;
	private final TableScene scene;
	private final String sign;
	private float signAt;

	DroppedSign(Painter paint, TableScene scene, TableSession session) {
		this.paint = paint;
		this.scene = scene;
		this.sign = session.sign();
		this.signAt = session.kind.signFrom;
	}

	void drop(float now) {
		if (signAt < 0) {
			signAt = now;
		}
	}

	boolean showing(float now) {
		return signAt >= 0 && now < signAt + SIGN_LENGTH;
	}

	void draw(float now, float h) {
		float t = now - signAt;
		if (signAt < 0 || t < 0 || t > SIGN_LENGTH) {
			return;
		}
		float drop = Math.min(SIGN_IN.progress(t), 1 - SIGN_OUT.progress(t - SIGN_LENGTH + SIGN_OUT.end()));
		BitmapFont f = paint.serif(SIGN_TEXT, Palette.GOLD_LIGHT);
		paint.glyphs.setText(f, sign);
		float sw = paint.glyphs.width + 2 * SIGN_PAD, y = h - drop * (SIGN_H + SIGN_TOP), x = scene.layout().trumpX() - SIGN_BESIDE - sw;
		paint.frame(paint.assets.panelTurn, x, y, sw, SIGN_H);
		f.draw(paint.batch, sign, x + SIGN_PAD, y + SIGN_H / 2 + paint.glyphs.height / 2);
	}
}
