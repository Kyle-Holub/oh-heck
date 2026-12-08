package ohheck.screens;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.campaign.Chapter;
import ohheck.players.Player;
import ohheck.records.Records;
import ohheck.records.Stats;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The Hall of Fame's rivals: everyone you can meet at the table, their level, style and habit, and how often they've
 * beaten you. The hardest come first, and within a level the champions, the latest chapter's first, their badges
 * gilded.
 */
final class RivalsPage implements HallPage {

	private static final float ROW_H = 74, ROW_GAP = 6, PAD = 18, BADGE = 26, GILT = 1.3f, LEVEL_X = 200, STYLE_X = 330;

	private final Painter paint;
	private final Records records;
	private final List<Player> rivals = new ArrayList<Player>(Player.ALL);
	private final String[] beaten = new String[Player.ALL.size()];

	RivalsPage(Painter paint, Records records) {
		this.paint = paint;
		this.records = records;
		rivals.sort(Comparator.comparingInt((Player p) -> -p.level.ordinal()).thenComparingInt(p -> -championOf(p)));
	}

	private static int championOf(Player p) {
		for (Chapter c : Chapter.values()) {
			if (c.championId == p.id) {
				return c.number();
			}
		}
		return 0;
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
			int n = times[rivals.get(i).id];
			beaten[i] = beatYou(n);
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
				row(rivals.get(i), beaten[i], x, y, w);
			}
			y -= ROW_H + ROW_GAP;
		}
	}

	private void row(Player p, String beaten, float x, float y, float w) {
		paint.frame(paint.assets.panel, x, y - ROW_H, w, ROW_H);
		float line = y - 26;
		paint.serif(1.4f, Palette.CREAM).draw(paint.batch, p.name, x + PAD, line + 10);
		float bx = x + LEVEL_X + BADGE / 2, by = line + 2;
		paint.batch.draw(paint.assets.levelBadge[p.level.ordinal()], bx - BADGE / 2, by - BADGE / 2, BADGE, BADGE);
		if (championOf(p) > 0) {
			float ring = BADGE * GILT;
			paint.batch.draw(paint.assets.giltRing, bx - ring / 2, by - ring / 2, ring, ring);
		}
		BitmapFont f = paint.ui(1.05f, Palette.CREAM);
		f.draw(paint.batch, p.level.label, x + LEVEL_X + BADGE + 8, line + 10);
		f.setColor(Palette.GOLD_LIGHT);
		f.draw(paint.batch, p.style.label, x + STYLE_X, line + 10);
		paint.text(paint.ui(0.95f, Palette.GOLD), beaten, x + w - PAD, line + 10, false);
		paint.ui(0.9f, Palette.MUTED).draw(paint.batch, p.trait, x + PAD, line - 14, w - 2 * PAD, Align.left, true);
	}

	private static String beatYou(int times) {
		return switch (times) {
		case 0 -> "";
		case 1 -> "Beat you once";
		default -> "Beat you " + times + " times";
		};
	}
}
