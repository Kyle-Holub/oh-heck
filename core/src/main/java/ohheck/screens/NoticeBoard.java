package ohheck.screens;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Briefing;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.House;
import ohheck.campaign.TrickShot;
import ohheck.campaign.TrickShots;
import ohheck.platform.Settings;
import ohheck.players.Player;
import ohheck.records.GameLog;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A chapter's notice board, the tavern's front room, a turn to the left of its doors, dressed in the chapter's
 * BoardLook, paper tacked up across it. The house rules down the left, the champion's rule on a card pinned beneath
 * them once Table 2 opens; in the middle the Flourishes, the chapter's puzzles, empty patches on the board until they
 * open two at a time (after Table 1 and Table 2), glowing in the champion's colour with sparks rising past them when
 * they have just opened (as the showdown's door does), then worth a seal each and stamped once solved, and a tally
 * counting the chapter's seals against the showdown's ten; down the right the roster, the regulars under the champion's
 * crest on one paper, a regular's habit pencilled in and circled beside their name once you have won two games against
 * them (a tap on the row reads it in full), and below it, once the chapter's three tables are played, the champion's
 * habit in a sealed envelope (HabitEnvelope). The first time the rule card, a habit or the envelope appears, the card
 * drops into place or the envelope drifts down, and then a popup over the board points each out (newsReady, news).
 * An arrow at the right turns to the doors.
 */
final class NoticeBoard {

	static final int PUZZLES = 4, REGULARS = 3, HABIT_WINS = 2;
	private static final float MARGIN = 18, ARROW_ROOM = Painter.SIDE_ARROW_EDGE + Painter.SIDE_ARROW_W, BOARD_PAD = 16, HEADING_ROOM = 30,
			COLUMN_GAP = 16, HOUSE_SHARE = 0.37f, PLAYERS_SHARE = 0.3f, PIN = 18, NOTE_SHADOW = 4, RULE_GAP = 9, LABEL_W = 74,
			CARD_GAP = 14, CARD_INSET = 10, CARD_PAD = 10, CARD_LABEL_ROOM = 18, CARD_TOP = 15, DROP_FROM = 36, CIRCLE_PAD_X = 10, CIRCLE_H = 26, AURA_REACH = 30, AURA_STAGGER = 0.4f;
	private static final float ROW_H = 34, ROSTER_PAD = 10, ROW_INSET = 12, ROW_RULE = 1, CREST_H = 104, CREST_BADGE = 40, GILT = 1.3f,
			ROSTER_ENVELOPE_GAP = 16,
			STRIP_H = 42, STRIP_GAP = 10, STRIP_SEAL = 26, TALLY_H = 92, STAMP_FROM = 2.8f, RIM = 2.5f, HOLE = 7, PLATE_H = 24,
			PLATE_PAD = 16;
	private static final float HEADING = 0.95f, HOUSE_TITLE = 1.0f, LABEL = 0.62f, VALUE = 0.82f, NAME = 1.0f, HINT = 0.72f, STRIP = 0.9f,
			TALLY_TITLE = 0.8f, COUNT = 1.7f, UNDER = 0.8f;
	private static final Tween DROP = Tween.over(0.45f, Ease.OUT).after(0.4f);
	private static final Tween STAMP = Tween.over(0.35f, Ease.IN).after(0.7f);
	static final Color INK = new Color(0.2f, 0.14f, 0.09f, 1), INK_FADED = new Color(0.42f, 0.34f, 0.25f, 1),
			INK_RED = new Color(0.46f, 0.1f, 0.08f, 1), GRAPHITE = new Color(0.33f, 0.33f, 0.35f, 0.9f), SHADOW = new Color(0, 0, 0, 0.35f), CHALK = new Color(0.93f, 0.92f, 0.86f, 1);
	private static final Color PALE = new Color(0.98f, 0.92f, 0.8f, 0.14f), RIM_DIRT = new Color(0.16f, 0.1f, 0.05f, 0.3f),
			PIN_HOLE = new Color(0.11f, 0.07f, 0.04f, 1);
	private static final String HOUSE = "The house", ROSTER_HEADING = "Roster", CHAMPION = "Champion", PUZZLES_HEADING = "Flourishes",
			SEAL = "+1 seal", SEALS_WON = "SEALS WON",
			SEALS_NEEDED = " open the showdown", SHOWDOWN_OPEN = "The showdown is open";

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final HallDressing dressing;
	private final HabitEnvelope envelope;
	private final Rectangle board = new Rectangle(), toDoors = new Rectangle(), tally = new Rectangle();
	private final Rectangle[] regulars = new Rectangle[REGULARS], puzzles = new Rectangle[PUZZLES];
	private final Player[] players = new Player[REGULARS];
	private final boolean[] habitKnown = new boolean[REGULARS], habitNew = new boolean[REGULARS];
	private final Rectangle card = new Rectangle();
	private final Color cardInk = new Color();
	private final Vector2 stampAt = new Vector2();
	private final Rectangle newHabits = new Rectangle(), auraBox = new Rectangle();
	private final Color aura = new Color(Color.WHITE);
	private Chapter chapter;
	private BoardLook look;
	private List<House.Rule> house;
	private House.Rule championsRule;
	private boolean stampLanded, ruleNew, envelopeNew, envelopePinned;
	private String count = "", under = "", houseTitle = "";
	private int stamping, sparkling;
	private float stampFor, newFor;

	NoticeBoard(Painter paint, HallDressing dressing) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.dressing = dressing;
		this.envelope = new HabitEnvelope(paint);
		for (int i = 0; i < REGULARS; i++) {
			regulars[i] = new Rectangle();
		}
		for (int i = 0; i < PUZZLES; i++) {
			puzzles[i] = new Rectangle();
		}
	}

	void opening(Chapter c) {
		newFor = 0;
		if (c != chapter) {
			ruleNew = false;
			envelopeNew = false;
			Arrays.fill(habitNew, false);
			chapter = c;
		}
	}

	void show(Chapter c, Campaign progress, GameLog log, Settings settings) {
		chapter = c;
		look = BoardLook.of(c);
		envelope.show(c, progress);
		house = House.posted(c).stream().map(r -> new House.Rule(r.label().toUpperCase(Locale.US), r.value(), r.mark())).toList();
		houseTitle = c.mode.label + " Oh Heck";
		House.Rule rule = House.championsRule(c, progress);
		championsRule = rule.mark() == House.Mark.SEALED ? null : new House.Rule(rule.label().toUpperCase(Locale.US), rule.value(), rule.mark());
		for (int i = 0; i < REGULARS; i++) {
			players[i] = c.rivals.at(i + 1);
			habitKnown[i] = log.winsAgainst(players[i]) >= HABIT_WINS;
			habitNew[i] |= habitKnown[i] && settings.seeFirstTime("HABIT." + players[i].id);
		}
		ruleNew |= championsRule != null && settings.seeFirstTime(c.name() + ".RULE");
		if (envelope.shown() && settings.seeFirstTime(c.name() + ".ENVELOPE")) {
			envelopeNew = true;
			envelopePinned = false;
		}
		count = progress.seals(c) + " / " + progress.maxSeals(c);
		boolean open = progress.seals(c) >= Campaign.SHOWDOWN_SEALS;
		under = open ? SHOWDOWN_OPEN : Campaign.SHOWDOWN_SEALS + SEALS_NEEDED;
		sparkling = 0;
		Color.rgb888ToColor(aura, Cosmetic.of(c).sparkle);
	}

	void sparkle(int puzzles) {
		sparkling |= puzzles;
	}

	void stamp(int puzzleSeals) {
		stamping = puzzleSeals;
		stampFor = 0;
		stampLanded = false;
	}

	void update(float dt) {
		stampFor += dt;
	}

	void watched(float dt) {
		newFor += dt;
	}

	boolean envelopeLands(Vector2 at) {
		if (!envelopeNew || envelopePinned || !envelope.pinned(newFor)) {
			return false;
		}
		envelopePinned = true;
		at.set(envelope.pinX(), envelope.pinY());
		return true;
	}

	boolean newsReady() {
		boolean arrived = envelopeNew ? envelope.arrived(newFor) : DROP.done(newFor);
		return (ruleNew || anyHabitNew() || envelopeNew) && arrived;
	}

	private boolean anyHabitNew() {
		for (boolean h : habitNew) {
			if (h) {
				return true;
			}
		}
		return false;
	}

	Briefing news() {
		List<Player> learnt = new ArrayList<Player>();
		for (int i = 0; i < REGULARS; i++) {
			if (habitNew[i]) {
				learnt.add(players[i]);
			}
		}
		Briefing b = Briefing.boardNews(chapter, ruleNew, learnt, envelopeNew);
		ruleNew = false;
		envelopeNew = false;
		Arrays.fill(habitNew, false);
		return b;
	}

	Rectangle ruleCard() {
		return card;
	}

	Rectangle newHabits() {
		return newHabits;
	}

	boolean stampLands(Vector2 at) {
		if (stamping == 0 || stampLanded || !STAMP.done(stampFor)) {
			return false;
		}
		stampLanded = true;
		at.set(stampAt);
		return true;
	}

	HabitEnvelope envelope() {
		return envelope;
	}

	Rectangle toDoors() {
		return toDoors;
	}

	Rectangle tally() {
		return tally;
	}

	Rectangle puzzle(int i) {
		return puzzles[i];
	}

	int puzzleAt(float x, float y) {
		return indexAt(puzzles, x, y);
	}

	Player playerAt(float x, float y) {
		int i = indexAt(regulars, x, y);
		return i >= 0 && habitKnown[i] ? players[i] : null;
	}

	private static int indexAt(Rectangle[] boxes, float x, float y) {
		for (int i = 0; i < boxes.length; i++) {
			if (boxes[i].contains(x, y)) {
				return i;
			}
		}
		return -1;
	}

	void draw(Campaign progress, float w, float top, float time, float arrowShown) {
		dressing.drawWall(chapter, w, top);
		board.set(MARGIN, MARGIN, w - ARROW_ROOM - 2 * MARGIN, top - 2 * MARGIN);
		paint.fade(arrowShown);
		paint.sideArrow(toDoors, true, w, top / 2, time);
		paint.fade(1);
		paint.frame(assets.panel, board.x - 6, board.y - 6, board.width + 12, board.height + 12);
		batch.draw(look.board(assets), board.x, board.y, board.width, board.height);
		float inner = board.width - 2 * BOARD_PAD - 2 * COLUMN_GAP, x = board.x + BOARD_PAD, noteTop = board.y + board.height - BOARD_PAD - HEADING_ROOM;
		float houseW = inner * HOUSE_SHARE, playersW = inner * PLAYERS_SHARE, puzzlesW = inner - houseW - playersW;
		drawHouse(x, houseW, noteTop);
		drawPuzzles(progress, x + houseW + COLUMN_GAP, puzzlesW, noteTop, time);
		drawRoster(x + houseW + puzzlesW + 2 * COLUMN_GAP, playersW, noteTop, time);
	}

	private void heading(String text, float x, float width, float noteTop) {
		float cx = x + width / 2, y = noteTop + HEADING_ROOM - 6;
		if (!look.plates()) {
			paint.centred(paint.serif(HEADING, Palette.GOLD_LIGHT), text, cx, y);
			return;
		}
		BitmapFont f = paint.serif(HEADING, INK);
		paint.glyphs.setText(f, text);
		float pw = paint.glyphs.width + 2 * PLATE_PAD;
		paint.frame(assets.plate, cx - pw / 2, y - PLATE_H / 2 - paint.glyphs.height / 2 - 1, pw, PLATE_H);
		paint.centred(f, text, cx, y);
	}

	private void note(float x, float y, float width, float height) {
		paint.rect(x + NOTE_SHADOW, y - NOTE_SHADOW, width, height, SHADOW);
		paint.frame(look.note(assets), x, y, width, height);
		fasten(look.fastener(assets), x + width / 2, y + height);
	}

	private void fasten(Texture t, float cx, float top) {
		if (t != null) {
			float w = PIN * t.getWidth() / t.getHeight();
			batch.setColor(1, 1, 1, paint.fade());
			batch.draw(t, cx - w / 2, top - PIN * 0.7f, w, PIN);
			batch.setColor(Color.WHITE);
		}
	}

	private void drawHouse(float x, float width, float noteTop) {
		heading(HOUSE, x, width, noteTop);
		float bottom = board.y + BOARD_PAD;
		note(x, bottom, width, noteTop - bottom);
		paint.centred(paint.serif(HOUSE_TITLE, INK), houseTitle, x + width / 2, noteTop - 22);
		float y = noteTop - 50;
		for (House.Rule rule : house) {
			y = drawRule(rule, x, width, y, rule.mark() == House.Mark.QUIRK ? INK_RED : INK);
		}
		if (championsRule != null) {
			drawChampionsRule(x + CARD_INSET, width - 2 * CARD_INSET, y - CARD_GAP + RULE_GAP);
		}
	}

	private void drawChampionsRule(float x, float width, float top) {
		BitmapFont value = paint.ui(VALUE, INK);
		paint.glyphs.setText(value, championsRule.value(), INK, width - 2 * CARD_PAD, Align.left, true);
		float h = paint.glyphs.height + CARD_LABEL_ROOM + CARD_TOP + CARD_PAD, in = ruleNew ? DROP.progress(newFor) : 1;
		card.set(x, top - h + DROP_FROM * (1 - in), width, h);
		paint.fade(in);
		note(card.x, card.y, card.width, card.height);
		paint.fade(1);
		float textTop = card.y + card.height - CARD_TOP;
		paint.serif(LABEL, paint.faded(INK_RED, in)).draw(batch, championsRule.label(), card.x + CARD_PAD, textTop);
		value.setColor(cardInk.set(INK).mul(1, 1, 1, in));
		value.draw(batch, championsRule.value(), card.x + CARD_PAD, textTop - CARD_LABEL_ROOM, width - 2 * CARD_PAD, Align.left, true);
	}

	private float drawRule(House.Rule rule, float x, float width, float y, Color ink) {
		float valueX = x + 14 + LABEL_W, valueW = x + width - 12 - valueX;
		float label = paint.serif(LABEL, INK_FADED).draw(batch, rule.label(), x + 14, y - 3, LABEL_W - 8, Align.left, true).height;
		float value = paint.ui(VALUE, ink).draw(batch, rule.value(), valueX, y, valueW, Align.left, true).height;
		return y - Math.max(label, value) - RULE_GAP;
	}

	private void drawRoster(float x, float width, float noteTop, float time) {
		heading(ROSTER_HEADING, x, width, noteTop);
		float rosterH = CREST_H + REGULARS * ROW_H + 2 * ROSTER_PAD, bottom = noteTop - rosterH;
		note(x, bottom, width, rosterH);
		float y = noteTop - ROSTER_PAD - CREST_H;
		drawCrest(x + width / 2, noteTop - ROSTER_PAD);
		if (anyHabitNew()) {
			newHabits.set(0, 0, 0, 0);
		}
		for (int i = 0; i < REGULARS; i++) {
			paint.rect(x + ROW_INSET, y, width - 2 * ROW_INSET, ROW_RULE, paint.faded(INK_FADED, 0.4f));
			y -= ROW_H;
			regulars[i].set(x, y, width, ROW_H);
			if (habitKnown[i]) {
				paint.pressable(regulars[i]);
			}
			drawRow(players[i].name, habitKnown[i] ? players[i].style.label : null, regulars[i]);
			if (habitNew[i]) {
				unite(newHabits, regulars[i]);
			}
		}
		if (envelope.shown()) {
			envelope.drawClosed(x + width / 2, bottom - ROSTER_ENVELOPE_GAP, time, envelopeNew ? newFor : HabitEnvelope.LANDED);
		}
	}

	private void drawCrest(float cx, float top) {
		Player champion = chapter.champion();
		float ring = CREST_BADGE * GILT, cy = top - 6 - ring / 2;
		batch.draw(assets.levelBadge[champion.level.ordinal()], cx - CREST_BADGE / 2, cy - CREST_BADGE / 2, CREST_BADGE, CREST_BADGE);
		batch.draw(assets.giltRing, cx - ring / 2, cy - ring / 2, ring, ring);
		paint.centred(paint.serif(NAME, INK), champion.name, cx, cy - ring / 2 - 8);
		paint.centred(paint.serif(HINT, INK_RED), CHAMPION, cx, cy - ring / 2 - 26);
	}

	private void drawRow(String name, String habit, Rectangle row) {
		float cy = row.y + row.height / 2;
		paint.serif(NAME, INK).draw(batch, name, row.x + ROW_INSET, cy + 8);
		if (habit == null) {
			return;
		}
		BitmapFont f = paint.ui(HINT, GRAPHITE);
		paint.glyphs.setText(f, habit);
		float right = row.x + row.width - ROW_INSET - CIRCLE_PAD_X, cw = paint.glyphs.width + 2 * CIRCLE_PAD_X;
		batch.setColor(GRAPHITE);
		batch.draw(assets.pencilCircle, right - paint.glyphs.width - CIRCLE_PAD_X, cy - CIRCLE_H / 2, cw, CIRCLE_H);
		batch.setColor(Color.WHITE);
		paint.text(f, habit, right, cy + 6, false);
	}

	private void drawPuzzles(Campaign progress, float x, float width, float noteTop, float time) {
		heading(PUZZLES_HEADING, x, width, noteTop);
		List<TrickShot> shots = TrickShots.of(chapter);
		int first = progress.firstPuzzleSeal(chapter);
		for (int i = 0; i < shots.size(); i++) {
			puzzles[i].set(x, noteTop - (i + 1) * STRIP_H - i * STRIP_GAP, width, STRIP_H);
			paint.pressable(puzzles[i]);
			drawAura(i, time);
		}
		for (int i = 0; i < shots.size(); i++) {
			if (progress.puzzleOpen(chapter, i)) {
				note(puzzles[i].x, puzzles[i].y, width, STRIP_H);
				drawStrip(shots.get(i), puzzles[i], progress.sealWon(chapter, first + i), (stamping & 1 << i) != 0);
			} else {
				drawEmptySpot(puzzles[i]);
			}
		}
		float tallyTop = noteTop - shots.size() * (STRIP_H + STRIP_GAP) - 4, tallyH = Math.min(TALLY_H, tallyTop - board.y - BOARD_PAD);
		tally.set(x + width * 0.08f, tallyTop - tallyH, width * 0.84f, tallyH);
		drawTally();
	}

	private void drawAura(int puzzle, float time) {
		if ((sparkling & 1 << puzzle) != 0) {
			Rectangle r = puzzles[puzzle];
			auraBox.set(r.x, r.y - AURA_REACH, r.width, r.height + 2 * AURA_REACH);
			paint.aura(auraBox, aura, time + puzzle * AURA_STAGGER, 1);
		}
	}

	private static void unite(Rectangle into, Rectangle r) {
		if (into.width == 0) {
			into.set(r);
		} else {
			into.merge(r);
		}
	}

	private void drawEmptySpot(Rectangle r) {
		paint.rect(r.x, r.y, r.width, r.height, PALE);
		paint.rect(r.x, r.y, r.width, RIM, RIM_DIRT);
		paint.rect(r.x, r.y + r.height - RIM, r.width, RIM, RIM_DIRT);
		paint.rect(r.x, r.y + RIM, RIM, r.height - 2 * RIM, RIM_DIRT);
		paint.rect(r.x + r.width - RIM, r.y + RIM, RIM, r.height - 2 * RIM, RIM_DIRT);
		batch.setColor(PIN_HOLE);
		batch.draw(assets.pin, r.x + r.width / 2 - HOLE / 2, r.y + r.height - HOLE - 3, HOLE, HOLE);
		batch.setColor(Color.WHITE);
	}

	private void drawTally() {
		paint.rect(tally.x + NOTE_SHADOW, tally.y - NOTE_SHADOW, tally.width, tally.height, SHADOW);
		paint.frame(look.tally(assets), tally.x, tally.y, tally.width, tally.height);
		fasten(look.fastener(assets), tally.x + tally.width / 2, tally.y + tally.height);
		float cx = tally.x + tally.width / 2, top = tally.y + tally.height;
		paint.centred(paint.serif(TALLY_TITLE, INK_RED), SEALS_WON, cx, top - 16);
		paint.centred(paint.serif(COUNT, INK), count, cx, top - 44);
		paint.centred(paint.ui(UNDER, look.brassTally() ? INK : INK_FADED), under, cx, tally.y + 16);
	}

	private void drawStrip(TrickShot shot, Rectangle r, boolean solved, boolean stamped) {
		BitmapFont f = paint.serif(STRIP, INK);
		f.draw(batch, shot.title, r.x + 14, r.y + r.height / 2 + 8);
		float sx = r.x + r.width - 14 - STRIP_SEAL / 2, sy = r.y + r.height / 2;
		float in = stamped ? STAMP.progress(stampFor) : 1;
		if (solved && in > 0) {
			float size = STRIP_SEAL * (1 + (STAMP_FROM - 1) * (1 - in));
			batch.setColor(1, 1, 1, in);
			batch.draw(assets.emblem(chapter.emblem), sx - size / 2, sy - size / 2, size, size);
			batch.setColor(Color.WHITE);
			if (stamped) {
				stampAt.set(sx, sy);
			}
			return;
		}
		paint.text(paint.ui(HINT, INK_FADED), SEAL, r.x + r.width - 12, sy + 6, false);
	}
}
