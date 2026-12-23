package ohheck.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Door;
import ohheck.campaign.Stage;
import ohheck.players.Difficulty;
import ohheck.records.GameLog;
import ohheck.records.LoggedGame;
import ohheck.ui.GameHost;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Pulse;
import ohheck.ui.Wording;

/*
 * The Hall of Fame's high scores, the ten best of each list: on the campaign side every chapter's tables in one list and
 * its duels in another, each marked with its chapter's sigil and stage; on the custom side one per level, every game mode in it,
 * each marked with its mode's sigil (house rules, having none, by name). It opens on the list of the game just played, that game glowing if it made the list. Tapping
 * an entry shows that game in full.
 */
final class ScoresPage implements HallPage {

	private static final float ROW = 32, HEADS_H = 34, PAD = 22, BADGE = 24, CHAPTER_LEFT = 58, ICON_DROP = 18;
	private static final float[] COLUMNS = { 0.07f, 0.24f, 0.44f, 0.62f };
	private static final String HOUSE = "House";
	private static final String[] LISTS = { "Tables", "Showdowns" };
	private static final String[] STAGES = stageLabels();
	private static final Pulse NEWEST_GLOWS = new Pulse(0.5f, 0.5f, 3f);
	private static final Color NEWEST = new Color(0.97f, 0.85f, 0.56f, 1f);

	private final Painter paint;
	private final GameHost game;
	private final ChipRow sides, lists, levels;
	private final GameDetails details;
	private final List<LoggedGame> shown = new ArrayList<LoggedGame>();
	private final Rectangle[] rows = new Rectangle[GameLog.TOP];
	private boolean campaign = true, duels;
	private Difficulty level = Difficulty.NORMAL;
	private LoggedGame justPlayed, newest;
	private String empty = "";
	private float listTop;

	ScoresPage(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		this.sides = new ChipRow(paint, "Campaign", "Custom games");
		this.lists = new ChipRow(paint, LISTS);
		this.levels = new ChipRow(paint, levelLabels());
		this.details = new GameDetails(paint);
		for (int i = 0; i < rows.length; i++) {
			rows[i] = new Rectangle();
		}
	}

	private static String[] stageLabels() {
		String[] labels = new String[Stage.values().length];
		for (Stage s : Stage.values()) {
			labels[s.ordinal()] = " - " + Door.of(s).title;
		}
		return labels;
	}

	private static String[] levelLabels() {
		String[] labels = new String[Difficulty.values().length];
		for (Difficulty d : Difficulty.values()) {
			labels[d.ordinal()] = d.label;
		}
		return labels;
	}

	void highlight(LoggedGame played) {
		justPlayed = played;
	}

	void showGame(int rank) {
		if (rank < shown.size()) {
			details.show(shown.get(rank));
		}
	}

	@Override
	public String name() {
		return "High scores";
	}

	@Override
	public String tag() {
		return details.open() ? "scores:game" : "scores";
	}

	@Override
	public void show() {
		details.close();
		newest = justPlayed;
		justPlayed = null;
		if (newest != null) {
			openOn(newest);
		}
		list();
	}

	private void openOn(LoggedGame g) {
		campaign = g.campaign();
		if (campaign) {
			duels = g.duel();
		} else {
			level = g.level();
		}
	}

	private Predicate<LoggedGame> chosenList() {
		if (campaign) {
			return g -> g.campaign() && g.duel() == duels;
		}
		return g -> !g.campaign() && g.level() == level;
	}

	private void list() {
		shown.clear();
		shown.addAll(game.records().log().best(chosenList()));
		if (campaign) {
			empty = duels ? "No showdowns played yet" : "No campaign tables played yet";
		} else {
			empty = "No " + level.label + " scores yet";
		}
	}

	@Override
	public float choices(Rectangle page) {
		float drop = sides.draw(page, 0, campaign ? 0 : 1);
		if (campaign) {
			drop += lists.draw(page, drop, duels ? 1 : 0);
		} else {
			drop += levels.draw(page, drop, level.ordinal());
		}
		listTop = page.y + page.height - drop;
		return drop;
	}

	@Override
	public float height(Rectangle page) {
		return HEADS_H + Math.max(1, shown.size()) * ROW + PAD;
	}

	private float column(Rectangle page, int c) {
		return page.x + page.width * COLUMNS[c];
	}

	@Override
	public void draw(Rectangle page, float top, float time) {
		BitmapFont f = paint.ui(1.15f, Palette.MUTED);
		float y = top - 8;
		if (shown.isEmpty()) {
			paint.centred(f, empty, page.x + page.width / 2, y - 6);
			return;
		}
		paint.text(f, "#", column(page, 0), y, true);
		paint.text(f, "Score", column(page, 1), y, true);
		paint.text(f, "Finished", column(page, 2), y, true);
		paint.text(f, campaign ? "Chapter" : "Mode", column(page, 3), y, true);
		paint.text(f, "Date", page.x + page.width - PAD, y, false);
		y = top - HEADS_H;
		float pulse = NEWEST_GLOWS.at(time);
		for (int i = 0; i < shown.size(); i++) {
			LoggedGame g = shown.get(i);
			rows[i].set(page.x + PAD / 2, y - ROW, page.width - PAD, ROW);
			if (g == newest) {
				paint.rect(rows[i].x, rows[i].y, rows[i].width, ROW, paint.faded(NEWEST, 0.10f + 0.08f * pulse));
			}
			row(page, i, g, y - 7);
			y -= ROW;
		}
	}

	private void row(Rectangle page, int i, LoggedGame g, float y) {
		Color c = rowColour(i, g);
		BitmapFont f = paint.ui(1.15f, c);
		paint.text(f, Numbers.text(i + 1), column(page, 0), y, true);
		paint.text(f, Numbers.text(g.score()), column(page, 1), y, true);
		f.setColor(g.won() ? Palette.GOLD : c);
		paint.text(f, g.won() ? "Won" : Wording.ordinal(g.place()), column(page, 2), y, true);
		if (campaign) {
			chapterAndStage(f, g, column(page, 3) - CHAPTER_LEFT, y);
		} else {
			mode(f, g, column(page, 3), y);
		}
		f.setColor(g == newest ? Palette.GOLD_LIGHT : Palette.MUTED);
		paint.text(f, g.date(), page.x + page.width - PAD, y, false);
	}

	private void chapterAndStage(BitmapFont f, LoggedGame g, float x, float y) {
		paint.batch.draw(paint.assets.emblem(g.chapter().emblem), x, y - ICON_DROP, BADGE, BADGE);
		paint.text(f, STAGES[g.stage().ordinal()], x + BADGE, y, false);
	}

	private void mode(BitmapFont f, LoggedGame g, float cx, float y) {
		Texture icon = ChipRow.sigil(paint, g.mode());
		if (icon != null) {
			paint.batch.draw(icon, cx - BADGE / 2, y - ICON_DROP, BADGE, BADGE);
		} else {
			paint.text(f, HOUSE, cx, y, true);
		}
	}

	@Override
	public void drawOver(float w, float h) {
		if (details.open()) {
			details.draw(w, h);
		}
	}

	@Override
	public boolean dismiss() {
		if (!details.open()) {
			return false;
		}
		details.close();
		return true;
	}

	@Override
	public boolean tap(float x, float y) {
		if (tapChip(x, y)) {
			list();
			return true;
		}
		int row = rowAt(x, y);
		if (row >= 0) {
			details.show(shown.get(row));
		}
		return false;
	}

	private int rowAt(float x, float y) {
		if (y >= listTop) {
			return -1;
		}
		for (int i = 0; i < shown.size(); i++) {
			if (rows[i].contains(x, y)) {
				return i;
			}
		}
		return -1;
	}

	private boolean tapChip(float x, float y) {
		int side = sides.at(x, y);
		if (side >= 0) {
			campaign = side == 0;
			return true;
		}
		if (campaign) {
			int l = lists.at(x, y);
			duels = l >= 0 ? l == 1 : duels;
			return l >= 0;
		}
		int l = levels.at(x, y);
		level = l >= 0 ? Difficulty.values()[l] : level;
		return l >= 0;
	}

	private Color rowColour(int i, LoggedGame g) {
		if (g == newest) {
			return Palette.GOLD_LIGHT;
		}
		return i == 0 ? Palette.GOLD : Palette.CREAM;
	}
}
