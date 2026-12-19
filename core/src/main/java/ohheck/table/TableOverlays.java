package ohheck.table;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.PracticeCoach;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.rules.Suit;
import ohheck.ui.CardArt;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/* Panels and buttons drawn over the table. */
final class TableOverlays {

	private static final float HINT_TIME = 2.2f;

	private static final float MENU_BUTTON_H = 38, BUTTON_GAP = 10, MENU_BUTTON_W = 2 * MENU_BUTTON_H + BUTTON_GAP, WATCH_ICON = 28, CHALLENGE_RING = 30,
			CHALLENGE_DIM = 0.6f;
	private static final float PAUSE_BUTTON_W = 260, PAUSE_BUTTON_H = 56, PAUSE_GAP = 14;
	private static final float HINT_H = 40, HINT_PAD = 16;

	private static final float PAUSE_LIFT = 20, PAUSED_TITLE_RISE = 36, ASK_W = 560, ASK_H = 200;
	private static final String ASK_TITLE = "Start a new game?", ASK_LINE = "You will lose all progress in this game.";
	private static final float MENU_BUTTON_Y = 10;
	private static final float HAND_END_FADE = 0.3f, HAND_END_SCALE = 0.95f;
	private static final Tween HAND_END_IN = Tween.over(HAND_END_FADE, Ease.LINEAR);
	private static final float LABEL_BIG = 2.6f, LABEL_SMALL = 1.9f, LABEL_OPPONENT = LABEL_SMALL, LABEL_BESIDE = 16,
			LABEL_SHADOW = 2;
	private static final float TRICKS_RISE = 12, TRICKS_INSET = 18, TAP_NOTE_GAP = 16;

	private final OverlayTargets targets;

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;
	private final CardArt art;
	private final BidPopup bidPopup;
	private final ScoreCard scoreCard;
	private final TrickReview review;
	private final IntPredicate legalBid = this::bidOk;
	private String hint = "";
	private float hintTime;

	private Match match;
	private final VersusBanner versus;
	private final GameEndPanels ending;
	private final TipBubble tipBubble;
	private final DealerCoin dealerCoin;
	private final DealerCards dealerCards;
	private final HalfwaySlate halfway;
	private final Stopwatch stopwatch;
	private final ChallengePopup challenge;
	private final Rectangle screen = new Rectangle();
	private List<Integer> halfwayRanked;
	private int halfwayHand = -1;

	TableOverlays(Painter paint, TableScene scene, TableLayout layout, CardArt art, OverlayTargets targets) {
		this.targets = targets;
		this.paint = paint;
		this.scene = scene;
		this.layout = layout;
		this.art = art;
		this.bidPopup = new BidPopup(paint, art);
		this.scoreCard = new ScoreCard(paint);
		this.review = new TrickReview(paint, art, scene, layout, targets);
		this.versus = new VersusBanner(paint, scene, layout);
		this.ending = new GameEndPanels(paint, scene, layout, art, targets);
		this.tipBubble = new TipBubble(paint, scene, layout, targets);
		this.dealerCoin = new DealerCoin(paint, scene, layout);
		this.dealerCards = new DealerCards(paint, scene, layout, art);
		this.halfway = new HalfwaySlate(paint, art, scene, layout);
		this.stopwatch = new Stopwatch(paint);
		this.challenge = new ChallengePopup(paint);
	}

	void setMatch(Match match) {
		this.match = match;
		ending.setMatch(match);
	}

	void hint(String s) {
		hint = s;
		hintTime = HINT_TIME;
	}

	void update(float dt) {
		hintTime -= dt;
		bidPopup.step(dt);
	}

	void drawHint() {
		if (hintTime <= 0) {
			return;
		}
		BitmapFont f = paint.ui(1.15f);
		paint.glyphs.setText(f, hint);
		float pw = paint.glyphs.width + 2 * HINT_PAD, ph = HINT_H;
		float px = (layout.w - pw) / 2, py = layout.hintY();
		paint.frame(paint.assets.panel, px, py, pw, ph);
		f.setColor(Palette.GOLD);
		paint.textIn(f, hint, paint.box(px, py, pw, ph));
	}

	void pressStopwatch() {
		challenge.hide();
		stopwatch.press();
	}

	Stopwatch.Tap tapStopwatch(float x, float y) {
		Stopwatch.Tap tap = stopwatch.tap(x, y, targets.button(OverlayTargets.Button.STOPWATCH));
		if (tap == Stopwatch.Tap.SHOWN) {
			challenge.hide();
		}
		return tap;
	}

	String stopwatchTag() {
		return stopwatch.tag();
	}

	void pressChallenge() {
		stopwatch.hide();
		challenge.press();
	}

	boolean tapChallenge(float x, float y) {
		boolean tapped = challenge.tap(x, y, targets.button(OverlayTargets.Button.CHALLENGE));
		if (tapped) {
			stopwatch.hide();
		}
		return tapped;
	}

	String challengeTag() {
		return challenge.tag();
	}

	void timePasses(float step) {
		stopwatch.update(step);
		challenge.update(step);
	}

	void drawChallenge() {
		challenge.draw(scene.challenge(), match, targets.button(OverlayTargets.Button.CHALLENGE), layout.w);
	}

	void drawStopwatch() {
		stopwatch.draw(targets.button(OverlayTargets.Button.STOPWATCH), screen.set(0, 0, layout.w, layout.h), match.clock());
	}

	void drawMenuButton() {
		Rectangle menuButton = targets.button(OverlayTargets.Button.MENU).set(layout.w - TableLayout.EDGE - MENU_BUTTON_W, MENU_BUTTON_Y, MENU_BUTTON_W, MENU_BUTTON_H);
		paint.frame(paint.assets.buttonAlt, menuButton.x, menuButton.y, menuButton.width, menuButton.height);
		BitmapFont f = paint.ui(1.2f, Palette.CREAM);
		paint.textIn(f, "Menu", menuButton);
		float above = menuButton.y + menuButton.height + BUTTON_GAP;
		Rectangle watch = targets.button(OverlayTargets.Button.STOPWATCH).set(menuButton.x + menuButton.width - MENU_BUTTON_H, above, MENU_BUTTON_H,
				MENU_BUTTON_H);
		paint.frame(paint.assets.buttonAlt, watch.x, watch.y, watch.width, watch.height);
		paint.batch.draw(paint.assets.stopwatchIcon, watch.x + (watch.width - WATCH_ICON) / 2, watch.y + (watch.height - WATCH_ICON) / 2, WATCH_ICON,
				WATCH_ICON);
		drawChallengeButton(menuButton);
		Rectangle win = targets.button(OverlayTargets.Button.FORCE_WIN);
		String dev = scene.devButton();
		if (dev != null) {
			win.set(menuButton.x - BUTTON_GAP - MENU_BUTTON_W, MENU_BUTTON_Y, MENU_BUTTON_W, MENU_BUTTON_H);
			paint.frame(paint.assets.button, win.x, win.y, win.width, win.height);
			paint.textIn(f, dev, win);
		} else {
			win.set(0, 0, 0, 0);
		}
	}

	private void drawChallengeButton(Rectangle menuButton) {
		Rectangle button = targets.button(OverlayTargets.Button.CHALLENGE);
		ChallengeView c = scene.challenge();
		if (c == null || scene.state() == TableState.GAME_OVER) {
			button.set(0, 0, 0, 0);
			return;
		}
		button.set(menuButton.x, menuButton.y + menuButton.height + BUTTON_GAP, MENU_BUTTON_H, MENU_BUTTON_H);
		paint.frame(paint.assets.buttonAlt, button.x, button.y, button.width, button.height);
		float ring = CHALLENGE_RING, rx = button.x + (button.width - ring) / 2, ry = button.y + (button.height - ring) / 2;
		paint.batch.setColor(1, 1, 1, c.met(match) ? 1 : CHALLENGE_DIM);
		paint.batch.draw(paint.assets.emblem(c.chapter.emblem), rx + ring / 4, ry + ring / 4, ring / 2, ring / 2);
		paint.batch.draw(paint.assets.giltRing, rx, ry, ring, ring);
		paint.batch.setColor(Color.WHITE);
	}

	void drawMenu() {
		float w = layout.w, h = layout.h;
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		MenuItem asking = scene.input().asking();
		if (asking != null) {
			drawAsking(w, h);
			return;
		}
		float bw = PAUSE_BUTTON_W, bh = PAUSE_BUTTON_H, gap = PAUSE_GAP;
		int shown = 0;
		for (MenuItem item : MenuItem.ALL) {
			shown += item.shownAt(scene) ? 1 : 0;
		}
		float total = shown * bh + (shown - 1) * gap;
		float top = h / 2 + total / 2 + PAUSE_LIFT;
		BitmapFont title = paint.ui(1.5f, Palette.GOLD);
		paint.text(title, "Paused", w / 2, top + PAUSED_TITLE_RISE, true);
		BitmapFont f = paint.ui(1.4f);
		int i = 0;
		for (MenuItem item : MenuItem.ALL) {
			Rectangle r = targets.menuItem(item);
			if (!item.shownAt(scene)) {
				r.set(0, 0, 0, 0);
				continue;
			}
			r.set((w - bw) / 2, top - (i + 1) * bh - i * gap, bw, bh);
			paint.frame(i == 0 ? paint.assets.button : paint.assets.buttonAlt, r.x, r.y, r.width, r.height);
			f.setColor(Palette.CREAM);
			paint.textIn(f, item.label, r);
			i++;
		}
	}

	private void drawAsking(float w, float h) {
		float px = (w - ASK_W) / 2, py = (h - ASK_H) / 2;
		paint.frame(paint.assets.panel, px, py, ASK_W, ASK_H);
		paint.centred(paint.serif(1.5f, Palette.GOLD_LIGHT), ASK_TITLE, w / 2, py + ASK_H - 34);
		paint.centred(paint.ui(1.1f, Palette.CREAM), ASK_LINE, w / 2, py + ASK_H - 84);
		float bw = PAUSE_BUTTON_W * 0.8f, by = py + 24;
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.CONFIRM), w / 2 - bw / 2 - PAUSE_GAP / 2, by, bw, 46), "New game", paint.assets.button);
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.CANCEL), w / 2 + bw / 2 + PAUSE_GAP / 2, by, bw, 46), "Cancel", paint.assets.buttonAlt);
	}

	private boolean bidOk(int b) {
		return match.isLegalBid(b) && scene.bidAllowed(b);
	}

	void refuseBid(int b) {
		bidPopup.refuse(b);
	}

	boolean refusing() {
		return bidPopup.refusing();
	}

	private static final float PICK_W = 470, PICK_H = 190, PICK_BUTTON = 82, PICK_GAP = 16, EMBLEM = 0.62f;
	static final String PICK_TITLE = "Pick trump", SUDDEN_DEATH = "Sudden death";

	void drawPickTrump() {
		float cx = layout.w / 2, py = layout.centreY() - PICK_H / 2;
		paint.frame(paint.assets.panel, cx - PICK_W / 2, py, PICK_W, PICK_H);
		paint.text(paint.serif(1.3f, Palette.GOLD_LIGHT), PICK_TITLE, cx, py + PICK_H - 34, true);
		suitButtons(cx, py + 22);
	}

	private void suitButtons(float cx, float y) {
		float x = cx - (4 * PICK_BUTTON + 3 * PICK_GAP) / 2;
		for (Suit s : Suit.values()) {
			Rectangle r = targets.suits()[s.ordinal()].set(x + s.ordinal() * (PICK_BUTTON + PICK_GAP), y, PICK_BUTTON, PICK_BUTTON);
			paint.frame(paint.assets.button, r.x, r.y, r.width, r.height);
			paint.pressable(r);
			float e = PICK_BUTTON * EMBLEM;
			paint.batch.draw(paint.assets.emblem(s), r.x + (r.width - e) / 2, r.y + (r.height - e) / 2, e, e);
		}
	}

	private static final float WIDOW_W = 470, WIDOW_H = 236, WIDOW_CARD = 0.62f, WIDOW_GAP = 0.42f, WIDOW_RAISE = 0.18f, CHOSEN_RIM = 5;
	static final String WIDOW_TITLE = "The widow", WIDOW_HELP = "Tap one, then a card of yours to swap", KEEP = "Keep my hand";

	void drawWidow() {
		float cx = layout.w / 2, py = layout.centreY() - WIDOW_H / 2 + 10;
		paint.frame(paint.assets.panel, cx - WIDOW_W / 2, py, WIDOW_W, WIDOW_H);
		paint.text(paint.serif(1.3f, Palette.GOLD_LIGHT), WIDOW_TITLE, cx, py + WIDOW_H - 30, true);
		float cw = TableLayout.handCardW() * WIDOW_CARD, ch = TableLayout.handCardH() * WIDOW_CARD, top = py + WIDOW_H - 60;
		placeWidowCards(cx, top, cw, ch);
		for (int i = 0; i < 2; i++) {
			Rectangle r = targets.widowCard(i);
			art.sized(cw, ch).shadow(r.x, r.y, 3);
			art.sized(cw, ch).flip(match.widow().get(i), r.x, r.y, 1);
			paint.pressable(r);
		}
		paint.text(paint.ui(0.85f, Palette.CREAM), WIDOW_HELP, cx, top - ch - 14, true);
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.KEEP_HAND), cx, py + 14, 200, 40), KEEP, paint.assets.buttonAlt);
	}

	private void placeWidowCards(float cx, float top, float cw, float ch) {
		Rectangle[] cards = targets.widowCards();
		int chosen = targets.widowChoice();
		for (int i = 0; i < cards.length; i++) {
			float x = cx + (i == 0 ? -cw * WIDOW_GAP / 2 - cw : cw * WIDOW_GAP / 2);
			Rectangle r = cards[i].set(x, top - ch + (chosen == i ? cw * WIDOW_RAISE : 0), cw, ch);
			if (chosen == i) {
				paint.frame(paint.assets.panelTurn, r.x - CHOSEN_RIM, r.y - CHOSEN_RIM, r.width + 2 * CHOSEN_RIM, r.height + 2 * CHOSEN_RIM);
			}
		}
	}

	void drawBidPanel() {
		bidPopup.draw(layout.w / 2, layout.centreY(), match.handSize(), legalBid, targets.bids());
	}

	void drawTip(PracticeCoach.Tip tip) {
		tipBubble.draw(tip, match, ending.ranked());
	}

	void drawDealerPick(float t) {
		if (scene.flow().pick().coin()) {
			dealerCoin.draw(t, match);
		} else {
			dealerCards.draw(t, match);
		}
	}

	void drawHandEnd(float t) {
		float a = HAND_END_IN.progress(t);
		art.art(match.madeBid(Seating.YOU) ? paint.assets.bidTricksText : paint.assets.setText, layout.centreX(),
				layout.centreY(), HAND_END_SCALE, a);
		drawHandLabels(0f, a);
	}

	void drawHandLabels(float drop, float alpha) {
		for (int seat = 0; seat < match.players(); seat++) {
			if (seat == Seating.YOU && drop <= 0) {
				continue;
			}
			boolean made = match.madeBid(seat);
			String s = Wording.handResult(made);
			float scale, x, y, a = alpha;
			if (seat == Seating.YOU) {
				float p = Ease.OUT.apply(drop);
				BitmapFont f = paint.serif(LABEL_BIG);
				paint.glyphs.setText(f, s);
				float sx = layout.w / 2 - paint.glyphs.width / 2, sy = layout.centreY() + paint.glyphs.height / 2;
				f = paint.serif(LABEL_SMALL);
				paint.glyphs.setText(f, s);
				float ex = layout.panelX(Seating.YOU) + TableLayout.PANEL_W + LABEL_BESIDE;
				float ey = layout.panelTop(Seating.YOU) - TableLayout.PANEL_H / 2 + paint.glyphs.height / 2;
				scale = MathUtils.lerp(LABEL_BIG, LABEL_SMALL, p);
				x = MathUtils.lerp(sx, ex, p);
				y = MathUtils.lerp(sy, ey, p);
				a *= MathUtils.clamp(drop * 3f, 0, 1);
			} else {
				scale = LABEL_OPPONENT;
				paint.glyphs.setText(paint.serif(scale), s);
				Vector2 o = layout.fanOrigin(seat);
				x = layout.spot(seat) == 3 ? o.x - paint.glyphs.width : o.x;
				y = o.y + TableLayout.backH() / 2 + paint.glyphs.height / 2;
			}
			BitmapFont f = paint.serif(scale);
			f.setColor(0f, 0f, 0f, 0.8f * a);
			f.draw(paint.batch, s, x + LABEL_SHADOW, y - LABEL_SHADOW);
			Color c = made ? Palette.GOLD : Palette.RED;
			f.setColor(c.r, c.g, c.b, a);
			f.draw(paint.batch, s, x, y);
		}
	}

	void drawHandResults(float t) {
		float py = scoreCard.draw(layout.w / 2, layout.centreY(), match.suddenDeath() ? SUDDEN_DEATH : Wording.handResults(match.handIndex() + 1), resultRows(), t);
		float right = layout.w / 2 + ScoreCard.W / 2 - TRICKS_INSET;
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.TRICKS), right - TRICKS_W / 2, py + TRICKS_RISE, TRICKS_W, TRICKS_H), TRICKS, paint.assets.buttonAlt);
		BitmapFont s = paint.ui(1f, Palette.GOLD);
		Rectangle win = targets.button(OverlayTargets.Button.FORCE_WIN);
		Rectangle leftmost = win.width > 0 ? win : targets.button(OverlayTargets.Button.STOPWATCH);
		paint.glyphs.setText(s, TAP_NOTE);
		paint.text(s, TAP_NOTE, leftmost.x - TAP_NOTE_GAP, leftmost.y + (leftmost.height + paint.glyphs.height) / 2, false);
	}

	void drawShotOver(float t) {
		ShotGuide g = scene.shot();
		boolean made = g.solved();
		float a = SHOT_IN.progress(t), settle = Math.min(1, t / SHOT_OVER_SETTLE);
		float wobble = made ? 0 : MathUtils.sin(t * 22) * SHOT_WOBBLE * (1 - settle);
		float px = layout.w / 2 - SHOT_W / 2, py = layout.centreY() - SHOT_H / 2;
		float mid = g.line().isEmpty() ? py + SHOT_H / 2 + 14 : py + SHOT_H - 36;
		paint.rect(px + SHOT_INSET, py + SHOT_INSET, SHOT_W - 2 * SHOT_INSET, SHOT_H - 2 * SHOT_INSET, paint.faded(Palette.BG, a));
		paint.fade(a);
		paint.frame(paint.assets.panel, px, py, SHOT_W, SHOT_H);
		paint.fade(1f);
		paint.centred(paint.serif(1.6f + 0.4f * (1 - a), made ? Palette.GOLD_LIGHT : Palette.RED, a), g.title(), layout.w / 2 + wobble, mid);
		paint.centred(paint.ui(1.0f, Palette.CREAM, a), g.line(), layout.w / 2, py + 36);
		float by = py - SHOT_BUTTON_GAP - SHOT_BUTTON_H, step = SHOT_BUTTON_W + SHOT_BUTTON_GAP;
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.TRICKS), layout.w / 2 - step, by, SHOT_BUTTON_W, SHOT_BUTTON_H), TRICKS, paint.assets.buttonAlt);
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.SHOT_BACK), layout.w / 2, by, SHOT_BUTTON_W, SHOT_BUTTON_H), CHAPTER, paint.assets.buttonAlt);
		String again = made ? CHAPTER : TRY_AGAIN;
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.SHOT_AGAIN), layout.w / 2 + step, by, SHOT_BUTTON_W, SHOT_BUTTON_H), again, paint.assets.button);
	}

	void drawHalfway(float t) {
		if (halfwayHand != match.handIndex()) {
			halfwayHand = match.handIndex();
			halfwayRanked = ending.ranked();
		}
		halfway.draw(match, halfwayRanked, t);
	}

	void drawTrickReview() {
		if (targets.review() != OverlayTargets.REVIEW_CLOSED) {
			review.draw();
		}
	}

	private static final String TAP_NOTE = "Tap to continue", TRICKS = "Tricks", TRY_AGAIN = "Try again", CHAPTER = "Chapter";
	static final float SHOT_OVER_SETTLE = 0.8f;
	private static final float SHOT_W = 660, SHOT_H = 112, SHOT_INSET = 4, SHOT_WOBBLE = 12, SHOT_BUTTON_W = 170, SHOT_BUTTON_H = 40,
			SHOT_BUTTON_GAP = 16;
	private static final Tween SHOT_IN = Tween.over(0.4f, Ease.OUT);
	private static final float TRICKS_W = 104, TRICKS_H = 36;

	private final List<ScoreCard.Row> resultRows = new ArrayList<ScoreCard.Row>();
	private Match resultsOf;
	private int resultsHand = -1;

	private List<ScoreCard.Row> resultRows() {
		if (resultsOf != match || resultsHand != match.handIndex()) {
			resultsOf = match;
			resultsHand = match.handIndex();
			resultRows.clear();
			for (int seat : ending.ranked()) {
				resultRows.add(new ScoreCard.Row(match.placeOf(seat), scene.cast().name(seat), match.madeBid(seat), match.bid(seat),
						match.tricksWon(seat), match.lastHandPoints(seat), match.doubledLastHand(seat), match.paidForBagsLastHand(seat), match.score(seat)));
			}
		}
		return resultRows;
	}

	void drawVersus(float since) {
		versus.draw(since);
	}


	void drawGameOver(boolean newBest, float since) {
		ending.drawGameOver(newBest, since);
	}

	GameEndPanels ending() {
		return ending;
	}
}
