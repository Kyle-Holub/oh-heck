package ohheck.screens;

import java.util.Arrays;

import com.badlogic.gdx.graphics.Color;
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

	static String label(GameMode m) {
		return m == GameMode.CUSTOM ? HOUSE_RULES : m.label;
	}

	static ChipRow ofModes(Painter paint, String... first) {
		GameMode[] all = GameMode.values();
		String[] labels = new String[all.length];
		Texture[] icons = new Texture[all.length];
		for (GameMode m : all) {
			labels[m.ordinal()] = label(m);
			icons[m.ordinal()] = sigil(paint, m);
		}
		return after(paint, first, labels, icons);
	}

	static ChipRow ofChapters(Painter paint, String... first) {
		Chapter[] all = Chapter.values();
		String[] labels = new String[all.length];
		Texture[] icons = new Texture[all.length];
		for (Chapter c : all) {
			labels[c.ordinal()] = c.mode.label;
			icons[c.ordinal()] = paint.assets.emblem(c.emblem);
		}
		return after(paint, first, labels, icons);
	}

	private static ChipRow after(Painter paint, String[] first, String[] labels, Texture[] icons) {
		String[] allLabels = Arrays.copyOf(first, first.length + labels.length);
		Texture[] allIcons = new Texture[allLabels.length];
		System.arraycopy(labels, 0, allLabels, first.length, labels.length);
		System.arraycopy(icons, 0, allIcons, first.length, icons.length);
		return new ChipRow(paint, allLabels, allIcons);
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
		paint.batch.setColor(Color.WHITE);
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
