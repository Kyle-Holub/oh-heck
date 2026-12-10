package ohheck.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;
import ohheck.records.LoggedGame;
import ohheck.records.Records;
import ohheck.records.Summary;
import ohheck.rules.GameMode;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * The Hall of Fame's statistics, worked out from the game log for the campaign or for custom games, all of them or one
 * chapter or game mode: the games, then by level (custom) or the duels (campaign), the bidding with bids made by hand
 * size as bars, and the points when one chapter or mode is picked. A section shows only when it has games behind it.
 */
final class StatsPage implements HallPage {

	private static final float PAD = 22, ROW = 42, SECTION_H = 50, BARS_H = 140, BAR_MAX = 70, BAR_GAP = 6, LABEL_H = 22;
	private static final Color DIVIDER = new Color(0.68f, 0.6f, 0.49f, 0.25f);
	private static final String ALL = "All", BARS_TITLE = "Bids made by hand size", NO_GAMES = "No games played yet";

	private record Section(String title, String[][] rows) {
	}

	private record Bar(String size, String percent, float share) {
	}

	private final Painter paint;
	private final Records records;
	private final ChipRow sides, chapters, modes;
	private final List<Section> sections = new ArrayList<Section>();
	private final List<Bar> bars = new ArrayList<Bar>();
	private boolean campaign = true;
	private int filter;

	StatsPage(Painter paint, Records records) {
		this.paint = paint;
		this.records = records;
		this.sides = new ChipRow(paint, "Campaign", "Custom games");
		this.chapters = new ChipRow(paint, withAll(ScoresPage.chapterLabels()));
		this.modes = new ChipRow(paint, withAll(ScoresPage.modeLabels()));
	}

	private static String[] withAll(String[] labels) {
		String[] all = new String[labels.length + 1];
		all[0] = ALL;
		System.arraycopy(labels, 0, all, 1, labels.length);
		return all;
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
		count();
	}

	private Predicate<LoggedGame> chosen() {
		if (campaign) {
			Chapter c = filter == 0 ? null : Chapter.values()[filter - 1];
			return g -> g.campaign() && (c == null || g.chapter() == c);
		}
		GameMode m = filter == 0 ? null : GameMode.values()[filter - 1];
		return g -> !g.campaign() && (m == null || g.mode() == m);
	}

	private void count() {
		Summary summary = Summary.of(records.log().where(chosen()));
		sections.clear();
		if (summary.games > 0) {
			sections.add(new Section("Games", Wording.gamesRows(summary)));
			sections.add(new Section("By level", campaign ? new String[0][] : Wording.levelRows(summary)));
		}
		if (!summary.duels.isEmpty()) {
			sections.add(new Section("Duels", Wording.duelRows(summary)));
		}
		if (summary.hands > 0) {
			sections.add(new Section("Bidding", Wording.biddingRows(summary)));
		}
		if (summary.games > 0 && filter > 0) {
			sections.add(new Section("Points", Wording.pointsRows(summary)));
		}
		sections.removeIf(s -> s.rows().length == 0);
		countBars(summary);
	}

	private void countBars(Summary summary) {
		bars.clear();
		for (int size = 1; size < summary.handsBySize.length; size++) {
			int hands = summary.handsBySize[size];
			if (hands > 0) {
				float share = (float) summary.madeBySize[size] / hands;
				bars.add(new Bar(Numbers.text(size), Math.round(share * 100) + "%", share));
			}
		}
	}

	@Override
	public float choices(Rectangle page) {
		float drop = sides.draw(page, 0, campaign ? 0 : 1);
		return drop + (campaign ? chapters : modes).draw(page, drop, filter);
	}

	@Override
	public float height(Rectangle page) {
		float h = PAD;
		for (Section s : sections) {
			h += SECTION_H + s.rows().length * ROW;
		}
		return h + (bars.isEmpty() ? 0 : SECTION_H + BARS_H);
	}

	@Override
	public void draw(Rectangle page, float top, float time) {
		if (sections.isEmpty()) {
			paint.centred(paint.ui(1.15f, Palette.MUTED), NO_GAMES, page.x + page.width / 2, top - 14);
			return;
		}
		float y = top;
		for (Section s : sections) {
			y = section(page, s.title(), s.rows(), y);
		}
		if (!bars.isEmpty()) {
			bars(page, y);
		}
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

	private void bars(Rectangle page, float top) {
		paint.serif(1.4f, Palette.GOLD).draw(paint.batch, BARS_TITLE, page.x + PAD, top - 14);
		float step = (page.width - 2 * PAD) / bars.size(), bw = step - BAR_GAP;
		float x = page.x + PAD, base = top - SECTION_H - BAR_MAX - LABEL_H;
		BitmapFont f = paint.ui(0.9f, Palette.MUTED);
		for (Bar b : bars) {
			paint.rect(x, base, bw, BAR_MAX, Palette.SHADE);
			paint.rect(x, base, bw, BAR_MAX * b.share(), Palette.GOLD);
			f.setColor(Palette.MUTED);
			paint.text(f, b.size(), x + bw / 2, base - 8, true);
			f.setColor(Palette.CREAM);
			paint.text(f, b.percent(), x + bw / 2, base + BAR_MAX + LABEL_H, true);
			x += step;
		}
	}

	@Override
	public boolean tap(float x, float y) {
		int side = sides.at(x, y), f = (campaign ? chapters : modes).at(x, y);
		if (side >= 0) {
			campaign = side == 0;
			filter = 0;
		} else if (f >= 0) {
			filter = f;
		} else {
			return false;
		}
		count();
		return true;
	}
}
