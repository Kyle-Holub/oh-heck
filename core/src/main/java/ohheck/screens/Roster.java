package ohheck.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;
import ohheck.platform.Settings;
import ohheck.players.Player;
import ohheck.records.GameLog;
import ohheck.ui.Painter;

/*
 * The roster on a chapter's notice board: the regulars under the champion's crest on one paper, a regular's habit
 * pencilled in and circled beside their name once you have won HABIT_WINS games against them (a tap on the row reads
 * it in full). A habit is new until the board's news has pointed it out.
 */
final class Roster {

	static final int HABIT_WINS = 2;
	private static final int REGULARS = 3;
	private static final String HEADING = "Roster", CHAMPION = "Champion";
	private static final float PAD = 10, CREST_H = 104, BADGE = 40, RING = BADGE * 1.3f, CREST_DOWN = 6, CHAMPION_DOWN = RING / 2 + 8,
			CAPTION_DOWN = RING / 2 + 26;
	private static final float ROW_H = 34, ROW_INSET = 12, RULED_LINE = 1, NAME_SIZE = 1.0f, SMALL = 0.72f, NAME_UP = 8, HABIT_UP = 6, CIRCLE_PAD = 10,
			CIRCLE_H = 26;
	private static final Color GRAPHITE = new Color(0.33f, 0.33f, 0.35f, 0.9f);

	private static final class Regular {
		private final Rectangle row = new Rectangle();
		private Player player;
		private boolean habitKnown, habitNew;
	}

	private final Painter paint;
	private final BoardPaper paper;
	private final Regular[] regulars = new Regular[REGULARS];
	private final Rectangle newHabits = new Rectangle();
	private Player champion;

	Roster(Painter paint, BoardPaper paper) {
		this.paint = paint;
		this.paper = paper;
		for (int i = 0; i < REGULARS; i++) {
			regulars[i] = new Regular();
		}
	}

	void show(Chapter c, GameLog log, Settings settings) {
		champion = c.champion();
		for (int i = 0; i < REGULARS; i++) {
			Regular r = regulars[i];
			r.player = c.rivals.at(i + 1);
			r.habitKnown = log.winsAgainst(r.player) >= HABIT_WINS;
			r.habitNew |= r.habitKnown && settings.seeFirstTime("HABIT." + r.player.id);
		}
	}

	boolean anyHabitNew() {
		for (Regular r : regulars) {
			if (r.habitNew) {
				return true;
			}
		}
		return false;
	}

	List<Player> newlyLearnt() {
		List<Player> learnt = new ArrayList<Player>();
		for (Regular r : regulars) {
			if (r.habitNew) {
				learnt.add(r.player);
			}
		}
		return learnt;
	}

	void seen() {
		for (Regular r : regulars) {
			r.habitNew = false;
		}
	}

	Rectangle newHabits() {
		return newHabits;
	}

	Player playerAt(float x, float y) {
		for (Regular r : regulars) {
			if (r.habitKnown && r.row.contains(x, y)) {
				return r.player;
			}
		}
		return null;
	}

	float draw(float x, float width, float top) {
		float height = CREST_H + REGULARS * ROW_H + 2 * PAD, y = top - PAD - CREST_H;
		paper.heading(HEADING, x + width / 2, top);
		paper.note(paint.box(x, top - height, width, height));
		drawCrest(x + width / 2, top - PAD);
		for (Regular r : regulars) {
			y -= ROW_H;
			r.row.set(x, y, width, ROW_H);
			drawRow(r);
		}
		findNewHabits();
		return top - height;
	}

	private void findNewHabits() {
		boolean found = false;
		for (Regular r : regulars) {
			if (r.habitNew && !found) {
				newHabits.set(r.row);
				found = true;
			} else if (r.habitNew) {
				newHabits.merge(r.row);
			}
		}
	}

	private void drawCrest(float x, float top) {
		float y = top - CREST_DOWN - RING / 2;
		paint.centred(paint.assets.levelBadge[champion.level.ordinal()], x, y, BADGE);
		paint.centred(paint.assets.giltRing, x, y, RING);
		paint.centred(paint.serif(NAME_SIZE, BoardPaper.INK), champion.name, x, y - CHAMPION_DOWN);
		paint.centred(paint.serif(SMALL, BoardPaper.INK_RED), CHAMPION, x, y - CAPTION_DOWN);
	}

	private void drawRow(Regular r) {
		Rectangle row = r.row;
		paint.rect(row.x + ROW_INSET, row.y + ROW_H, row.width - 2 * ROW_INSET, RULED_LINE, paint.faded(BoardPaper.INK_FADED, 0.4f));
		paint.serif(NAME_SIZE, BoardPaper.INK).draw(paint.batch, r.player.name, row.x + ROW_INSET, row.y + ROW_H / 2 + NAME_UP);
		if (r.habitKnown) {
			paint.pressable(row);
			drawHabit(r.player.style.label, row.x + row.width - ROW_INSET, row.y + ROW_H / 2);
		}
	}

	private void drawHabit(String habit, float right, float middle) {
		BitmapFont f = paint.ui(SMALL, GRAPHITE);
		paint.glyphs.setText(f, habit);
		float circleW = paint.glyphs.width + 2 * CIRCLE_PAD;
		paint.batch.setColor(GRAPHITE);
		paint.batch.draw(paint.assets.pencilCircle, right - circleW, middle - CIRCLE_H / 2, circleW, CIRCLE_H);
		paint.batch.setColor(Color.WHITE);
		paint.text(f, habit, right - CIRCLE_PAD, middle + HABIT_UP, false);
	}
}
