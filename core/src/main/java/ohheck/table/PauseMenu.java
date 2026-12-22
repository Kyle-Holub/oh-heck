package ohheck.table;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* The pause menu: its choices (MenuItem), or the question one of them asks first. */
final class PauseMenu {

	private static final float BUTTON_W = 260, BUTTON_H = 56, GAP = 14, LIFT = 20, TITLE_RISE = 36, ASK_W = 560, ASK_H = 200;
	private static final String ASK_TITLE = "Start a new game?", ASK_LINE = "You will lose all progress in this game.";

	private final Painter paint;
	private final TableScene scene;
	private final OverlayTargets targets;
	private final TableLayout layout;

	PauseMenu(Painter paint, TableScene scene, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.targets = targets;
		this.layout = scene.layout();
	}

	void draw() {
		float w = layout.w, h = layout.h;
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		MenuItem asking = scene.input().asking();
		if (asking != null) {
			drawAsking(w, h);
			return;
		}
		float bw = BUTTON_W, bh = BUTTON_H, gap = GAP;
		int shown = 0;
		for (MenuItem item : MenuItem.ALL) {
			shown += item.shownAt(scene) ? 1 : 0;
		}
		float total = shown * bh + (shown - 1) * gap;
		float top = h / 2 + total / 2 + LIFT;
		BitmapFont title = paint.ui(1.5f, Palette.GOLD);
		paint.text(title, "Paused", w / 2, top + TITLE_RISE, true);
		BitmapFont f = paint.ui(1.4f);
		int i = 0;
		for (MenuItem item : MenuItem.ALL) {
			Rectangle r = targets.menuItem(item);
			if (!item.shownAt(scene)) {
				r.set(0, 0, 0, 0);
				continue;
			}
			r.set((w - bw) / 2, top - (i + 1) * bh - i * gap, bw, bh);
			paint.frame(i == 0 ? paint.assets.button : paint.assets.buttonAlt, r.x, r.y, r.width, r.height);
			f.setColor(Palette.CREAM);
			paint.textIn(f, item.label, r);
			i++;
		}
	}

	private void drawAsking(float w, float h) {
		float px = (w - ASK_W) / 2, py = (h - ASK_H) / 2;
		paint.frame(paint.assets.panel, px, py, ASK_W, ASK_H);
		paint.centred(paint.serif(1.5f, Palette.GOLD_LIGHT), ASK_TITLE, w / 2, py + ASK_H - 34);
		paint.centred(paint.ui(1.1f, Palette.CREAM), ASK_LINE, w / 2, py + ASK_H - 84);
		float bw = BUTTON_W * 0.8f, by = py + 24;
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.CONFIRM), w / 2 - bw / 2 - GAP / 2, by, bw, 46), "New game", paint.assets.button);
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.CANCEL), w / 2 + bw / 2 + GAP / 2, by, bw, 46), "Cancel", paint.assets.buttonAlt);
	}
}
