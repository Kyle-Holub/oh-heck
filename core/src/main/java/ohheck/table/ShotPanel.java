package ohheck.table;

import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* A trick shot's end: whether it was solved, settling into place, and the ways on. */
final class ShotPanel {

	static final float SETTLE = 0.8f;
	private static final float W = 660, H = 112, INSET = 4, WOBBLE = 12, BUTTON_W = 170, BUTTON_H = 40, BUTTON_GAP = 16;
	private static final Tween IN = Tween.over(0.4f, Ease.OUT);
	private static final String TRICKS = "Tricks", TRY_AGAIN = "Try again", CHAPTER = "Chapter";

	private final Painter paint;
	private final TableScene scene;
	private final OverlayTargets targets;
	private final TableLayout layout;

	ShotPanel(Painter paint, TableScene scene, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.targets = targets;
		this.layout = scene.layout();
	}

	void draw(float t) {
		ShotGuide g = scene.shot();
		boolean made = g.solved();
		float a = IN.progress(t), settle = Math.min(1, t / SETTLE);
		float wobble = made ? 0 : MathUtils.sin(t * 22) * WOBBLE * (1 - settle);
		float px = layout.w / 2 - W / 2, py = layout.centreY() - H / 2;
		float mid = g.line().isEmpty() ? py + H / 2 + 14 : py + H - 36;
		paint.rect(px + INSET, py + INSET, W - 2 * INSET, H - 2 * INSET, paint.faded(Palette.BG, a));
		paint.fade(a);
		paint.frame(paint.assets.panel, px, py, W, H);
		paint.fade(1f);
		paint.centred(paint.serif(1.6f + 0.4f * (1 - a), made ? Palette.GOLD_LIGHT : Palette.RED, a), g.title(), layout.w / 2 + wobble, mid);
		paint.centred(paint.ui(1.0f, Palette.CREAM, a), g.line(), layout.w / 2, py + 36);
		float by = py - BUTTON_GAP - BUTTON_H, step = BUTTON_W + BUTTON_GAP;
		button(OverlayTargets.Button.TRICKS, layout.w / 2 - step, by, TRICKS, paint.assets.buttonAlt);
		button(OverlayTargets.Button.SHOT_BACK, layout.w / 2, by, CHAPTER, paint.assets.buttonAlt);
		String again = made ? CHAPTER : TRY_AGAIN;
		button(OverlayTargets.Button.SHOT_AGAIN, layout.w / 2 + step, by, again, paint.assets.button);
	}

	private void button(OverlayTargets.Button which, float cx, float y, String label, NinePatch style) {
		paint.button(Painter.centred(targets.button(which), cx, y, BUTTON_W, BUTTON_H), label, style);
	}
}
