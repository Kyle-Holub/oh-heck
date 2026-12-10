package ohheck.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.players.Difficulty;
import ohheck.records.LoggedGame;
import ohheck.rules.GameMode;
import ohheck.ui.GameHost;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * The Hall of Fame's high scores, the ten best of each list: on the campaign side one list per chapter and stage, on
 * the custom side one per game mode (house rules being one), all levels or one. It opens on the list of the game
 * just played, that game glowing if it made the list.
 */
final class ScoresPage implements HallPage {

	private static final float ROW = 32, HEADS_H = 34, PAD = 22, BADGE = 24;
	private static final float[] COLUMNS = { 0.07f, 0.24f, 0.44f, 0.62f };
	private static final String HOUSE_RULES = "House rules", ALL_LEVELS = "All levels";
	private static final String[] STAGES = { "Table", "Final table", "Duel" };
	private static final Color NEWEST = new Color(0.97f, 0.85f, 0.56f, 1f);

	private final Painter paint;
	private final GameHost game;
	private final ChipRow sides, chapters, stages, modes, levels;
	private final List<LoggedGame> shown = new ArrayList<LoggedGame>();
	private final List<String> lastColumn = new ArrayList<String>();
	private boolean campaign = true;
	private Chapter chapter = Chapter.ONE;
	private Stage stage = Stage.TABLE;
	private GameMode mode = GameMode.CLASSIC;
	private Difficulty level;
	private LoggedGame justPlayed, newest;
	private String empty = "";

	ScoresPage(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		this.sides = new ChipRow(paint, "Campaign", "Custom games");
		this.chapters = new ChipRow(paint, chapterLabels());
		this.stages = new ChipRow(paint, STAGES);
		this.modes = new ChipRow(paint, modeLabels());
		this.levels = new ChipRow(paint, levelLabels());
	}

	static String[] chapterLabels() {
		String[] labels = new String[Chapter.values().length];
		for (Chapter c : Chapter.values()) {
			labels[c.ordinal()] = c.number() + " " + c.mode.label;
		}
		return labels;
	}

	static String[] modeLabels() {
		String[] labels = new String[GameMode.values().length];
		for (GameMode m : GameMode.values()) {
			labels[m.ordinal()] = m == GameMode.CUSTOM ? HOUSE_RULES : m.label;
		}
		return labels;
	}

	private static String[] levelLabels() {
		String[] labels = new String[Difficulty.values().length + 1];
		labels[0] = ALL_LEVELS;
		for (Difficulty d : Difficulty.values()) {
			labels[d.ordinal() + 1] = d.label;
		}
		return labels;
	}

	void highlight(LoggedGame played) {
		justPlayed = played;
	}

	@Override
	public String name() {
		return "High scores";
	}

	@Override
	public String tag() {
		return "scores";
	}

	@Override
	public void show() {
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
			chapter = g.chapter();
			stage = g.stage();
		} else {
			mode = g.mode();
			level = g.level();
		}
	}

	private Predicate<LoggedGame> chosenList() {
		if (campaign) {
			return g -> g.chapter() == chapter && g.stage() == stage;
		}
		return g -> !g.campaign() && g.mode() == mode && (level == null || g.level() == level);
	}

	private void list() {
		shown.clear();
		lastColumn.clear();
		shown.addAll(game.records().log().best(chosenList()));
		boolean houseRules = !campaign && mode == GameMode.CUSTOM;
		for (LoggedGame g : shown) {
			lastColumn.add(houseRules ? g.rules().describe() : g.date());
		}
		empty = campaign ? "No scores yet for chapter " + chapter.number() + "'s " + STAGES[stage.ordinal()].toLowerCase()
				: "No " + modeLabels()[mode.ordinal()] + " scores yet";
	}

	@Override
	public float choices(Rectangle page) {
		float drop = sides.draw(page, 0, campaign ? 0 : 1);
		if (campaign) {
			drop += chapters.draw(page, drop, chapter.ordinal());
			return drop + stages.draw(page, drop, stage.ordinal());
		}
		drop += modes.draw(page, drop, mode.ordinal());
		return drop + levels.draw(page, drop, level == null ? 0 : level.ordinal() + 1);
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
		if (!campaign) {
			paint.text(f, "Level", column(page, 3), y, true);
		}
		paint.text(f, !campaign && mode == GameMode.CUSTOM ? "Rules" : "Date", page.x + page.width - PAD, y, false);
		y = top - HEADS_H;
		float pulse = 0.5f + 0.5f * MathUtils.sin(time * 3f);
		for (int i = 0; i < shown.size(); i++) {
			LoggedGame g = shown.get(i);
			if (g == newest) {
				paint.rect(page.x + PAD / 2, y - ROW, page.width - PAD, ROW, paint.faded(NEWEST, 0.10f + 0.08f * pulse));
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
		if (!campaign) {
			paint.batch.draw(paint.assets.levelBadge[g.level().ordinal()], column(page, 3) - BADGE / 2, y - 18, BADGE, BADGE);
		}
		f.setColor(g == newest ? Palette.GOLD_LIGHT : Palette.MUTED);
		paint.text(f, lastColumn.get(i), page.x + page.width - PAD, y, false);
	}

	@Override
	public boolean tap(float x, float y) {
		if (!tapChip(x, y)) {
			return false;
		}
		list();
		return true;
	}

	private boolean tapChip(float x, float y) {
		int side = sides.at(x, y);
		if (side >= 0) {
			campaign = side == 0;
			return true;
		}
		if (campaign) {
			return tapCampaign(x, y);
		}
		int m = modes.at(x, y), l = levels.at(x, y);
		if (m >= 0) {
			mode = GameMode.values()[m];
		} else if (l >= 0) {
			level = l == 0 ? null : Difficulty.values()[l - 1];
		}
		return m >= 0 || l >= 0;
	}

	private boolean tapCampaign(float x, float y) {
		int c = chapters.at(x, y), s = stages.at(x, y);
		if (c >= 0) {
			chapter = Chapter.values()[c];
		} else if (s >= 0) {
			stage = Stage.values()[s];
		}
		return c >= 0 || s >= 0;
	}

	private Color rowColour(int i, LoggedGame g) {
		if (g == newest) {
			return Palette.GOLD_LIGHT;
		}
		return i == 0 ? Palette.GOLD : Palette.CREAM;
	}
}
