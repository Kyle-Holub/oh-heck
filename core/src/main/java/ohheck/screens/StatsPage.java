package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.records.Records;
import ohheck.records.Stats;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * The Hall of Fame's statistics, for all games, the campaign's or custom games': how far the campaign has come (not
 * for custom games), then the games' totals and the hands'.
 */
final class StatsPage implements HallPage {

	private static final float PAD = 22, ROW = 42, SECTION_H = 50;
	private static final Color DIVIDER = new Color(0.68f, 0.6f, 0.49f, 0.25f);

	private final Painter paint;
	private final Records records;
	private final ChipRow kinds;
	private Stats.Kind kind = Stats.Kind.ALL;
	private String[][] campaign, games, hands;

	StatsPage(Painter paint, Records records) {
		this.paint = paint;
		this.records = records;
		this.kinds = new ChipRow(paint, "All games", "Campaign", "Custom games");
	}

	@Override
	public String name() {
		return "Statistics";
	}

	@Override
	public String tag() {
		return "statistics";
	}

	@Override
	public void show() {
		count(Stats.Kind.ALL);
	}

	void recount() {
		count(kind);
	}

	private void count(Stats.Kind k) {
		kind = k;
		Stats.Totals t = records.stats().totals(k);
		campaign = k == Stats.Kind.CUSTOM ? new String[0][] : Wording.campaignRows(records.campaign());
		games = Wording.gameRows(t);
		hands = Wording.handRows(t);
	}

	@Override
	public float choices(Rectangle page) {
		return kinds.draw(page, kind.ordinal());
	}

	@Override
	public float height(Rectangle page) {
		int sections = campaign.length > 0 ? 3 : 2;
		return sections * SECTION_H + (campaign.length + games.length + hands.length) * ROW + PAD;
	}

	@Override
	public void draw(Rectangle page, float top, float time) {
		float y = top;
		if (campaign.length > 0) {
			y = section(page, "Campaign", campaign, y);
		}
		section(page, "Hands", hands, section(page, "Games", games, y));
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

	@Override
	public boolean tap(float x, float y) {
		int k = kinds.at(x, y);
		if (k < 0 || k == kind.ordinal()) {
			return false;
		}
		count(Stats.Kind.values()[k]);
		return true;
	}
}
