package ohheck.screens;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Briefing;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.House;
import ohheck.players.Player;
import ohheck.records.GameLog;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TipPanel;

/*
 * Chapter info, over the hall: the tavern's house rules down the left, its quirks marked with its sigil, and its
 * players down the right. A player you have beaten can be tapped for their playstyle; any other tap closes it.
 */
final class ChapterInfoView {

	private static final Tween LAYING = Tween.over(0.35f, Ease.OUT);
	private static final float GAP = 24, SPLIT = 0.615f, TOP = 50, BOTTOM = 14, PAD = 18, HEADING_ROOM = 60, LABEL_W = 170, MARK = 18, LABEL_DROP = 6,
			ROW_GAP = 16, PLAYER_H = 54, PLAYERS_TOP = 52, RISE = 30, LABEL = 0.9f, VALUE = 1.05f, HEADING = 1.2f, TAVERN = 1.6f, HINT = 0.85f;
	private static final String HOUSE = "The house", PLAYERS = "The players",
			HINT_LINE = "Win a game against a player to learn their playstyle.";

	private final Painter paint;
	private final TipPanel tips;
	private final Rectangle left = new Rectangle(), right = new Rectangle();
	private final Rectangle[] rows = { new Rectangle(), new Rectangle(), new Rectangle(), new Rectangle() };
	private final Player[] players = new Player[rows.length];
	private final boolean[] beaten = new boolean[rows.length];
	private Chapter chapter;
	private List<House.Rule> house;
	private Player reading;
	private float shownFor;

	ChapterInfoView(Painter paint) {
		this.paint = paint;
		this.tips = new TipPanel(paint);
	}

	void show(Chapter c, Campaign progress, GameLog log) {
		chapter = c;
		house = House.of(c, progress);
		reading = null;
		shownFor = 0;
		for (int i = 0; i < players.length; i++) {
			players[i] = i < players.length - 1 ? c.rivals.at(i + 1) : c.champion();
			beaten[i] = log.beaten(players[i]);
		}
	}

	boolean showing() {
		return chapter != null;
	}

	String tag() {
		return reading == null ? "info:chapter" : "info:chapter:player";
	}

	void update(float dt) {
		shownFor += dt;
	}

	void tap(float x, float y) {
		if (reading != null) {
			reading = null;
			return;
		}
		for (int i = 0; i < rows.length; i++) {
			if (beaten[i] && rows[i].contains(x, y)) {
				reading = players[i];
				return;
			}
		}
		chapter = null;
	}

	void back() {
		if (reading != null) {
			reading = null;
		} else {
			chapter = null;
		}
	}

	void draw(float w, float h) {
		float laid = LAYING.progress(shownFor), top = h - MenuChrome.HEADER_H, rise = (1 - laid) * RISE;
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		paint.centred(paint.serif(TAVERN, Palette.GOLD, laid), Briefing.tavern(chapter), w / 2, top - 22 + rise);
		float panelTop = top - TOP - rise, split = GAP + (w - 3 * GAP) * SPLIT;
		paint.fade(laid);
		left.set(GAP, BOTTOM, split - GAP, panelTop - BOTTOM);
		panel(left, HOUSE);
		drawHouse(left.x, left.width, panelTop - HEADING_ROOM);
		right.set(split + GAP, BOTTOM, w - split - 2 * GAP, panelTop - BOTTOM);
		panel(right, PLAYERS);
		drawPlayers(right.x, right.width, panelTop - PLAYERS_TOP);
		paint.fade(1f);
	}

	void drawPlaystyle(float w, float h) {
		if (reading != null) {
			tips.draw(reading.playstyle(), null, w, h);
		}
	}

	private void panel(Rectangle r, String heading) {
		paint.rect(r.x + 4, r.y + 4, r.width - 8, r.height - 8, Palette.BG);
		paint.frame(paint.assets.panel, r.x, r.y, r.width, r.height);
		paint.centred(paint.serif(HEADING, Palette.GOLD, paint.fade()), heading, r.x + r.width / 2, r.y + r.height - PAD);
	}

	private void drawHouse(float x, float width, float y) {
		float valueX = x + PAD + MARK + LABEL_W, valueW = x + width - PAD - valueX, alpha = paint.fade();
		for (House.Rule rule : house) {
			boolean quirk = rule.mark() == House.Mark.QUIRK;
			if (quirk) {
				paint.batch.setColor(1, 1, 1, alpha);
				paint.batch.draw(paint.assets.emblem(chapter.emblem), x + PAD - 4, y - MARK, MARK, MARK);
			}
			if (rule.mark() == House.Mark.SEALED) {
				paint.batch.setColor(1, 1, 1, alpha);
				paint.batch.draw(paint.assets.padlock, valueX - MARK - 6, y - MARK, MARK, MARK);
			}
			paint.batch.setColor(1, 1, 1, 1);
			paint.serif(LABEL, quirk ? Palette.GOLD : Palette.MUTED, alpha).draw(paint.batch, rule.label().toUpperCase(), x + PAD + MARK, y - LABEL_DROP);
			float drawn = paint.ui(VALUE, valueColour(rule.mark()), alpha).draw(paint.batch, rule.value(), valueX, y, valueW, Align.left, true).height;
			y -= drawn + ROW_GAP;
		}
	}

	private static Color valueColour(House.Mark mark) {
		return switch (mark) {
		case USUAL -> Palette.CREAM;
		case QUIRK -> Palette.GOLD_LIGHT;
		case SEALED -> Palette.MUTED;
		};
	}

	private void drawPlayers(float x, float width, float y) {
		for (int i = 0; i < players.length; i++) {
			rows[i].set(x + PAD, y - (i + 1) * PLAYER_H, width - 2 * PAD, PLAYER_H);
			RivalRow.draw(paint, players[i], beaten[i], rows[i]);
		}
		float hintTop = BOTTOM + PAD + 2 * paint.ui(HINT).getLineHeight();
		paint.ui(HINT, Palette.MUTED, paint.fade()).draw(paint.batch, HINT_LINE, x + PAD, hintTop, width - 2 * PAD, Align.center, true);
	}
}
