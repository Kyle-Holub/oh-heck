package ohheck.screens;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Rectangle;

import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A row of equal buttons across the top of a panel, one of them chosen; rows stack, each drawn a drop below the panel's
 * top. A button shows its icon where it has one, else its label.
 */
final class ChipRow {

	static final float H = 34, ROOM = 50, GAP = 8, PAD = 22, ICON = 26, OFF_SHADE = 0.6f;

	private final Painter paint;
	private final String[] labels;
	private final Texture[] icons;
	private final Rectangle[] areas;

	ChipRow(Painter paint, String... labels) {
		this(paint, labels, new Texture[labels.length]);
	}

	ChipRow(Painter paint, String[] labels, Texture[] icons) {
		this.paint = paint;
		this.labels = labels;
		this.icons = icons;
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
			areas[i].set(x, y, bw, H);
			if (icons[i] != null) {
				icon(icons[i], areas[i], on);
			} else {
				paint.textIn(paint.ui(1f, on ? Palette.CREAM : Palette.MUTED), labels[i], areas[i]);
			}
			x += bw + GAP;
		}
		return ROOM;
	}

	private void icon(Texture t, Rectangle area, boolean on) {
		float shade = on ? 1 : OFF_SHADE;
		paint.batch.setColor(shade, shade, shade, 1);
		paint.batch.draw(t, area.x + (area.width - ICON) / 2, area.y + (area.height - ICON) / 2, ICON, ICON);
		paint.batch.setColor(1, 1, 1, 1);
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
