package ohheck.screens;

import com.badlogic.gdx.math.Rectangle;

import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* A row of equal buttons across the top of a panel, one of them chosen; rows stack, each drawn a drop below the panel's top. */
final class ChipRow {

	static final float H = 34, ROOM = 50, GAP = 8, PAD = 22;

	private final Painter paint;
	private final String[] labels;
	private final Rectangle[] areas;

	ChipRow(Painter paint, String... labels) {
		this.paint = paint;
		this.labels = labels;
		this.areas = new Rectangle[labels.length];
		for (int i = 0; i < areas.length; i++) {
			areas[i] = new Rectangle();
		}
	}

	float draw(Rectangle page, float drop, int chosen) {
		float y = page.y + page.height - drop - PAD / 2 - H, bw = (page.width - 2 * PAD - (labels.length - 1) * GAP) / labels.length;
		float x = page.x + PAD;
		for (int i = 0; i < labels.length; i++) {
			boolean on = i == chosen;
			paint.frame(on ? paint.assets.button : paint.assets.buttonAlt, x, y, bw, H);
			paint.textIn(paint.ui(1f, on ? Palette.CREAM : Palette.MUTED), labels[i], paint.box(x, y, bw, H));
			areas[i].set(x, y, bw, H);
			x += bw + GAP;
		}
		return ROOM;
	}

	int at(float x, float y) {
		for (int i = 0; i < areas.length; i++) {
			if (areas[i].contains(x, y)) {
				return i;
			}
		}
		return -1;
	}
}
