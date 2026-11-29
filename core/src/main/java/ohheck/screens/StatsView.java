package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.records.Records;
import ohheck.records.Stats;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/* The statistics page of the records screen: a section of game totals and one of hand totals for a difficulty. */
final class StatsView {

	private static final float PAD = 22, ROW = 42, SECTION_H = 50;
	private static final Color DIVIDER = new Color(0.68f, 0.6f, 0.49f, 0.25f);

	private final Painter paint;
	private final Records records;
	private String[][] games, hands;
	private int rowsFor = -1;

	StatsView(Painter paint, Records records) {
		this.paint = paint;
		this.records = records;
	}

	void forget() {
		rowsFor = -1;
	}

	private void rows(int filter) {
		if (rowsFor != filter) {
			Stats.Totals t = records.stats().totals(filter);
			games = Wording.gameRows(t);
			hands = Wording.handRows(t);
			rowsFor = filter;
		}
	}

	float height(int filter) {
		rows(filter);
		return 2 * SECTION_H + (games.length + hands.length) * ROW + PAD;
	}

	void draw(Rectangle page, float top, int filter) {
		rows(filter);
		section(page, "Hands", hands, section(page, "Games", games, top));
	}

	private float section(Rectangle page, String title, String[][] rows, float top) {
		paint.serif(1.4f, Palette.GOLD).draw(paint.batch, title, page.x + PAD, top - 14);
		float y = top - SECTION_H;
		BitmapFont f = paint.ui(1.2f);
		for (int i = 0; i < rows.length; i++) {
			float text = y - (ROW - 18) / 2;
			f.setColor(Palette.CREAM);
			f.draw(paint.batch, rows[i][0], page.x + PAD, text);
			f.setColor(Palette.GOLD_LIGHT);
			paint.text(f, rows[i][1], page.x + page.width - PAD, text, false);
			y -= ROW;
			if (i < rows.length - 1) {
				paint.rect(page.x + PAD, y, page.width - 2 * PAD, 1, DIVIDER);
			}
		}
		return y;
	}
}
