package ohheck.screens;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.players.Player;
import ohheck.records.Records;
import ohheck.records.Stats;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* The Hall of Fame's rivals: everyone you can meet at the table, their level, style and habit, and how often they've beaten you. */
final class RivalsPage implements HallPage {

	private static final float ROW_H = 74, ROW_GAP = 6, PAD = 18, BADGE = 26, LEVEL_X = 200, STYLE_X = 330;

	private final Painter paint;
	private final Records records;
	private final String[] beaten = new String[Player.ALL.size()];

	RivalsPage(Painter paint, Records records) {
		this.paint = paint;
		this.records = records;
	}

	@Override
	public String name() {
		return "Rivals";
	}

	@Override
	public String tag() {
		return "rivals";
	}

	@Override
	public void show() {
		int[] times = records.stats().totals(Stats.Kind.ALL).beatenBy;
		for (int i = 0; i < beaten.length; i++) {
			int n = times[Player.ALL.get(i).id];
			beaten[i] = n == 0 ? "" : n == 1 ? "Beat you once" : "Beat you " + n + " times";
		}
	}

	@Override
	public float height(Rectangle page) {
		return Player.ALL.size() * (ROW_H + ROW_GAP) + ROW_GAP;
	}

	@Override
	public void draw(Rectangle page, float top, float time) {
		float x = page.x + PAD, w = page.width - 2 * PAD, y = top - ROW_GAP;
		for (int i = 0; i < Player.ALL.size(); i++) {
			if (y - ROW_H < page.y + page.height && y > page.y) {
				row(Player.ALL.get(i), beaten[i], x, y, w);
			}
			y -= ROW_H + ROW_GAP;
		}
	}

	private void row(Player p, String beaten, float x, float y, float w) {
		paint.frame(paint.assets.panel, x, y - ROW_H, w, ROW_H);
		float line = y - 26;
		paint.serif(1.4f, Palette.CREAM).draw(paint.batch, p.name, x + PAD, line + 10);
		paint.batch.draw(paint.assets.levelBadge[p.level.ordinal()], x + LEVEL_X, line - BADGE / 2 + 2, BADGE, BADGE);
		BitmapFont f = paint.ui(1.05f, Palette.CREAM);
		f.draw(paint.batch, p.level.label, x + LEVEL_X + BADGE + 8, line + 10);
		f.setColor(Palette.GOLD_LIGHT);
		f.draw(paint.batch, p.style.label, x + STYLE_X, line + 10);
		paint.text(paint.ui(0.95f, Palette.GOLD), beaten, x + w - PAD, line + 10, false);
		paint.ui(0.9f, Palette.MUTED).draw(paint.batch, p.trait, x + PAD, line - 14, w - 2 * PAD, Align.left, true);
	}
}
