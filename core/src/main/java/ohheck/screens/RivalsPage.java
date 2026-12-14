package ohheck.screens;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;
import ohheck.players.Player;
import ohheck.records.Records;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TipPanel;

/*
 * The Hall of Fame's rivals: everyone you can meet at the table and their level, the hardest first, and within a level
 * the champions, the latest chapter's first. A rival you have beaten can be tapped for their playstyle.
 */
final class RivalsPage implements HallPage {

	private static final float ROW_H = 46, ROW_GAP = 6, PAD = 18, LEVEL_X = 300, LEVEL = 1.05f, NOT_YET = 0.85f;
	private static final String NOT_YET_BEATEN = "Not yet beaten";

	private final Painter paint;
	private final Records records;
	private final TipPanel tips;
	private final List<Player> rivals = new ArrayList<Player>(Player.ALL);
	private final boolean[] beaten = new boolean[Player.ALL.size()];
	private final Rectangle[] rows = new Rectangle[Player.ALL.size()];
	private Player reading;

	RivalsPage(Painter paint, Records records) {
		this.paint = paint;
		this.records = records;
		this.tips = new TipPanel(paint);
		rivals.sort(Comparator.comparingInt((Player p) -> -p.level.ordinal()).thenComparingInt(RivalsPage::latestChampionFirst));
		for (int i = 0; i < rows.length; i++) {
			rows[i] = new Rectangle();
		}
	}

	private static int latestChampionFirst(Player p) {
		Chapter c = Chapter.championedBy(p);
		return c == null ? 0 : -c.number();
	}

	@Override
	public String name() {
		return "Rivals";
	}

	@Override
	public String tag() {
		return reading == null ? "rivals" : "rivals:rival";
	}

	@Override
	public void show() {
		reading = null;
		for (int i = 0; i < beaten.length; i++) {
			beaten[i] = records.log().beaten(rivals.get(i));
		}
	}

	@Override
	public float height(Rectangle page) {
		return rivals.size() * (ROW_H + ROW_GAP) + ROW_GAP;
	}

	@Override
	public void draw(Rectangle page, float top, float time) {
		float x = page.x + PAD, w = page.width - 2 * PAD, y = top - ROW_GAP;
		for (int i = 0; i < rivals.size(); i++) {
			rows[i].set(x, y - ROW_H, w, ROW_H);
			if (y - ROW_H < page.y + page.height && y > page.y) {
				row(i);
			}
			y -= ROW_H + ROW_GAP;
		}
	}

	private void row(int i) {
		Rectangle r = rows[i];
		Player p = rivals.get(i);
		paint.frame(paint.assets.panel, r.x, r.y, r.width, r.height);
		RivalRow.draw(paint, p, beaten[i], r);
		float line = r.y + r.height / 2 + paint.ui(LEVEL).getCapHeight() / 2;
		paint.ui(LEVEL, beaten[i] ? Palette.CREAM : Palette.UNBEATEN).draw(paint.batch, p.level.label, r.x + LEVEL_X, line);
		if (!beaten[i]) {
			paint.text(paint.ui(NOT_YET, Palette.UNBEATEN), NOT_YET_BEATEN, r.x + r.width - PAD, line, false);
		}
	}

	@Override
	public boolean tap(float x, float y) {
		for (int i = 0; i < rows.length; i++) {
			if (beaten[i] && rows[i].contains(x, y)) {
				reading = rivals.get(i);
			}
		}
		return false;
	}

	@Override
	public void drawOver(float w, float h) {
		if (reading != null) {
			tips.draw(reading.playstyle(), null, w, h);
		}
	}

	@Override
	public boolean dismiss() {
		boolean open = reading != null;
		reading = null;
		return open;
	}
}
