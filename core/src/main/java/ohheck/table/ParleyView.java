package ohheck.table;

import java.util.Locale;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Cosmetic;
import ohheck.parley.Parley;
import ohheck.rules.Suit;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * Draws a parley and hears its taps: the players and their seals down the left, the house's cards over yours in the middle, and
 * whatever there is to decide on the right, until sudden death clears the table (SuddenDeathView). Laid out on a sheet W by H, which shrinks to fit and sits in the middle.
 */
public final class ParleyView {

	private static final float W = 1040, H = 480, RIGHT = 890, MIDDLE = 482;
	private static final float PLACARD_X = 8, HIS_TOP = 472, YOUR_TOP = 86, SEAL = 48, SEAL_STEP = 54, SEAL_X = 33, HIS_SEALS = 362, YOUR_SEALS = 118,
			SEAL_NUMERAL = 0.5f, IN_PLAY_RING = 62;
	private static final float RAIL_X = 228, RAIL_Y = 274, RAIL_W = 508, RAIL_H = 174, RAIL_DIAMOND = 9, SAID_Y = 233, SAID_LINE = 30, SAID_TEXT = 1.35f,
			SMALL_TEXT = 1f, TITLE_TEXT = 1.1f;
	private static final float TILE_W = 132, TILE_H = 172, TILE_Y = 162, TILE_CARD_UP = 40, TILES_GAP = 12, TILE_LABEL = 28;
	private static final float BID = 60, BID_GAP = 8, BID_Y = 222, BID_NUMERAL = 0.66f, BUTTON_W = 190, BUTTON_H = 52;
	private static final float TALLY_X = 762, TALLY_STEP = 12, TALLY_Y = 426, TALLY_W = 5, TALLY_H = 36, TRUMP_X = 996, TRUMP_Y = 440, TRUMP_SIZE = 64,
			TRUMP_EMBLEM = 31;
	private static final float RULES_W = 840, RULES_H = 420, RULES_COLUMN = 196, ICON = 70, END_W = 560, END_H = 372, END_SEAL = 88, END_STEP = 102;
	private static final Color RAIL = new Color(0, 0, 0, 0.38f), RAIL_EDGE = new Color(0.72f, 0.56f, 0.27f, 0.4f), NUMERAL_OFF = new Color(0.55f, 0.52f, 0.5f, 0.6f),
			SEAL_NUMERAL_OFF = new Color(0.75f, 0.73f, 0.7f, 0.75f);
	private static final Tween PRESS = Tween.over(0.32f, Ease.IN), POPS = Tween.over(0.22f, Ease.OUT), SEAL_EACH = Tween.over(0.3f, Ease.IN);
	private static final float PRESS_FROM = 2.4f, END_FIRST = 0.35f, END_EVERY = 0.24f;
	private static final String[] RULES = { "Use each bid, 0 to 3, once. Every one you make is a seal.",
			"Build your hand. Keep the card you're shown, or take the hidden one.", "Both of you play to a house card. Best of the three takes the trick.",
			"One card each stays behind for the next round." };
	private static final String[] CARD_OF = { "Card 1 of 4", "Card 2 of 4", "Card 3 of 4", "Card 4 of 4" };
	private static final String[] SEALS_WON = { "No seals", "One seal", "Two seals", "Three seals", "All four seals!" };

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final ParleyTable table;
	private final ParleyCards cards;
	private final SuddenDeathView death;
	private final PlayerPanel panel;
	private final SeatState seat = new SeatState();
	private final VersusBanner versus;
	private VersusBanner.Sides sides;
	private final Matrix4 sheet = new Matrix4(), still = new Matrix4();
	private final Vector2 at = new Vector2(), corner = new Vector2();
	private final Rectangle keep = new Rectangle(), hidden = new Rectangle(), menu = new Rectangle(), devWin = new Rectangle(), devLevel = new Rectangle(), main = new Rectangle(), second = new Rectangle(),
			third = new Rectangle(), fourth = new Rectangle(), keepCard = new Rectangle(), hiddenCard = new Rectangle();
	private final Rectangle[] bids = new Rectangle[Parley.ROUNDS];
	private final Color tint = new Color();
	private float fit = 1;

	public ParleyView(Painter paint, ParleyTable table) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.table = table;
		cards = new ParleyCards(paint, table);
		panel = new PlayerPanel(paint);
		versus = new VersusBanner(paint);
		for (int i = 0; i < bids.length; i++) {
			float row = bids.length * BID + (bids.length - 1) * BID_GAP;
			bids[i] = new Rectangle(RIGHT - row / 2 + i * (BID + BID_GAP), BID_Y, BID, BID);
		}
		keep.set(RIGHT - TILES_GAP / 2 - TILE_W, TILE_Y, TILE_W, TILE_H);
		hidden.set(RIGHT + TILES_GAP / 2, TILE_Y, TILE_W, TILE_H);
		keepCard.set(keep.x + (TILE_W - ParleyCards.SMALL_W) / 2, TILE_Y + TILE_CARD_UP, ParleyCards.SMALL_W, ParleyCards.SMALL_H);
		hiddenCard.set(hidden.x + (TILE_W - ParleyCards.SMALL_W) / 2, TILE_Y + TILE_CARD_UP, ParleyCards.SMALL_W, ParleyCards.SMALL_H);
		menu.set(936, 8, 92, 46);
		devWin.set(836, 8, 92, 46);
		devLevel.set(736, 8, 92, 46);
		death = new SuddenDeathView(paint);
	}

	public void update(float dt) {
		death.update(table.death, dt);
		cards.arrange(keepCard, hiddenCard);
	}

	public void draw(float w, float h) {
		batch.draw(assets.table, 0, 0, w, h);
		fit = Math.min(w / W, h / H);
		corner.set((w - W * fit) / 2, (h - H * fit) / 2);
		still.set(batch.getTransformMatrix());
		if (table.death != null) {
			death.dim(table.death, w, h);
		}
		batch.setTransformMatrix(sheet.set(still).translate(corner.x, corner.y, 0).scale(fit, fit, 1));
		if (table.mode != ParleyTable.Mode.VERSUS || table.modeFor > VersusBanner.LENGTH - 1) {
			if (table.death == null) {
				drawTable();
			} else {
				death.draw(table.death);
			}
			drawButtons();
		}
		batch.setTransformMatrix(still);
		if (table.mode != ParleyTable.Mode.VERSUS && table.mode != ParleyTable.Mode.PLAYING) {
			paint.rect(0, 0, w, h, Palette.BACKDROP);
		}
		batch.setTransformMatrix(sheet);
		drawOver();
		batch.setTransformMatrix(still);
		if (table.mode == ParleyTable.Mode.VERSUS) {
			drawVersus(w, h);
		}
	}

	private void drawOver() {
		switch (table.mode) {
		case RULES -> rules();
		case PAUSED -> menuChoices();
		case OVER -> end();
		case VERSUS, PLAYING -> {
		}
		}
	}

	private void drawVersus(float w, float h) {
		if (sides == null || !sides.them().equals(table.rival.name)) {
			sides = new VersusBanner.Sides(table.rival.name, "Regular", "You", "Challenger", "Parley");
		}
		Color.rgb888ToColor(tint, Cosmetic.of(table.chapter).sparkle);
		versus.in(tint);
		versus.draw(sides, table.modeFor, w, h);
	}

	private void drawTable() {
		Parley p = table.parley;
		placard(Parley.HIM, HIS_TOP);
		placard(Parley.YOU, YOUR_TOP);
		for (int bid = 0; bid < Parley.ROUNDS; bid++) {
			seal(Parley.HIM, bid, HIS_SEALS);
			seal(Parley.YOU, bid, YOUR_SEALS);
		}
		roundsAndTrump(p);
		rail(p);
		if (p.phase() == Parley.Phase.BUILDING) {
			emptyPlaces();
		}
		boolean fighting = table.shown != null || p.phase() == Parley.Phase.LEADING || p.phase() == Parley.Phase.ANSWERING;
		if (fighting) {
			trickPlaces();
		}
		if (cards.offering()) {
			tiles(p);
		}
		cards.draw();
		words();
		decide(p);
	}

	private void drawButtons() {
		if (table.mode != ParleyTable.Mode.PLAYING) {
			return;
		}
		paint.button(menu, "Menu", assets.buttonAlt);
		if (table.devMode()) {
			paint.button(devWin, "Win", assets.button);
			paint.button(devLevel, "Tie", assets.button);
		}
	}

	private void placard(int who, float top) {
		Parley p = table.parley;
		boolean bid = p.bid(who) >= 0, yours = who == Parley.YOU;
		boolean yourChoice = cards.offering() || p.phase() == Parley.Phase.BIDDING && table.yourBid < 0;
		boolean turn = bid ? p.phase() != Parley.Phase.ROUND_OVER && table.shown == null && p.turn() == who : yours && yourChoice;
		seat.reset().named(yours ? "You" : table.rival.name).score(p.made(who)).turn(turn).cards(Parley.TRICKS);
		if (bid) {
			seat.bid(p.bid(who)).won(p.taken(who));
		}
		panel.draw(seat, PLACARD_X, top, table.time);
	}

	private void seal(int who, int bid, float y) {
		Parley p = table.parley;
		boolean spent = p.spent(who, bid), made = spent && p.madeBid(who, bid), inPlay = !spent && p.bid(who) == bid;
		boolean fresh = made && p.phase() == Parley.Phase.ROUND_OVER && p.bid(who) == bid;
		if (made && fresh && table.shown != null) {
			made = false;
			inPlay = true;
			spent = false;
		}
		float x = SEAL_X + bid * SEAL_STEP, press = fresh && made ? PRESS.progress(table.phaseFor) : 1, size = SEAL * (1 + (PRESS_FROM - 1) * (1 - press));
		float alpha = spent && !made ? 0.4f : press;
		batch.setColor(1, 1, 1, alpha);
		paint.centred(sealFace(made, inPlay), x, y, size);
		if (inPlay) {
			paint.turned(assets.giltRing, paint.box(x - IN_PLAY_RING / 2, y - IN_PLAY_RING / 2, IN_PLAY_RING, IN_PLAY_RING), table.time * 40 % 360);
		}
		batch.setColor(Color.WHITE);
		paint.numeral(bid, x, y, size * SEAL_NUMERAL, made || inPlay ? Color.WHITE : SEAL_NUMERAL_OFF);
		if (spent && !made) {
			paint.batch.setColor(Palette.RED);
			paint.turned(assets.white, paint.box(x - SEAL * 0.38f, y - 1.5f, SEAL * 0.76f, 3), 38);
			paint.batch.setColor(Color.WHITE);
		}
		if (fresh && made && press >= 1) {
			paint.glowAt(x, y, SEAL * 2.2f, paint.faded(Palette.EMBER, Math.max(0, 1 - (table.phaseFor - PRESS.end()) * 1.6f)));
		}
	}

	private Texture sealFace(boolean made, boolean inPlay) {
		if (made) {
			return assets.waxSeal;
		}
		return inPlay ? assets.waxSealGold : assets.sealLocked;
	}

	private void roundsAndTrump(Parley p) {
		for (int i = 0; i < Parley.ROUNDS; i++) {
			paint.tint(Palette.GOLD, i < p.round() ? 1 : 0.18f);
			paint.turned(assets.stroke, paint.box(TALLY_X + i * TALLY_STEP, TALLY_Y, TALLY_W, TALLY_H), i % 2 == 0 ? -2 : 1.5f);
		}
		batch.setColor(Color.WHITE);
		paint.text(paint.ui(SMALL_TEXT, Palette.MUTED), "Trump", TRUMP_X - TRUMP_SIZE / 2 - 8, TRUMP_Y + 7, false);
		paint.centred(assets.medallion, TRUMP_X, TRUMP_Y, TRUMP_SIZE);
		paint.centred(assets.emblem(p.trump()), TRUMP_X, TRUMP_Y, TRUMP_EMBLEM);
	}

	private void rail(Parley p) {
		paint.rect(RAIL_X, RAIL_Y, RAIL_W, RAIL_H, RAIL);
		for (int side = 0; side < 2; side++) {
			paint.rect(RAIL_X, RAIL_Y + side * (RAIL_H - 1), RAIL_W, 1, RAIL_EDGE);
			paint.rect(RAIL_X + side * (RAIL_W - 1), RAIL_Y, 1, RAIL_H, RAIL_EDGE);
			batch.setColor(Palette.GOLD);
			paint.turned(assets.white, paint.box(RAIL_X + side * RAIL_W - RAIL_DIAMOND / 2, RAIL_Y + RAIL_H / 2, RAIL_DIAMOND, RAIL_DIAMOND), 45);
		}
		batch.setColor(Color.WHITE);
		paint.centred(paint.serif(TITLE_TEXT, Palette.GOLD_LIGHT), "The house", MIDDLE, 470);
		for (int j = 0; j < Parley.HAND; j++) {
			if (!p.houseHas(j)) {
				slot(ParleyCards.HOUSE_X + j * ParleyCards.STEP, ParleyCards.HOUSE_Y, ParleyCards.W, ParleyCards.H, 0.3f);
			}
		}
	}

	private void slot(float x, float y, float w, float h, float alpha) {
		batch.setColor(1, 1, 1, alpha);
		batch.draw(assets.cardSlot, x, y, w, h);
		batch.setColor(Color.WHITE);
	}

	private void emptyPlaces() {
		for (int q = cards.hand().size(); q < Parley.HAND; q++) {
			slot(ParleyCards.handX(q, Parley.HAND), ParleyCards.HAND_Y, ParleyCards.W, ParleyCards.H, 0.4f);
		}
	}

	private void trickPlaces() {
		String[] names = { table.rival.name, "House", "You" };
		int[] seats = { Parley.HIM, Parley.NOBODY, Parley.YOU };
		for (int k = 0; k < names.length; k++) {
			float x = ParleyCards.TRICK_X + k * ParleyCards.TRICK_STEP;
			slot(x, ParleyCards.TRICK_Y, ParleyCards.SMALL_W, ParleyCards.SMALL_H, 0.6f);
			boolean won = table.shown != null && seats[k] == table.shown.taker();
			paint.centred(paint.ui(0.95f, won ? Palette.GOLD_LIGHT : Palette.MUTED), names[k], x + ParleyCards.SMALL_W / 2, ParleyCards.TRICK_Y + ParleyCards.SMALL_H + 24);
		}
	}

	private void tiles(Parley p) {
		paint.centred(paint.serif(1.1f, Palette.GOLD_LIGHT), CARD_OF[p.built()], RIGHT, TILE_Y + TILE_H + 28);
		for (int i = 0; i < 2; i++) {
			Rectangle r = i == 0 ? keep : hidden;
			paint.frame(assets.button, r.x, r.y, r.width, r.height);
			paint.pressable(r);
			paint.centred(paint.serif(1f, Palette.GOLD_LIGHT), i == 0 ? "Keep" : "Take hidden", r.x + r.width / 2, r.y + TILE_LABEL);
		}
		paint.art.sized(hiddenCard.width, hiddenCard.height).back(Painter.midX(hiddenCard), Painter.midY(hiddenCard), 0);
	}

	private void words() {
		Parley p = table.parley;
		if (p.phase() == Parley.Phase.ROUND_OVER && table.shown == null) {
			line(table.said, SAID_Y + SAID_LINE / 2, Palette.CREAM);
			line(table.note, SAID_Y - SAID_LINE / 2, Palette.CREAM);
			return;
		}
		String prompt = table.note.isEmpty() ? prompt(p) : table.note, over = table.note.isEmpty() ? table.said : "";
		boolean both = !over.isEmpty() && !prompt.isEmpty();
		line(over, SAID_Y + (both ? SAID_LINE / 2 : 0), Palette.CREAM);
		line(prompt, SAID_Y - (both ? SAID_LINE / 2 : 0), Palette.GOLD_LIGHT);
	}

	private void line(String s, float y, Color c) {
		if (!s.isEmpty()) {
			paint.centred(paint.ui(SAID_TEXT, c), s, MIDDLE, y);
		}
	}

	private String prompt(Parley p) {
		if (p.phase() == Parley.Phase.BIDDING) {
			return table.yourBid < 0 ? "How many tricks will you take?" : "";
		}
		if (cards.offering()) {
			return p.built() < 2 ? "Build your hand." : "";
		}
		if (!table.yourPlay()) {
			return "";
		}
		if (p.phase() == Parley.Phase.ANSWERING) {
			return "Your answer?";
		}
		if (table.pickedHouse >= 0) {
			return "Now one of yours.";
		}
		return table.pickedCard >= 0 ? "Now a house card." : "Your lead. Pick a house card.";
	}

	private void decide(Parley p) {
		if (table.shown != null) {
			if (table.shown.taker() == Parley.YOU && table.shownFor < ParleyTable.SHOW) {
				picture(assets.trickWonText, 150, 276 * POPS.progress(table.shownFor));
			}
		} else if (p.phase() == Parley.Phase.BIDDING && table.yourBid < 0) {
			makeYourBid(p);
		} else if (p.phase() == Parley.Phase.ROUND_OVER) {
			roundOver(p);
		}
	}

	private void makeYourBid(Parley p) {
		picture(assets.makeBidText, 312, 276);
		for (int b = 0; b < bids.length; b++) {
			bidButton(p, b);
		}
	}

	private void roundOver(Parley p) {
		boolean made = p.madeBid(Parley.YOU, p.bid(Parley.YOU)), last = p.round() == Parley.ROUNDS;
		picture(made ? assets.bidTricksText : assets.setText, 306, 250 * POPS.progress(table.phaseFor));
		paint.centred(paint.ui(SMALL_TEXT, Palette.MUTED), last ? "That was the last round." : "The lit cards carry over.", RIGHT, 262);
		paint.button(main.set(RIGHT - BUTTON_W / 2, 176, BUTTON_W, BUTTON_H), last ? "See seals" : "Next round", assets.button);
	}

	private void picture(Texture t, float middle, float width) {
		paint.centred(t, RIGHT, middle, width, width * t.getHeight() / t.getWidth());
	}

	private void bidButton(Parley p, int b) {
		Rectangle r = bids[b];
		boolean open = p.canBid(Parley.YOU, b);
		paint.frame(open ? assets.button : assets.buttonOff, r.x, r.y, r.width, r.height);
		if (open) {
			paint.pressable(r);
		}
		paint.numeral(b, Painter.midX(r), Painter.midY(r), BID * BID_NUMERAL, open ? Color.WHITE : NUMERAL_OFF);
	}

	private void frame(float w, float h, String title) {
		paint.frame(assets.panel, W / 2 - w / 2, H / 2 - h / 2, w, h);
		paint.centred(paint.serif(2f, Palette.GOLD_LIGHT), title, W / 2, H / 2 + h / 2 - 24);
	}

	private void rules() {
		frame(RULES_W, RULES_H, "Parley");
		Suit trump = table.parley.trump();
		String suit = trump.name().charAt(0) + trump.name().substring(1).toLowerCase(Locale.US);
		paint.centred(paint.ui(SMALL_TEXT, Palette.MUTED), suit + " are trump.", W / 2, 382);
		Texture[] icons = { assets.waxSeal, null, assets.trickIcon, assets.cardSlot };
		for (int i = 0; i < RULES.length; i++) {
			float x = W / 2 + (i - (RULES.length - 1) / 2f) * RULES_COLUMN;
			if (icons[i] == null) {
				paint.art.sized(ICON * 0.74f, ICON).back(x, 310, 0);
			} else {
				paint.centred(icons[i], x, 310, ICON * icons[i].getWidth() / icons[i].getHeight(), ICON);
			}
			BitmapFont f = paint.ui(1.05f, Palette.CREAM);
			f.draw(batch, RULES[i], x - RULES_COLUMN / 2 + 8, 262, RULES_COLUMN - 16, Align.center, true);
		}
		paint.centred(paint.ui(1.1f, Palette.GOLD), "Make more bids than " + table.rival.name + " does to win.", W / 2, 128);
		paint.button(main.set(W / 2 - BUTTON_W / 2, 46, BUTTON_W, BUTTON_H), table.explaining() ? "Back" : "Play", assets.button);
	}

	private void menuChoices() {
		paint.centred(paint.ui(1.5f, Palette.GOLD), "Paused", W / 2, 420);
		choice(main, 0, "Resume");
		choice(second, 1, "How it plays");
		choice(third, 2, "Start over");
		choice(fourth, 3, "Leave");
	}

	private void choice(Rectangle r, int i, String label) {
		r.set(W / 2 - 130, 316 - i * 70, 260, 56);
		paint.frame(i == 0 ? assets.button : assets.buttonAlt, r.x, r.y, r.width, r.height);
		paint.pressable(r);
		paint.textIn(paint.ui(1.4f, Palette.CREAM), label, r);
	}

	private void end() {
		Parley p = table.parley;
		int made = p.made(Parley.YOU);
		frame(END_W, END_H, SEALS_WON[made]);
		for (int bid = 0; bid < Parley.ROUNDS; bid++) {
			float x = W / 2 + (bid - (Parley.ROUNDS - 1) / 2f) * END_STEP, y = 298;
			boolean won = p.madeBid(Parley.YOU, bid);
			float in = won ? SEAL_EACH.progress(table.modeFor - END_FIRST - bid * END_EVERY) : 0;
			paint.centred(assets.sealLocked, x, y, END_SEAL);
			if (in > 0) {
				batch.setColor(1, 1, 1, in);
				paint.centred(assets.waxSeal, x, y, END_SEAL * (1 + (PRESS_FROM - 1) * (1 - in)));
				batch.setColor(Color.WHITE);
				paint.glowAt(x, y, END_SEAL * 1.8f, paint.faded(Palette.EMBER, 0.25f * in + 0.05f * MathUtils.sin(table.time * 2 + bid)));
			}
			paint.numeral(bid, x, y, END_SEAL * SEAL_NUMERAL, in > 0 ? Color.WHITE : SEAL_NUMERAL_OFF);
		}
		String how = table.level ? "Level at " + made + ". Sudden death decided it." : "You made " + made + ", " + table.rival.name + " made " + p.made(Parley.HIM) + ".";
		paint.centred(paint.ui(1.2f, Palette.CREAM), how, W / 2, 228);
		paint.centred(paint.ui(1.1f, Palette.GOLD), outcome(p), W / 2, 194);
		paint.centred(paint.ui(SMALL_TEXT, Palette.MUTED), "Your best is " + table.best() + " of " + Campaign.PARLEY_SEALS + " seals.", W / 2, 162);
		paint.button(main.set(W / 2 - BUTTON_W - 8, 78, BUTTON_W, BUTTON_H), "Play again", assets.button);
		paint.button(second.set(W / 2 + 8, 78, BUTTON_W, BUTTON_H), "Done", assets.buttonAlt);
	}

	private String outcome(Parley p) {
		if (p.winner() == Parley.YOU) {
			return "You won. The Final table is open.";
		}
		return table.rival.name + (table.finalTableOpen() ? " won this one." : " won. Win one to open the Final table.");
	}

	private Vector2 onSheet(float x, float y) {
		return at.set((x - corner.x) / fit, (y - corner.y) / fit);
	}

	public void touch(float x, float y) {
		if (table.death != null && table.mode == ParleyTable.Mode.PLAYING) {
			table.death.touch(onSheet(x, y));
		}
	}

	public void drag(float x, float y) {
		if (table.death != null) {
			table.death.drag(onSheet(x, y));
		}
	}

	public void tap(float x, float y) {
		onSheet(x, y);
		switch (table.mode) {
		case VERSUS -> table.afterVersus();
		case RULES -> {
			if (main.contains(at)) {
				table.playOn();
			}
		}
		case PAUSED -> tapMenu();
		case OVER -> tapEnd();
		case PLAYING -> tapTable();
		}
	}

	private void tapMenu() {
		if (main.contains(at)) {
			table.playOn();
		} else if (second.contains(at)) {
			table.explain();
		} else if (third.contains(at)) {
			table.startAgain();
		} else if (fourth.contains(at)) {
			table.leave();
		}
	}

	private void tapEnd() {
		if (main.contains(at)) {
			table.startAgain();
		} else if (second.contains(at)) {
			table.leave();
		}
	}

	private void tapTable() {
		if (menu.contains(at)) {
			table.pause();
		} else if (table.devMode() && devWin.contains(at)) {
			table.forceWin();
		} else if (table.devMode() && devLevel.contains(at)) {
			table.forceLevel();
		} else if (table.shown != null) {
			table.hurry();
		} else if (table.death == null) {
			tapPhase(table.parley);
		}
	}

	private void tapPhase(Parley p) {
		switch (p.phase()) {
		case BUILDING -> {
			if (keep.contains(at) || hidden.contains(at)) {
				table.choose(keep.contains(at));
			}
		}
		case BIDDING -> {
			for (int b = 0; b < bids.length; b++) {
				if (bids[b].contains(at)) {
					table.bid(b);
				}
			}
		}
		case LEADING, ANSWERING -> tapCards();
		case ROUND_OVER -> {
			if (main.contains(at)) {
				table.next();
			}
		}
		case LEVEL, OVER -> {
		}
		}
	}

	private void tapCards() {
		for (int j = 0; j < Parley.HAND; j++) {
			if (around(ParleyCards.HOUSE_X + j * ParleyCards.STEP, ParleyCards.HOUSE_Y).contains(at)) {
				table.tapHouse(j);
				return;
			}
		}
		int held = cards.hand().size();
		for (int q = 0; q < held; q++) {
			if (around(ParleyCards.handX(q, held), ParleyCards.HAND_Y).contains(at)) {
				table.tapCard(cards.hand().get(q));
				return;
			}
		}
	}

	private Rectangle around(float x, float y) {
		return paint.box(x - 6, y - 8, ParleyCards.STEP, ParleyCards.H + 16);
	}

	public void back() {
		switch (table.mode) {
		case PLAYING -> table.pause();
		case PAUSED -> table.playOn();
		case RULES -> table.playOn();
		case OVER -> table.leave();
		case VERSUS -> table.afterVersus();
		}
	}
}
