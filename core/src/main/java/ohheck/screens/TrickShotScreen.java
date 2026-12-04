package ohheck.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.TrickShot;
import ohheck.campaign.TrickShotPlay;
import ohheck.campaign.TrickShots;
import ohheck.fx.Sparks;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.rules.Suit;
import ohheck.table.BidPopup;
import ohheck.table.PlayerPanel;
import ohheck.table.SeatState;
import ohheck.ui.Assets;
import ohheck.ui.BaseScreen;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Palette;

/*
 * A trick shot: every hand face up around the table, the others named by where they sit (Left, Across, Right) but
 * the champion, named in brackets, and the goal in the header. Its title, lesson and
 * goal pop up on the felt when it opens and stay until tapped away. It ends on a panel saying whether the shot was
 * made (a missed one with its lesson again, the last of a chapter's shots with a word that the champion's game is
 * learned), and Review steps through its tricks one by one. Back returns to the chapter's trick shots. Naming the trump and swapping with the widow have their own panels in
 * the middle of the felt. Every card glides to where it belongs: from a hand into the trick, and from a finished
 * trick, after a moment, to its winner. The others reply one card at a time; nothing can be tapped while a trick is
 * being gathered.
 */
public class TrickShotScreen extends BaseScreen {

	private static final float YOURS = 1.1f, THEIRS = 0.88f, TRICK = 0.85f, PILE = 0.3f;
	private static final float OTHER_STEP = 0.55f, TRICK_HOLD = 0.8f, GATHER = 0.35f;
	private static final float TOP_HAND_Y = 320, SIDE_HAND_DROP = 20, TRICK_DROP = 24, LABEL_GAP = 16, LIFT = 10;
	private static final float BUTTON_W = 170, BUTTON_H = 40, PLACARD_H = 64, PLACARD_PAD = 9, PLACARD_MIN_W = 104,
			TARGET_FADE = 0.55f;
	private static final float INTRO_W = 660, INTRO_H = 196, END_H = 112, REVIEW_GAP = 30, PANEL_INSET = 4;
	private static final float PANEL_W = 330, PICK_H = 136, PICK_BUTTON = 62, PICK_GAP = 12, PICK_EMBLEM = 0.62f,
			WIDOW_H = 176, WIDOW_CARD = 0.7f, WIDOW_GAP = 20, WIDOW_RAISE = 6, KEEP_W = 196, KEEP_H = 36;
	private static final String[] POSITIONS = { "You", "Left", "Across", "Right" };
	private static final String DOUBLED = "x2", PICK_TITLE = "Name the trump", WIDOW_TITLE = "The widow",
			WIDOW_HELP = "Tap one, then a card of yours", KEEP = "Keep my hand", TAP = "Tap to continue", MADE = "Shot made!",
			MISSED = "Not this time", REVIEW = "Review", REVIEW_HELP = "Tap for the next trick", ALL_MADE = "Every shot made!";
	private static final Tween BANNER_IN = Tween.over(0.4f, Ease.OUT),
			INTRO_IN = Tween.over(0.3f, Ease.OUT), INTRO_OUT = Tween.over(0.5f, Ease.IN);

	private final MenuChrome chrome = new MenuChrome(paint);
	private final String[] seatNames = new String[Seating.SEATS];
	private final PlayerPanel panel = new PlayerPanel(paint);
	private final IntPredicate legalBid = b -> this.play.match().isLegalBid(b);
	private final BidPopup bidPopup;
	private final SeatState placardState = new SeatState();
	private final CardArt art;
	private final Sparks sparks = new Sparks();
	private final Rectangle backButton = new Rectangle(), restartButton = new Rectangle(), keepButton = new Rectangle();
	private final Rectangle[] suitRects = new Rectangle[Suit.values().length], widowRects = { new Rectangle(), new Rectangle() };
	private final List<Rectangle> handRects = new ArrayList<Rectangle>(), bidRects = new ArrayList<Rectangle>();
	private final CardGlide glide = new CardGlide();
	private final Vector2 spot = new Vector2();
	private final Rectangle reviewButton = new Rectangle();
	private final List<List<Card>> tricks = new ArrayList<List<Card>>();
	private final List<List<Integer>> trickSeats = new ArrayList<List<Integer>>();
	private final List<String> trickLines = new ArrayList<String>();
	private TrickShotPlay play;
	private String endLine = "", endTitle = "";
	private final Color backing = new Color(Palette.BG);
	private int reviewing = -1;
	private float finalAt = -1;
	private static final float SLOW = 0.35f, SLOW_SPAN = 0.7f, SLOW_ZOOM = 0.07f, WOBBLE = 12, WOBBLE_LEN = 0.8f;
	private float time, untilOther, trickDoneAt = -99, overAt = -1, introAt = -99, introOutAt = -1;
	private String goal = "";
	private boolean recorded;
	private int widowChoice = -1;

	public TrickShotScreen(GameHost game) {
		super(game);
		art = new CardArt(batch, assets);
		bidPopup = new BidPopup(paint, art);
		for (int i = 0; i < suitRects.length; i++) {
			suitRects[i] = new Rectangle();
		}
	}

	public void open(TrickShot s) {
		play = new TrickShotPlay(s);
		goal = s.goalText();
		for (int seat = 0; seat < Seating.SEATS; seat++) {
			seatNames[seat] = seat != Seating.YOU && s.player(seat).id == s.chapter.championId ? "(" + s.player(seat).name + ")" : POSITIONS[seat];
		}
		reset();
	}

	private void reset() {
		untilOther = OTHER_STEP;
		trickDoneAt = -99;
		overAt = -1;
		finalAt = -1;
		recorded = false;
		widowChoice = -1;
		introAt = time;
		introOutAt = -1;
		reviewing = -1;
		tricks.clear();
		trickSeats.clear();
		glide.clear();
	}

	private boolean introducing() {
		return introOutAt < 0 || time < introOutAt + INTRO_OUT.end();
	}

	private boolean gathering() {
		return time < trickDoneAt + TRICK_HOLD + GATHER;
	}

	@Override
	protected void update(float dt) {
		if (play.over() && finalAt < 0) {
			finalAt = time;
		}
		if (slowing()) {
			dt *= SLOW;
		}
		shownFor += dt;
		time += dt;
		sparks.step(dt);
		if (gathering() || introducing()) {
			return;
		}
		if (play.othersToMove()) {
			untilOther -= dt;
			if (untilOther <= 0) {
				untilOther = OTHER_STEP;
				int before = play.match().currentTrick().size();
				play.stepOthers();
				noteTrickDone(before);
			}
		}
		if (play.over() && overAt < 0) {
			overAt = time;
			finish();
		}
	}

	private void finish() {
		Campaign progress = game.records().campaign();
		Chapter c = play.shot().chapter;
		endTitle = play.solved() ? MADE : MISSED;
		endLine = play.solved() ? "" : play.shot().lesson;
		if (!play.solved()) {
			return;
		}
		boolean lastOne = !progress.allMade(c);
		if (!recorded) {
			recorded = true;
			progress.solve(play.shot().id);
			game.records().saveCampaign();
		}
		sparks.burst(w / 2, h / 2, 160);
		if (lastOne && progress.allMade(c)) {
			endTitle = ALL_MADE;
			endLine = "You know " + c.champion().name + "'s game now. The final table awaits.";
			sparks.burst(w / 4, h * 0.6f, 120);
			sparks.burst(w * 0.75f, h * 0.6f, 120);
		}
	}

	private boolean slowing() {
		return finalAt >= 0 && play.solved() && time - finalAt < SLOW_SPAN;
	}

	private void noteTrickDone(int sizeBefore) {
		Match m = play.match();
		if (m.currentTrick().isEmpty() && sizeBefore > 0) {
			trickDoneAt = time;
			tricks.add(new ArrayList<Card>(m.lastTrick()));
			trickSeats.add(new ArrayList<Integer>(m.lastTrickSeats()));
		}
	}

	@Override
	public boolean animating() {
		return introducing() || gathering() || play.othersToMove() || glide.moving(time) || sparks.active()
				|| overAt >= 0 && time - overAt < WOBBLE_LEN;
	}

	@Override
	protected void draw() {
		ScreenUtils.clear(Palette.BG);
		float zoomIn = slowing() ? MathUtils.sin((time - finalAt) / SLOW_SPAN * MathUtils.PI) : 0;
		kickZoom = 1 - SLOW_ZOOM * zoomIn;
		kickY = -TRICK_DROP * zoomIn;
		begin();
		batch.draw(assets.table, 0, 0, w, h);
		Match m = play.match();
		float top = h - MenuChrome.HEADER_H;
		drawTrump(m, top);
		glide.startFrame();
		for (int seat = 1; seat < m.players(); seat++) {
			drawSeat(m, seat, top);
		}
		drawYourHand(m);
		boolean yourMove = play.yourTurn() && !introducing();
		if (m.swapping() && yourMove) {
			drawWidow(m);
		}
		if (reviewing < 0) {
			drawTrick(m);
		}
		glide.endFrame();
		if (m.phase() == Match.Phase.BIDDING && yourMove) {
			drawBids(m);
		}
		if (m.pickingTrump() && yourMove) {
			drawPickTrump();
		}
		sparks.draw(batch, assets.glow);
		drawEnd();
		drawButtons();
		drawIntro();
		chrome.header(goal, backButton, w, h);
		batch.end();
	}

	private void card(Card c, float x, float y, float cw) {
		Vector3 at = glide.at(c, x, y, cw, time);
		float ch = at.z * Assets.CARD_H / Assets.CARD_W;
		art.shadow(at.x, at.y, at.z, ch, 3);
		art.flip(c, at.x, at.y, at.z, ch, 1);
	}

	private static float cardW(float scale) {
		return Assets.CARD_W * scale;
	}

	private static float cardH(float scale) {
		return Assets.CARD_H * scale;
	}

	private static float handWidth(int n, float scale) {
		return cardW(scale) + Math.max(0, n - 1) * cardW(scale) * 0.62f;
	}

	private Vector2 handStart(int seat, int n, float top) {
		if (seat == 1) {
			return spot.set(20, h / 2 - SIDE_HAND_DROP);
		}
		if (seat == 2) {
			return spot.set(w / 2 - handWidth(n, THEIRS) / 2, Math.min(TOP_HAND_Y, top - 116));
		}
		return spot.set(w - 20 - handWidth(Math.max(1, n), THEIRS), h / 2 - SIDE_HAND_DROP);
	}

	private void drawSeat(Match m, int seat, float top) {
		List<Card> hand = m.hand(seat);
		Vector2 at = handStart(seat, hand.size(), top);
		float x = at.x, y = at.y;
		for (int i = 0; i < hand.size(); i++) {
			card(hand.get(i), x + i * cardW(THEIRS) * 0.62f, y, cardW(THEIRS));
		}
		if (seat == 2) {
			placard(m, seat, x + handWidth(hand.size(), THEIRS) + LABEL_GAP, y + cardH(THEIRS) / 2 + PLACARD_H / 2);
		} else if (seat == 1) {
			placard(m, seat, x, y - 6);
		} else {
			placard(m, seat, w - 20 - placardWidth(m), y - 6);
		}
	}

	private static float placardWidth(Match m) {
		float iw = PlayerPanel.iconWidth(m.handSize());
		return Math.max(PLACARD_MIN_W, PLACARD_PAD * 2 + m.handSize() * (iw + PlayerPanel.ICON_GAP) - PlayerPanel.ICON_GAP);
	}

	private void placard(Match m, int seat, float x, float top) {
		float pw = placardWidth(m), y = top - PLACARD_H;
		if (seat == play.shot().rival) {
			paint.fade(TARGET_FADE);
			paint.frame(assets.panelTurn, x - 4, y - 4, pw + 8, PLACARD_H + 8);
			paint.fade(1f);
		}
		paint.frame(assets.panel, x, y, pw, PLACARD_H);
		paint.ui(0.85f, Palette.CREAM).draw(batch, seatNames[seat], x + PLACARD_PAD, top - 7);
		if (m.onMomentum(seat)) {
			paint.text(paint.ui(0.85f, Palette.GOLD_LIGHT), DOUBLED, x + pw - PLACARD_PAD, top - 7, false);
		}
		int seen = m.bidSeenBy(seat, Seating.YOU);
		if (seen != Match.NO_BID) {
			placardState.reset().bid(seen).won(m.tricksWon(seat)).cards(m.handSize());
			panel.drawTricks(placardState, x + PLACARD_PAD, y + 7);
		}
	}

	private void drawTrump(Match m, float top) {
		float tw = cardW(0.7f), th = cardH(0.7f), x = w - 20 - tw, y = top - 16 - th;
		if (m.trumpCard() != null && !m.pickingTrump() && m.pickedTrump() == null) {
			art.flip(m.trumpCard(), x, y, tw, th, 1);
			return;
		}
		batch.draw(assets.cardSlot, x, y, tw, th);
		if (m.pickedTrump() != null) {
			float e = tw * PICK_EMBLEM;
			batch.draw(assets.emblem(m.pickedTrump()), x + (tw - e) / 2, y + (th - e) / 2, e, e);
		}
	}

	private void drawPickTrump() {
		float cx = w / 2, py = h / 2 - TRICK_DROP - PICK_H / 2;
		paint.frame(assets.panel, cx - PANEL_W / 2, py, PANEL_W, PICK_H);
		paint.centred(paint.serif(1.2f, Palette.GOLD_LIGHT), PICK_TITLE, cx, py + PICK_H - 22);
		float rowW = 4 * PICK_BUTTON + 3 * PICK_GAP, bx = cx - rowW / 2, by = py + 18;
		for (Suit s : Suit.values()) {
			Rectangle r = suitRects[s.ordinal()].set(bx + s.ordinal() * (PICK_BUTTON + PICK_GAP), by, PICK_BUTTON, PICK_BUTTON);
			paint.frame(assets.button, r.x, r.y, r.width, r.height);
			paint.pressable(r);
			float e = PICK_BUTTON * PICK_EMBLEM;
			batch.draw(assets.emblem(s), r.x + (r.width - e) / 2, r.y + (r.height - e) / 2, e, e);
		}
	}

	private void drawWidow(Match m) {
		float cx = w / 2, py = h / 2 - TRICK_DROP - WIDOW_H / 2 - 4;
		paint.frame(assets.panel, cx - PANEL_W / 2, py, PANEL_W, WIDOW_H);
		paint.centred(paint.serif(1.2f, Palette.GOLD_LIGHT), WIDOW_TITLE, cx, py + WIDOW_H - 14);
		float cw = cardW(WIDOW_CARD), ch = cardH(WIDOW_CARD), top = py + WIDOW_H - 36;
		for (int i = 0; i < m.widow().size(); i++) {
			float x = cx + (i == 0 ? -WIDOW_GAP / 2 - cw : WIDOW_GAP / 2), y = top - ch + (widowChoice == i ? WIDOW_RAISE : 0);
			Rectangle r = widowRects[i].set(x, y, cw, ch);
			if (widowChoice == i) {
				paint.frame(assets.panelTurn, r.x - 4, r.y - 4, r.width + 8, r.height + 8);
			}
			card(m.widow().get(i), x, y, cw);
			paint.pressable(r);
		}
		paint.centred(paint.ui(0.8f, Palette.CREAM), WIDOW_HELP, cx, top - ch - 8);
		paint.button(keepButton, KEEP, cx, py + 8, KEEP_W, KEEP_H, assets.buttonAlt);
	}

	private void drawTrick(Match m) {
		boolean finished = gathering();
		List<Card> cards = finished ? m.lastTrick() : m.currentTrick();
		List<Integer> seats = finished ? m.lastTrickSeats() : m.currentTrickSeats();
		boolean toWinner = finished && time >= trickDoneAt + TRICK_HOLD;
		float cw = cardW(TRICK), ch = cardH(TRICK), cx = w / 2, cy = h / 2 - TRICK_DROP;
		for (int i = 0; i < cards.size(); i++) {
			if (toWinner) {
				Vector2 pile = pile(m, m.lastTrickWinner());
				card(cards.get(i), pile.x, pile.y, cardW(PILE));
				continue;
			}
			int s = seats.get(i);
			float dx = s == 1 ? -cw * 1.1f : s == 3 ? cw * 1.1f : 0, dy = s == 0 ? -ch * 0.55f : s == 2 ? ch * 0.55f : 0;
			card(cards.get(i), cx + dx - cw / 2, cy + dy - ch / 2, cw);
		}
	}

	private Vector2 pile(Match m, int seat) {
		if (seat == Seating.YOU) {
			return spot.set(w / 2 - cardW(PILE) / 2, 30);
		}
		Vector2 at = handStart(seat, Math.max(1, m.hand(seat).size()), h - MenuChrome.HEADER_H);
		return spot.set(at.x + cardW(THEIRS) / 2 - cardW(PILE) / 2, at.y + cardH(THEIRS) / 2 - cardH(PILE) / 2);
	}

	private void drawYourHand(Match m) {
		List<Card> hand = m.hand(Seating.YOU);
		while (handRects.size() < hand.size()) {
			handRects.add(new Rectangle());
		}
		float cw = cardW(YOURS), ch = cardH(YOURS), gap = cw * 0.9f, x0 = w / 2 - (cw + gap * (hand.size() - 1)) / 2;
		List<Card> legal = play.yourTurn() && m.phase() == Match.Phase.PLAYING && !gathering() ? m.legalPlays(Seating.YOU) : null;
		boolean swapping = m.swapping() && widowChoice >= 0;
		for (int i = 0; i < hand.size(); i++) {
			float x = x0 + i * gap, y = 14 + (swapping || legal != null && legal.contains(hand.get(i)) ? LIFT : 0);
			handRects.get(i).set(x, y, cw, ch);
			card(hand.get(i), x, y, cw);
		}
		float right = x0 + cw + gap * Math.max(0, hand.size() - 1) + LABEL_GAP;
		placard(m, Seating.YOU, right, 14 + ch / 2 + PLACARD_H / 2);
	}

	private void drawBids(Match m) {
		bidPopup.draw(w / 2, h / 2 - TRICK_DROP, m.handSize(), legalBid, -1, 1f, bidRects);
	}

	private void drawIntro() {
		if (!introducing()) {
			return;
		}
		float a = introOutAt < 0 ? INTRO_IN.progress(time - introAt) : 1 - INTRO_OUT.progress(time - introOutAt);
		float px = (w - INTRO_W) / 2, py = h / 2 - TRICK_DROP - INTRO_H / 2;
		drawPanel(px, py, INTRO_H, a);
		paint.centred(paint.serif(1.6f, Palette.GOLD, a), play.shot().title, w / 2, py + INTRO_H - 30);
		paint.centred(paint.ui(1.0f, Palette.CREAM, a), play.shot().lesson, w / 2, py + INTRO_H - 80);
		paint.centred(paint.serif(1.15f, Palette.GOLD_LIGHT, a), goal, w / 2, py + 64);
		paint.text(paint.ui(0.9f, Palette.GOLD, a), TAP, px + INTRO_W - 20, py + 24, false);
	}

	private void drawEnd() {
		if (overAt < 0) {
			return;
		}
		if (reviewing >= 0) {
			drawReview();
			return;
		}
		boolean solved = play.solved();
		float a = BANNER_IN.progress(time - overAt), k = Math.min(1, (time - overAt) / WOBBLE_LEN);
		float wobble = solved ? 0 : MathUtils.sin((time - overAt) * 22) * WOBBLE * (1 - k);
		float px = (w - INTRO_W) / 2, py = h / 2 - TRICK_DROP - END_H / 2, mid = endLine.isEmpty() ? py + END_H / 2 + 14 : py + END_H - 36;
		drawPanel(px, py, END_H, a);
		paint.centred(paint.serif(1.6f + 0.4f * (1 - a), solved ? Palette.GOLD_LIGHT : Palette.RED, a), endTitle, w / 2 + wobble, mid);
		paint.centred(paint.ui(1.0f, Palette.CREAM, a), endLine, w / 2, py + 36);
	}

	private void drawPanel(float px, float py, float ph, float alpha) {
		backing.a = alpha;
		paint.rect(px + PANEL_INSET, py + PANEL_INSET, INTRO_W - 2 * PANEL_INSET, ph - 2 * PANEL_INSET, backing);
		paint.fade(alpha);
		paint.frame(assets.panel, px, py, INTRO_W, ph);
		paint.fade(1f);
	}

	private void drawReview() {
		List<Card> cards = tricks.get(reviewing);
		List<Integer> seats = trickSeats.get(reviewing);
		float cw = cardW(TRICK), ch = cardH(TRICK), cx = w / 2, cy = h / 2 - TRICK_DROP;
		for (int i = 0; i < cards.size(); i++) {
			int s = seats.get(i);
			float dx = s == 1 ? -cw * 1.1f : s == 3 ? cw * 1.1f : 0, dy = s == 0 ? -ch * 0.55f : s == 2 ? ch * 0.55f : 0;
			art.shadow(cx + dx - cw / 2, cy + dy - ch / 2, cw, ch, 3);
			art.flip(cards.get(i), cx + dx - cw / 2, cy + dy - ch / 2, cw, ch, 1);
		}
		paint.centred(paint.serif(1.1f, Palette.GOLD_LIGHT), trickLines.get(reviewing), cx, cy - ch - REVIEW_GAP);
		paint.centred(paint.ui(0.85f, Palette.MUTED), REVIEW_HELP, cx, cy - ch - REVIEW_GAP - 24);
	}

	private void startReview() {
		trickLines.clear();
		for (int i = 0; i < tricks.size(); i++) {
			trickLines.add("Trick " + (i + 1) + " of " + tricks.size());
		}
		reviewing = tricks.isEmpty() ? -1 : 0;
	}

	private void drawButtons() {
		float x = w - 20 - BUTTON_W / 2, y = 14;
		if (overAt >= 0) {
			paint.button(restartButton, play.solved() ? nextLabel() : "Try again", x, y, BUTTON_W, BUTTON_H, assets.button);
			paint.button(reviewButton, REVIEW, 20 + BUTTON_W / 2, y, BUTTON_W, BUTTON_H, assets.buttonAlt);
		} else {
			paint.button(restartButton, "Restart", x, y, BUTTON_W, BUTTON_H, assets.buttonAlt);
			reviewButton.set(0, 0, 0, 0);
		}
	}

	private TrickShot nextTrickShot() {
		List<TrickShot> all = TrickShots.of(play.shot().chapter);
		int at = all.indexOf(play.shot());
		return at + 1 < all.size() ? all.get(at + 1) : null;
	}

	private String nextLabel() {
		return nextTrickShot() != null ? "Next shot" : "Chapter";
	}

	@Override
	protected void tap(float x, float y) {
		if (introducing()) {
			introOutAt = introOutAt < 0 ? time : introOutAt;
		} else if (backButton.contains(x, y)) {
			back();
		} else if (reviewButton.contains(x, y)) {
			startReview();
		} else if (reviewing >= 0) {
			reviewing = reviewing + 1 < tricks.size() ? reviewing + 1 : -1;
		} else if (restartButton.contains(x, y)) {
			if (overAt >= 0 && play.solved()) {
				if (nextTrickShot() != null) {
					open(nextTrickShot());
				} else {
					game.showCampaign();
				}
			} else {
				play.restart();
				reset();
			}
		} else if (play.yourTurn() && !gathering()) {
			tapPlay(x, y);
		}
	}

	private void tapPlay(float x, float y) {
		Match m = play.match();
		if (m.pickingTrump()) {
			for (Suit s : Suit.values()) {
				if (suitRects[s.ordinal()].contains(x, y)) {
					play.move(new Move.PickTrump(Seating.YOU, s));
					return;
				}
			}
			return;
		}
		if (m.swapping()) {
			tapWidow(m, x, y);
			return;
		}
		if (m.phase() == Match.Phase.BIDDING) {
			for (int b = 0; b <= m.handSize(); b++) {
				if (bidRects.get(b).contains(x, y) && m.isLegalBid(b)) {
					play.move(new Move.Bid(Seating.YOU, b));
					return;
				}
			}
			return;
		}
		List<Card> hand = m.hand(Seating.YOU);
		for (int i = hand.size() - 1; i >= 0; i--) {
			if (handRects.get(i).contains(x, y) && m.legalPlays(Seating.YOU).contains(hand.get(i))) {
				int before = m.currentTrick().size();
				play.move(new Move.Play(Seating.YOU, hand.get(i)));
				noteTrickDone(before);
				untilOther = OTHER_STEP;
				return;
			}
		}
	}

	private void tapWidow(Match m, float x, float y) {
		if (keepButton.contains(x, y)) {
			play.move(new Move.SwapWidow(Seating.YOU, null, null));
			return;
		}
		for (int i = 0; i < m.widow().size(); i++) {
			if (widowRects[i].contains(x, y)) {
				widowChoice = widowChoice == i ? -1 : i;
				return;
			}
		}
		List<Card> hand = m.hand(Seating.YOU);
		for (int i = hand.size() - 1; i >= 0 && widowChoice >= 0; i--) {
			if (handRects.get(i).contains(x, y)) {
				play.move(new Move.SwapWidow(Seating.YOU, hand.get(i), m.widow().get(widowChoice)));
				widowChoice = -1;
				return;
			}
		}
	}

	@Override
	protected void back() {
		game.showTrickShots(play.shot().chapter);
	}

	@Override
	public String stateTag() {
		return "shot:" + play.shot().id;
	}
}
