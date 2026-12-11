package ohheck.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;
import ohheck.players.Difficulty;
import ohheck.records.GameLog;
import ohheck.records.LoggedGame;
import ohheck.rules.GameMode;
import ohheck.ui.GameHost;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * The Hall of Fame's high scores, the ten best of each list: on the campaign side every chapter's tables in one list and
 * its duels in another, each marked with its chapter's sigil; on the custom side one per game mode (house rules being
 * one), all levels or one. It opens on the list of the game just played, that game glowing if it made the list. Tapping
 * an entry shows that game in full.
 */
final class ScoresPage implements HallPage {

	private static final float ROW = 32, HEADS_H = 34, PAD = 22, BADGE = 24;
	private static final float[] COLUMNS = { 0.07f, 0.24f, 0.44f, 0.62f };
	private static final String HOUSE_RULES = "House rules", ALL_LEVELS = "All levels";
	private static final String[] LISTS = { "Tables", "Duels" };
	private static final Color NEWEST = new Color(0.97f, 0.85f, 0.56f, 1f);

	private final Painter paint;
	private final GameHost game;
	private final ChipRow sides, lists, modes, levels;
	private final GameDetails details;
	private final List<LoggedGame> shown = new ArrayList<LoggedGame>();
	private final Rectangle[] rows = new Rectangle[GameLog.TOP];
	private boolean campaign = true, duels;
	private GameMode mode = GameMode.CLASSIC;
	private Difficulty level;
	private LoggedGame justPlayed, newest;
	private String empty = "";
	private float listTop;

	ScoresPage(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		this.sides = new ChipRow(paint, "Campaign", "Custom games");
		this.lists = new ChipRow(paint, LISTS);
		this.modes = modeChips(paint);
		this.levels = new ChipRow(paint, levelLabels());
		this.details = new GameDetails(paint);
		for (int i = 0; i < rows.length; i++) {
			rows[i] = new Rectangle();
		}
	}

	static String[] modeLabels() {
		String[] labels = new String[GameMode.values().length];
		for (GameMode m : GameMode.values()) {
			labels[m.ordinal()] = m == GameMode.CUSTOM ? HOUSE_RULES : m.label;
		}
		return labels;
	}

	static ChipRow modeChips(Painter paint, String... first) {
		GameMode[] all = GameMode.values();
		String[] labels = new String[first.length + all.length];
		Texture[] icons = new Texture[labels.length];
		System.arraycopy(first, 0, labels, 0, first.length);
		System.arraycopy(modeLabels(), 0, labels, first.length, all.length);
		for (GameMode m : all) {
			icons[first.length + m.ordinal()] = sigil(paint, m);
		}
		return new ChipRow(paint, labels, icons);
	}

	static ChipRow chapterChips(Painter paint, String... first) {
		Chapter[] all = Chapter.values();
		String[] labels = new String[first.length + all.length];
		Texture[] icons = new Texture[labels.length];
		System.arraycopy(first, 0, labels, 0, first.length);
		for (Chapter c : all) {
			labels[first.length + c.ordinal()] = c.mode.label;
			icons[first.length + c.ordinal()] = paint.assets.emblem(c.emblem);
		}
		return new ChipRow(paint, labels, icons);
	}

	private static Texture sigil(Painter paint, GameMode m) {
		for (Chapter c : Chapter.values()) {
			if (c.mode == m) {
				return paint.assets.emblem(c.emblem);
			}
		}
		return null;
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
			mode = g.mode();
			level = g.level();
		}
	}

	private Predicate<LoggedGame> chosenList() {
		if (campaign) {
			return g -> g.campaign() && g.duel() == duels;
		}
		return g -> !g.campaign() && g.mode() == mode && (level == null || g.level() == level);
	}

	private void list() {
		shown.clear();
		shown.addAll(game.records().log().best(chosenList()));
		if (campaign) {
			empty = duels ? "No duels played yet" : "No campaign tables played yet";
		} else {
			empty = "No " + modeLabels()[mode.ordinal()] + " scores yet";
		}
	}

	@Override
	public float choices(Rectangle page) {
		float drop = sides.draw(page, 0, campaign ? 0 : 1);
		if (campaign) {
			drop += lists.draw(page, drop, duels ? 1 : 0);
		} else {
			drop += modes.draw(page, drop, mode.ordinal());
			drop += levels.draw(page, drop, level == null ? 0 : level.ordinal() + 1);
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
		paint.text(f, campaign ? "Chapter" : "Level", column(page, 3), y, true);
		paint.text(f, "Date", page.x + page.width - PAD, y, false);
		y = top - HEADS_H;
		float pulse = 0.5f + 0.5f * MathUtils.sin(time * 3f);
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
		Texture icon = campaign ? paint.assets.emblem(g.chapter().emblem) : paint.assets.levelBadge[g.level().ordinal()];
		paint.batch.draw(icon, column(page, 3) - BADGE / 2, y - 18, BADGE, BADGE);
		f.setColor(g == newest ? Palette.GOLD_LIGHT : Palette.MUTED);
		paint.text(f, g.date(), page.x + page.width - PAD, y, false);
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
		int m = modes.at(x, y), l = levels.at(x, y);
		if (m >= 0) {
			mode = GameMode.values()[m];
		} else if (l >= 0) {
			level = l == 0 ? null : Difficulty.values()[l - 1];
		}
		return m >= 0 || l >= 0;
	}

	private Color rowColour(int i, LoggedGame g) {
		if (g == newest) {
			return Palette.GOLD_LIGHT;
		}
		return i == 0 ? Palette.GOLD : Palette.CREAM;
	}
}
