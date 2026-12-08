package ohheck.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.records.HighScores;
import ohheck.rules.GameMode;
import ohheck.ui.GameHost;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/* The Hall of Fame's high scores: custom games' best scores for each game mode, the newest one glowing. */
final class ScoresPage implements HallPage {

	private static final float ROW = 32, HEADS_H = 34, PAD = 22, BADGE = 24;
	private static final float[] COLUMNS = { 0.07f, 0.2f, 0.38f, 0.58f };

	private final Painter paint;
	private final GameHost game;
	private final ChipRow modes;
	private final List<HighScores.Entry> shown = new ArrayList<HighScores.Entry>();
	private final List<String> lastColumn = new ArrayList<String>();
	private String empty = "";
	private static final Color NEWEST = new Color(0.97f, 0.85f, 0.56f, 1f);
	private GameMode mode = GameMode.CLASSIC;
	private HighScores.Entry newest;
	private int newestAt = -1;

	ScoresPage(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		GameMode[] all = GameMode.values();
		String[] labels = new String[all.length];
		for (int i = 0; i < all.length; i++) {
			labels[i] = all[i].label;
		}
		this.modes = new ChipRow(paint, labels);
	}

	void highlight(int position) {
		newestAt = position;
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
		List<HighScores.Entry> list = game.records().highScores().entries();
		newest = newestAt >= 0 && newestAt < list.size() ? list.get(newestAt) : null;
		newestAt = -1;
		choose(newest != null ? newest.mode() : game.settings().mode());
	}

	private void choose(GameMode m) {
		mode = m;
		empty = "No " + mode.label + " high scores yet";
		shown.clear();
		lastColumn.clear();
		for (HighScores.Entry e : game.records().highScores().entries()) {
			if (e.mode() == mode) {
				shown.add(e);
				lastColumn.add(mode == GameMode.CUSTOM ? e.rules().describe() : e.date());
			}
		}
	}

	@Override
	public float choices(Rectangle page) {
		return modes.draw(page, mode.ordinal());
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
		paint.text(f, "Level", column(page, 1), y, true);
		paint.text(f, "Score", column(page, 2), y, true);
		paint.text(f, "Finished", column(page, 3), y, true);
		paint.text(f, mode == GameMode.CUSTOM ? "Rules" : "Date", page.x + page.width - PAD, y, false);
		y = top - HEADS_H;
		float pulse = 0.5f + 0.5f * MathUtils.sin(time * 3f);
		for (int i = 0; i < shown.size(); i++) {
			HighScores.Entry e = shown.get(i);
			if (e == newest) {
				paint.rect(page.x + PAD / 2, y - ROW, page.width - PAD, ROW, paint.faded(NEWEST, 0.10f + 0.08f * pulse));
			}
			row(page, i, e, y - 7);
			y -= ROW;
		}
	}

	private void row(Rectangle page, int i, HighScores.Entry e, float y) {
		Color c = rowColour(i, e);
		BitmapFont f = paint.ui(1.15f, c);
		paint.text(f, Numbers.text(i + 1), column(page, 0), y, true);
		paint.batch.draw(paint.assets.levelBadge[e.level().ordinal()], column(page, 1) - BADGE / 2, y - 18, BADGE, BADGE);
		paint.text(f, Numbers.text(e.score()), column(page, 2), y, true);
		f.setColor(e.place() == 1 ? Palette.GOLD : c);
		paint.text(f, e.place() == 1 ? "Won" : Wording.ordinal(e.place()), column(page, 3), y, true);
		f.setColor(e == newest ? Palette.GOLD_LIGHT : Palette.MUTED);
		paint.text(f, lastColumn.get(i), page.x + page.width - PAD, y, false);
	}

	@Override
	public boolean tap(float x, float y) {
		int m = modes.at(x, y);
		if (m < 0 || m == mode.ordinal()) {
			return false;
		}
		choose(GameMode.values()[m]);
		return true;
	}

	private Color rowColour(int i, HighScores.Entry e) {
		if (e == newest) {
			return Palette.GOLD_LIGHT;
		}
		return i == 0 ? Palette.GOLD : Palette.CREAM;
	}
}
