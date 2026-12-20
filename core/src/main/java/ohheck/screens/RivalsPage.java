package ohheck.screens;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;
import ohheck.players.Player;
import ohheck.records.Records;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The Hall of Fame's rivals: everyone you can meet at the table and their level, the hardest first, and within a level
 * the champions, the latest chapter's first. A rival's habit, its word and its description, shows once you have won
 * as many games against them as the notice board's roster asks; until then the row is greyed and says how many wins
 * are left.
 */
final class RivalsPage implements HallPage {

	private static final float ROW_H = 58, ROW_GAP = 6, PAD = 18, TOP_LINE = 19, BOTTOM_LINE = 12, LEVEL_X = 215, BADGE = 26,
			BADGE_GAP = 8, GILT = 1.3f, UNBEATEN_BADGE = 0.45f, NAME = 1.3f, LEVEL = 1.05f, HABIT = 1.05f, LINE = 0.85f, LOCK = 14,
			LOCK_GAP = 8;
	private static final String FIRST_WINS = "Win " + NoticeBoard.HABIT_WINS + " games to learn his habit", LAST_WIN = "Win 1 more game to learn his habit";

	private final Painter paint;
	private final Records records;
	private final List<Player> rivals = new ArrayList<Player>(Player.ALL);
	private final int[] wins = new int[Player.ALL.size()];
	private final Rectangle row = new Rectangle();

	RivalsPage(Painter paint, Records records) {
		this.paint = paint;
		this.records = records;
		rivals.sort(Comparator.comparingInt((Player p) -> -p.level.ordinal()).thenComparingInt(RivalsPage::latestChampionFirst));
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
		return "rivals";
	}

	@Override
	public void show() {
		for (int i = 0; i < wins.length; i++) {
			wins[i] = records.log().winsAgainst(rivals.get(i));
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
			row.set(x, y - ROW_H, w, ROW_H);
			if (y - ROW_H < page.y + page.height && y > page.y) {
				row(rivals.get(i), wins[i], row);
			}
			y -= ROW_H + ROW_GAP;
		}
	}

	private void row(Player p, int won, Rectangle r) {
		boolean known = won >= NoticeBoard.HABIT_WINS;
		float alpha = paint.fade(), top = r.y + r.height - TOP_LINE;
		paint.frame(paint.assets.panel, r.x, r.y, r.width, r.height);
		BitmapFont name = paint.serif(NAME, known ? Palette.CREAM : Palette.UNBEATEN, alpha);
		paint.glyphs.setText(name, p.name);
		name.draw(paint.batch, p.name, r.x + PAD, top + paint.glyphs.height / 2);
		badge(p, known, r.x + LEVEL_X - BADGE_GAP - BADGE / 2, top);
		BitmapFont level = paint.ui(LEVEL, known ? Palette.CREAM : Palette.UNBEATEN, alpha);
		level.draw(paint.batch, p.level.label, r.x + LEVEL_X, top + level.getCapHeight() / 2);
		if (known) {
			BitmapFont habit = paint.ui(HABIT, Palette.GOLD, alpha);
			paint.text(habit, p.style.label, r.x + r.width - PAD, top + habit.getCapHeight() / 2, false);
			BitmapFont line = paint.ui(LINE, Palette.MUTED, alpha);
			line.draw(paint.batch, p.trait, r.x + PAD, r.y + BOTTOM_LINE + line.getCapHeight());
		} else {
			locked(won, r, alpha);
		}
	}

	private void badge(Player p, boolean known, float cx, float cy) {
		boolean champion = Chapter.championedBy(p) != null;
		float badge = champion ? BADGE / GILT : BADGE;
		paint.batch.setColor(1, 1, 1, paint.fade() * (known ? 1 : UNBEATEN_BADGE));
		paint.batch.draw(paint.assets.levelBadge[p.level.ordinal()], cx - badge / 2, cy - badge / 2, badge, badge);
		if (champion) {
			paint.batch.draw(paint.assets.giltRing, cx - BADGE / 2, cy - BADGE / 2, BADGE, BADGE);
		}
		paint.batch.setColor(1, 1, 1, 1);
	}

	private void locked(int won, Rectangle r, float alpha) {
		BitmapFont line = paint.ui(LINE, Palette.UNBEATEN, alpha);
		float base = r.y + BOTTOM_LINE, cap = line.getCapHeight();
		paint.batch.setColor(1, 1, 1, alpha * UNBEATEN_BADGE);
		paint.batch.draw(paint.assets.padlock, r.x + PAD, base + cap / 2 - LOCK / 2, LOCK, LOCK);
		paint.batch.setColor(1, 1, 1, 1);
		line.draw(paint.batch, won == NoticeBoard.HABIT_WINS - 1 ? LAST_WIN : FIRST_WINS, r.x + PAD + LOCK + LOCK_GAP, base + cap);
	}
}
