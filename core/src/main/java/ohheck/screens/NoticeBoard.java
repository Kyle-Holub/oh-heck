package ohheck.screens;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import com.badlogic.gdx.graphics.Color;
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

/*
 * A chapter's notice board, the tavern's front room, a turn to the left of its doors, on the wall they stand in, dressed in the
 * chapter's BoardLook, paper tacked up across it. The house rules down the left, the champion's rule on a card pinned beneath
 * them once Table 2 opens; in the middle the Flourishes, the chapter's puzzles, empty patches on the board until they
 * open two at a time (after Table 1 and Table 2), glowing in the champion's colour with sparks rising past them when
 * they have just opened (as the showdown's door does), then worth a seal each and stamped once solved, and a tally
 * counting the chapter's seals against what the showdown asks; down the right the Roster, and below it, once the
 * chapter's three tables are played, the champion's habit in a sealed envelope (HabitEnvelope). The first time the rule card, a habit or the envelope appears, the card
 * drops into place or the envelope drifts down, and then a popup over the board points each out (newsReady, news).
 * An arrow at the right turns to the doors.
 */
final class NoticeBoard {

	private static final int PUZZLES = 4;
	private static final float MARGIN = 18, ARROW_ROOM = Painter.SIDE_ARROW_EDGE + Painter.SIDE_ARROW_W, FRAME = 6, BOARD_PAD = 16, LAMP_Y = 0.6f, LAMP_W = 1.7f, LAMP_H = 2.4f,
			COLUMN_GAP = 16, HOUSE_SHARE = 0.37f, ROSTER_SHARE = 0.3f, ENVELOPE_GAP = 12;

	private static final float HOUSE_TITLE_SIZE = 1.0f, HOUSE_TITLE_DOWN = 22, RULES_DOWN = 50, RULE_GAP = 9, RULE_LEFT = 14, RULE_RIGHT = 12,
			LABEL_W = 74, LABEL_WRAPS = LABEL_W - 8, LABEL_DOWN = 3, LABEL_SIZE = 0.62f, VALUE_SIZE = 0.82f;
	private static final float CARD_GAP = 14, CARD_INSET = 10, CARD_PAD = 10, CARD_LABEL_ROOM = 18, CARD_TOP = 15, DROP_FROM = 36;
	private static final Tween DROP = Tween.over(0.45f, Ease.OUT).after(0.4f);

	private static final float STRIP_H = 42, STRIP_GAP = 10, STRIP_PAD = 14, STRIP_SIZE = 0.9f, STRIP_SEAL = 26, REWARD_SIZE = 0.72f, REWARD_PAD = 12;
	private static final float RIM = 2.5f, HOLE = 7, HOLE_DOWN = 3, AURA_REACH = 30, AURA_STAGGER = 0.4f;
	private static final Color PALE = new Color(0.98f, 0.92f, 0.8f, 0.14f), RIM_DIRT = new Color(0.16f, 0.1f, 0.05f, 0.3f),
			PIN_HOLE = new Color(0.11f, 0.07f, 0.04f, 1);

	private static final float TALLY_H = 92, TALLY_SHARE = 0.84f, TALLY_GAP = 4, TALLY_TITLE_SIZE = 0.8f, TALLY_TITLE_DOWN = 16, COUNT_SIZE = 1.7f,
			COUNT_DOWN = 44, UNDER_SIZE = 0.8f, UNDER_UP = 16;
	private static final String HOUSE = "The house", PUZZLES_HEADING = "Flourishes", SEAL = "+1 seal", SEALS_WON = "SEALS WON",
			SEALS_NEEDED = " open the showdown", SHOWDOWN_OPEN = "The showdown is open";

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final BoardPaper paper;
	private final Roster roster;
	private final HabitEnvelope envelope;
	private final Rectangle board = new Rectangle(), toDoors = new Rectangle(), tally = new Rectangle();
	private final Rectangle[] puzzles = new Rectangle[PUZZLES];
	private final Rectangle card = new Rectangle(), auraBox = new Rectangle(), area = new Rectangle();
	private final Color aura = new Color(Color.WHITE);
	private final Stamp stamp = new Stamp();
	private Chapter chapter;
	private BoardLook look;
	private List<House.Rule> house;
	private House.Rule championsRule;
	private boolean ruleNew, envelopeNew, envelopePinned;
	private String count = "", under = "", houseTitle = "";
	private int sparkling;
	private float newFor;

	NoticeBoard(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.paper = new BoardPaper(paint);
		this.roster = new Roster(paint, paper);
		this.envelope = new HabitEnvelope(paint);
		for (int i = 0; i < PUZZLES; i++) {
			puzzles[i] = new Rectangle();
		}
	}

	void opening(Chapter c) {
		newFor = 0;
		if (c != chapter) {
			ruleNew = false;
			envelopeNew = false;
			roster.seen();
			chapter = c;
		}
	}

	void show(Chapter c, Campaign progress, GameLog log, Settings settings) {
		chapter = c;
		look = BoardLook.of(c);
		paper.dress(look);
		roster.show(c, log, settings);
		envelope.show(c, progress);
		house = House.posted(c).stream().map(NoticeBoard::inCapitals).collect(Collectors.toList());
		houseTitle = c.mode.label + " Oh Heck";
		House.Rule rule = House.championsRule(c, progress);
		championsRule = rule.mark() == House.Mark.SEALED ? null : inCapitals(rule);
		ruleNew |= championsRule != null && settings.seeFirstTime(c.name() + ".RULE");
		if (envelope.shown() && settings.seeFirstTime(c.name() + ".ENVELOPE")) {
			envelopeNew = true;
			envelopePinned = false;
		}
		count = progress.seals(c) + " / " + Campaign.maxSeals(c);
		boolean open = progress.enoughSeals(c);
		under = open ? SHOWDOWN_OPEN : c.showdownSeals + SEALS_NEEDED;
		sparkling = 0;
		Color.rgb888ToColor(aura, Cosmetic.of(c).sparkle);
	}

	private static House.Rule inCapitals(House.Rule rule) {
		return new House.Rule(rule.label().toUpperCase(Locale.US), rule.value(), rule.mark());
	}

	void sparkle(int puzzles) {
		sparkling |= puzzles;
	}

	Stamp stamp() {
		return stamp;
	}

	void update(float dt) {
		stamp.update(dt);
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
		return (ruleNew || roster.anyHabitNew() || envelopeNew) && arrived;
	}

	Briefing news() {
		Briefing b = Briefing.boardNews(chapter, ruleNew, roster.newlyLearnt(), envelopeNew);
		ruleNew = false;
		envelopeNew = false;
		roster.seen();
		return b;
	}

	Rectangle ruleCard() {
		return card;
	}

	Rectangle newHabits() {
		return roster.newHabits();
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
		for (int i = 0; i < PUZZLES; i++) {
			if (puzzles[i].contains(x, y)) {
				return i;
			}
		}
		return -1;
	}

	Player playerAt(float x, float y) {
		return roster.playerAt(x, y);
	}

	void draw(Campaign progress, float w, float top, float time, float arrowShown) {
		drawWall(w, top);
		board.set(MARGIN, MARGIN, w - ARROW_ROOM - 2 * MARGIN, top - 2 * MARGIN);
		paint.fade(arrowShown);
		paint.sideArrow(toDoors, true, w, top / 2, time);
		paint.fade(1);
		paint.frame(assets.panel, board.x - FRAME, board.y - FRAME, board.width + 2 * FRAME, board.height + 2 * FRAME);
		batch.draw(look.board(assets), board.x, board.y, board.width, board.height);
		float inner = board.width - 2 * BOARD_PAD - 2 * COLUMN_GAP, houseW = inner * HOUSE_SHARE, rosterW = inner * ROSTER_SHARE;
		float puzzlesW = inner - houseW - rosterW, notesTop = board.y + board.height - BOARD_PAD - BoardPaper.HEADING_ROOM;
		float houseX = board.x + BOARD_PAD, puzzlesX = houseX + houseW + COLUMN_GAP, rosterX = puzzlesX + puzzlesW + COLUMN_GAP;
		drawHouse(houseX, houseW, notesTop);
		drawPuzzles(progress, puzzlesX, puzzlesW, notesTop, time);
		float rosterBottom = roster.draw(rosterX, rosterW, notesTop);
		if (envelope.shown()) {
			envelope.drawClosed(rosterX + rosterW / 2, rosterBottom - ENVELOPE_GAP, time, envelopeNew ? newFor : HabitEnvelope.LANDED);
		}
	}

	private void drawWall(float w, float top) {
		Hall.drawWall(paint, assets.hall(chapter).wall.get(), area.set(0, 0, w, top), Hall.FLOOR_H);
		batch.setColor(Color.WHITE);
		paint.centred(assets.lampShade, w / 2, top * LAMP_Y, w * LAMP_W, top * LAMP_H);
	}

	private void drawHouse(float x, float width, float notesTop) {
		paper.heading(HOUSE, x + width / 2, notesTop);
		float bottom = board.y + BOARD_PAD;
		paper.note(paint.box(x, bottom, width, notesTop - bottom));
		paint.centred(paint.serif(HOUSE_TITLE_SIZE, BoardPaper.INK), houseTitle, x + width / 2, notesTop - HOUSE_TITLE_DOWN);
		float y = notesTop - RULES_DOWN;
		for (House.Rule rule : house) {
			y = drawRule(rule, x, width, y, rule.mark() == House.Mark.QUIRK ? BoardPaper.INK_RED : BoardPaper.INK);
		}
		if (championsRule != null) {
			drawChampionsRule(x + CARD_INSET, width - 2 * CARD_INSET, y - CARD_GAP + RULE_GAP);
		}
	}

	private void drawChampionsRule(float x, float width, float top) {
		BitmapFont value = paint.ui(VALUE_SIZE, BoardPaper.INK);
		paint.glyphs.setText(value, championsRule.value(), BoardPaper.INK, width - 2 * CARD_PAD, Align.left, true);
		float h = paint.glyphs.height + CARD_LABEL_ROOM + CARD_TOP + CARD_PAD, in = ruleNew ? DROP.progress(newFor) : 1;
		card.set(x, top - h + DROP_FROM * (1 - in), width, h);
		paint.fade(in);
		paper.note(card);
		paint.fade(1);
		float textTop = card.y + card.height - CARD_TOP;
		paint.serif(LABEL_SIZE, paint.faded(BoardPaper.INK_RED, in)).draw(batch, championsRule.label(), card.x + CARD_PAD, textTop);
		value.setColor(paint.faded(BoardPaper.INK, in));
		value.draw(batch, championsRule.value(), card.x + CARD_PAD, textTop - CARD_LABEL_ROOM, width - 2 * CARD_PAD, Align.left, true);
	}

	private float drawRule(House.Rule rule, float x, float width, float y, Color ink) {
		float labelX = x + RULE_LEFT, valueX = labelX + LABEL_W, valueW = x + width - RULE_RIGHT - valueX;
		BitmapFont labels = paint.serif(LABEL_SIZE, BoardPaper.INK_FADED);
		float label = labels.draw(batch, rule.label(), labelX, y - LABEL_DOWN, LABEL_WRAPS, Align.left, true).height;
		float value = paint.ui(VALUE_SIZE, ink).draw(batch, rule.value(), valueX, y, valueW, Align.left, true).height;
		return y - Math.max(label, value) - RULE_GAP;
	}

	private void drawPuzzles(Campaign progress, float x, float width, float notesTop, float time) {
		paper.heading(PUZZLES_HEADING, x + width / 2, notesTop);
		List<TrickShot> shots = TrickShots.of(chapter);
		int first = progress.firstPuzzleSeal(chapter);
		for (int i = 0; i < shots.size(); i++) {
			puzzles[i].set(x, notesTop - (i + 1) * STRIP_H - i * STRIP_GAP, width, STRIP_H);
			paint.pressable(puzzles[i]);
			drawAura(i, time);
		}
		for (int i = 0; i < shots.size(); i++) {
			if (progress.puzzleOpen(chapter, i)) {
				paper.note(puzzles[i]);
				drawStrip(shots.get(i), i, progress.sealWon(chapter, first + i));
			} else {
				drawEmptySpot(puzzles[i]);
			}
		}
		float tallyTop = notesTop - shots.size() * (STRIP_H + STRIP_GAP) - TALLY_GAP, tallyH = Math.min(TALLY_H, tallyTop - board.y - BOARD_PAD);
		tally.set(x + width * (1 - TALLY_SHARE) / 2, tallyTop - tallyH, width * TALLY_SHARE, tallyH);
		drawTally();
	}

	private void drawAura(int puzzle, float time) {
		if ((sparkling & 1 << puzzle) != 0) {
			Rectangle r = puzzles[puzzle];
			auraBox.set(r.x, r.y - AURA_REACH, r.width, r.height + 2 * AURA_REACH);
			paint.aura(auraBox, aura, time + puzzle * AURA_STAGGER, 1);
		}
	}

	private void drawEmptySpot(Rectangle r) {
		paint.rect(r.x, r.y, r.width, r.height, PALE);
		paint.rect(r.x, r.y, r.width, RIM, RIM_DIRT);
		paint.rect(r.x, r.y + r.height - RIM, r.width, RIM, RIM_DIRT);
		paint.rect(r.x, r.y + RIM, RIM, r.height - 2 * RIM, RIM_DIRT);
		paint.rect(r.x + r.width - RIM, r.y + RIM, RIM, r.height - 2 * RIM, RIM_DIRT);
		batch.setColor(PIN_HOLE);
		batch.draw(assets.pin, r.x + r.width / 2 - HOLE / 2, r.y + r.height - HOLE - HOLE_DOWN, HOLE, HOLE);
		batch.setColor(Color.WHITE);
	}

	private void drawTally() {
		paper.tally(tally);
		float cx = tally.x + tally.width / 2, top = tally.y + tally.height;
		paint.centred(paint.serif(TALLY_TITLE_SIZE, BoardPaper.INK_RED), SEALS_WON, cx, top - TALLY_TITLE_DOWN);
		paint.centred(paint.serif(COUNT_SIZE, BoardPaper.INK), count, cx, top - COUNT_DOWN);
		paint.centred(paint.ui(UNDER_SIZE, look.brassTally() ? BoardPaper.INK : BoardPaper.INK_FADED), under, cx, tally.y + UNDER_UP);
	}

	private void drawStrip(TrickShot shot, int puzzle, boolean solved) {
		Rectangle r = puzzles[puzzle];
		float middle = r.y + r.height / 2, right = r.x + r.width, pressed = stamp.pressed(puzzle);
		paint.serif(STRIP_SIZE, BoardPaper.INK).draw(batch, shot.title, r.x + STRIP_PAD, middle + 8);
		if (solved && pressed > 0) {
			drawStripSeal(puzzle, right - STRIP_PAD - STRIP_SEAL / 2, middle, pressed);
		} else {
			paint.text(paint.ui(REWARD_SIZE, BoardPaper.INK_FADED), SEAL, right - REWARD_PAD, middle + 6, false);
		}
	}

	private void drawStripSeal(int puzzle, float x, float y, float pressed) {
		batch.setColor(1, 1, 1, pressed);
		paint.centred(assets.emblem(chapter.emblem), x, y, Stamp.size(STRIP_SEAL, pressed));
		batch.setColor(Color.WHITE);
		if (stamp.marks(puzzle)) {
			stamp.landAt(x, y);
		}
	}
}
