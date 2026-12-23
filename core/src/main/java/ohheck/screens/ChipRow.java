package ohheck.screens;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;
import ohheck.rules.GameMode;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A row of equal buttons across the top of a panel, one of them chosen; rows stack, each drawn a drop below the panel's
 * top. A button shows its icon where it has one, else its label. ofModes and ofChapters make a row for the game modes or the
 * chapters, after any buttons that come first.
 */
final class ChipRow {

	static final float H = 34, ROOM = 50, GAP = 8, PAD = 22, ICON = 26, OFF_SHADE = 0.6f;
	private static final String HOUSE_RULES = "House rules";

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

	static String[] modeLabels() {
		String[] labels = new String[GameMode.values().length];
		for (GameMode m : GameMode.values()) {
			labels[m.ordinal()] = m == GameMode.CUSTOM ? HOUSE_RULES : m.label;
		}
		return labels;
	}

	static ChipRow ofModes(Painter paint, String... first) {
		GameMode[] all = GameMode.values();
		String[] labels = new String[first.length + all.length];
		Texture[] icons = new Texture[labels.length];
		System.arraycopy(first, 0, labels, 0, first.length);
		System.arraycopy(modeLabels(), 0, labels, first.length, all.length);
		for (GameMode m : all) {
			icons[first.length + m.ordinal()] = sigil(paint, m);
		}
		return new ChipRow(paint, labels, icons);
	}

	static ChipRow ofChapters(Painter paint, String... first) {
		Chapter[] all = Chapter.values();
		String[] labels = new String[first.length + all.length];
		Texture[] icons = new Texture[labels.length];
		System.arraycopy(first, 0, labels, 0, first.length);
		for (Chapter c : all) {
			labels[first.length + c.ordinal()] = c.mode.label;
			icons[first.length + c.ordinal()] = paint.assets.emblem(c.emblem);
		}
		return new ChipRow(paint, labels, icons);
	}

	static Texture sigil(Painter paint, GameMode m) {
		for (Chapter c : Chapter.values()) {
			if (c.mode == m) {
				return paint.assets.emblem(c.emblem);
			}
		}
		return null;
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
