package ohheck.screens;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.players.Seating;
import ohheck.records.LoggedGame;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * A logged game in full, over the Hall of Fame until tapped away: where and when it was played, its rules, every seat's
 * final score in order, and your bid and tricks in each hand, gold where the bid was made.
 */
final class GameDetails {

	private static final float W = 620, PAD = 24, TITLE_H = 44, LINE = 32, CELL_H = 30, GAP = 12, NAME_X = 70;
	private static final int PER_ROW = 10;
	private static final String TAP = "Tap to close", HANDS = "Your bids and tricks";

	private record Standing(String place, String name, String score, boolean you) {
	}

	private record Hand(String text, boolean made) {
	}

	private final Painter paint;
	private final Rectangle box = new Rectangle();
	private final List<Standing> standings = new ArrayList<Standing>();
	private final List<Hand> hands = new ArrayList<Hand>();
	private String title, where, rules;
	private boolean open;

	GameDetails(Painter paint) {
		this.paint = paint;
	}

	boolean open() {
		return open;
	}

	void close() {
		open = false;
	}

	void show(LoggedGame g) {
		open = true;
		title = g.campaign() ? "Chapter " + g.chapter().numeral() + ": " + g.chapter().mode.label : ScoresPage.modeLabels()[g.mode().ordinal()];
		where = (g.campaign() ? g.stage().title : g.level().label) + ", " + g.date();
		rules = g.rules().describe();
		standings.clear();
		Integer[] seats = new Integer[g.scores().length];
		Arrays.setAll(seats, s -> s);
		Arrays.sort(seats, Comparator.comparingInt(s -> -g.scores()[s]));
		for (int s : seats) {
			standings.add(new Standing(Wording.ordinal(g.place(s)), s == Seating.YOU ? "You" : g.rivals().at(s).name,
					Numbers.text(g.scores()[s]), s == Seating.YOU));
		}
		hands.clear();
		for (int i = 0; i < g.hands(); i++) {
			hands.add(new Hand(g.bids()[i] + "/" + g.tricks()[i], g.bids()[i] == g.tricks()[i]));
		}
	}

	void draw(float w, float h) {
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		BitmapFont small = paint.ui(1.05f, Palette.CREAM);
		paint.glyphs.setText(small, rules, Palette.CREAM, W - 2 * PAD, Align.left, true);
		float rulesH = paint.glyphs.height + GAP;
		int handRows = (hands.size() + PER_ROW - 1) / PER_ROW;
		float bh = 2 * PAD + TITLE_H + LINE + rulesH + GAP + standings.size() * LINE + GAP + LINE + handRows * CELL_H + LINE;
		box.set(w / 2 - W / 2, Math.max(0, h / 2 - bh / 2), W, bh);
		paint.frame(paint.assets.panelTurn, box.x, box.y, box.width, box.height);
		float y = box.y + box.height - PAD;
		paint.serif(1.4f, Palette.GOLD).draw(paint.batch, title, box.x + PAD, y);
		y -= TITLE_H;
		paint.ui(1.05f, Palette.MUTED).draw(paint.batch, where, box.x + PAD, y);
		y -= LINE;
		small.setColor(Palette.CREAM);
		small.draw(paint.batch, rules, box.x + PAD, y, W - 2 * PAD, Align.left, true);
		y = standings(y - rulesH - GAP);
		hands(y - GAP);
		paint.text(paint.ui(0.9f, Palette.GOLD), TAP, box.x + box.width - PAD, box.y + PAD + 8, false);
	}

	private float standings(float top) {
		BitmapFont f = paint.ui(1.15f);
		float y = top;
		for (Standing s : standings) {
			f.setColor(s.you() ? Palette.GOLD_LIGHT : Palette.CREAM);
			f.draw(paint.batch, s.place(), box.x + PAD, y);
			f.draw(paint.batch, s.name(), box.x + PAD + NAME_X, y);
			paint.text(f, s.score(), box.x + box.width - PAD, y, false);
			y -= LINE;
		}
		return y;
	}

	private void hands(float top) {
		paint.ui(1.05f, Palette.MUTED).draw(paint.batch, HANDS, box.x + PAD, top);
		BitmapFont f = paint.ui(1.05f);
		float cell = (W - 2 * PAD) / PER_ROW, y = top - LINE;
		for (int i = 0; i < hands.size(); i++) {
			Hand hand = hands.get(i);
			f.setColor(hand.made() ? Palette.GOLD_LIGHT : Palette.RED);
			paint.text(f, hand.text(), box.x + PAD + cell * (i % PER_ROW + 0.5f), y - CELL_H * (i / PER_ROW), true);
		}
	}
}
