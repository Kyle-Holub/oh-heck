package ohheck.table;

import com.badlogic.gdx.math.Rectangle;

import ohheck.rules.Suit;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* The panel that asks you to pick trump, a button for each suit. */
final class TrumpPicker {

	private static final float W = 470, H = 190, BUTTON = 82, GAP = 16, EMBLEM = 0.62f;
	private static final String TITLE = "Pick trump";

	private final Painter paint;
	private final TableLayout layout;
	private final OverlayTargets targets;

	TrumpPicker(Painter paint, TableScene scene, OverlayTargets targets) {
		this.paint = paint;
		this.layout = scene.layout();
		this.targets = targets;
	}

	void draw() {
		float cx = layout.w / 2, py = layout.centreY() - H / 2;
		paint.frame(paint.assets.panel, cx - W / 2, py, W, H);
		paint.text(paint.serif(1.3f, Palette.GOLD_LIGHT), TITLE, cx, py + H - 34, true);
		suitButtons(cx, py + 22);
	}

	private void suitButtons(float cx, float y) {
		float x = cx - (4 * BUTTON + 3 * GAP) / 2;
		for (Suit s : Suit.values()) {
			Rectangle r = targets.suits()[s.ordinal()].set(x + s.ordinal() * (BUTTON + GAP), y, BUTTON, BUTTON);
			paint.frame(paint.assets.button, r.x, r.y, r.width, r.height);
			paint.pressable(r);
			float e = BUTTON * EMBLEM;
			paint.batch.draw(paint.assets.emblem(s), r.x + (r.width - e) / 2, r.y + (r.height - e) / 2, e, e);
		}
	}
}
