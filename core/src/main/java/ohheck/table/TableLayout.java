package ohheck.table;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.ui.Assets;
import ohheck.ui.BaseScreen;

/*
 * Where everything sits on the table for the current screen size. Seat 0 is you at the bottom,
 * then left, top and right; three-handed the others sit left and right, and in a duel the one other player sits at the top. Your hand's cards, in the order they
 * are shown, and where each can be touched are kept here as TableDrawing lays them out, as are where the tally
 * and the bid tracker were drawn, and the two cards to choose between when hands are built by keep or refuse (the offered one, then the hidden one). At a trick shot the others' hands lie open, spread enough to read each card.
 */
final class TableLayout {

	static final int LEFT = 1, ACROSS = 2, RIGHT = 3;
	static final float HAND_SCALE = 1.2f, BACK_SCALE = 0.55f, TRUMP_SCALE = 0.95f;
	static final float PANEL_W = PlayerPanel.W, PANEL_H = PlayerPanel.H;
	static final float EDGE = 12;
	static final float HAND_Y = 8, LIFT = 22;
	static final float FAN_STEP = 12, OPEN_SCALE = 0.92f, OPEN_STEP = 0.32f;
	static final float SIDE_PANEL_RAISE = 78, TOP_PANEL_INSET = 6;
	static final float FAN_GAP = 10, FAN_DROP = 6;
	static final float HAND_SIDE_GAP = 26, MIN_HAND_W = 330;
	static final float HAND_ANCHOR_Y = 70;
	static final float TRICK_DX = 108, TRICK_DY = 60, TRICK_RAISE = 15;
	static final float HINT_ABOVE_HAND = 50;
	static final float CENTRE_RAISE = 5;
	private static final float DEALER_CHIP_X = 40, DEALER_CHIP_Y = 22;

	float w = BaseScreen.WORLD_W, h = BaseScreen.WORLD_H;

	float handStart, handGap;
	final List<Card> handOrder = new ArrayList<Card>();
	final List<List<Card>> fanOrders = List.of(new ArrayList<Card>(), new ArrayList<Card>(), new ArrayList<Card>(), new ArrayList<Card>());
	final List<Rectangle> handRects = new ArrayList<Rectangle>();
	final Rectangle tally = new Rectangle(), tracker = new Rectangle();
	final Rectangle offered = new Rectangle(), hidden = new Rectangle();
	private final Rectangle icon = new Rectangle();

	private final Vector2 fan = new Vector2(), anchor = new Vector2(), slot = new Vector2();

	private int players = Seating.SEATS;
	boolean openHands;

	void resize(float w, float h) {
		this.w = w;
		this.h = h;
	}

	void seat(int players) {
		this.players = players;
	}

	int spot(int seat) {
		if (players == Seating.DUEL_SEATS && seat == LEFT) {
			return ACROSS;
		}
		if (players == Seating.TRIO_SEATS && seat == ACROSS) {
			return RIGHT;
		}
		return seat;
	}

	static float handCardW() {
		return Assets.CARD_W * HAND_SCALE;
	}

	static float handCardH() {
		return Assets.CARD_H * HAND_SCALE;
	}

	static float backW() {
		return Assets.CARD_W * BACK_SCALE;
	}

	static float backH() {
		return Assets.CARD_H * BACK_SCALE;
	}

	float fanW() {
		return openHands ? Assets.CARD_W * OPEN_SCALE : backW();
	}

	float fanH() {
		return openHands ? Assets.CARD_H * OPEN_SCALE : backH();
	}

	float panelX(int seat) {
		return switch (spot(seat)) {
		case Seating.YOU, LEFT -> EDGE;
		case ACROSS -> w / 2 - PANEL_W / 2;
		default -> w - EDGE - PANEL_W;
		};
	}

	float panelTop(int seat) {
		return switch (spot(seat)) {
		case Seating.YOU -> EDGE + PANEL_H;
		case ACROSS -> h - TOP_PANEL_INSET;
		default -> h / 2 + SIDE_PANEL_RAISE;
		};
	}

	Rectangle trickIcon(int seat, int i, Match m) {
		TrickIcons.place(i, m.handSize(), m.rules().countsBags(), icon);
		return icon.setPosition(panelX(seat) + icon.x, panelTop(seat) - PANEL_H + icon.y);
	}

	Vector2 fanOrigin(int seat) {
		seat = spot(seat);
		float x = panelX(seat), top = panelTop(seat);
		if (seat == ACROSS) {
			return fan.set(x + PANEL_W + FAN_GAP, top - PANEL_H / 2 - fanH() / 2);
		}
		return fan.set(seat == RIGHT ? x + PANEL_W : x, top - PANEL_H - FAN_DROP - fanH());
	}

	float fanCardX(int seat, int i, int n) {
		seat = spot(seat);
		float x = fanOrigin(seat).x;
		float step = openHands ? fanW() * OPEN_STEP : FAN_STEP;
		return seat == RIGHT ? x - fanW() - (n - 1 - i) * step : x + i * step;
	}

	void layoutHand(int n) {
		float cw = handCardW();
		float maxWidth = Math.max(MIN_HAND_W, w - 2 * (PANEL_W + HAND_SIDE_GAP));
		handGap = n <= 1 ? 0 : Math.min(cw + 6, (maxWidth - cw) / (n - 1));
		handStart = (w - (handGap * (n - 1) + cw)) / 2;
	}

	Vector2 seatAnchor(int seat) {
		seat = spot(seat);
		if (seat == Seating.YOU) {
			return anchor.set(w / 2, HAND_ANCHOR_Y);
		}
		Vector2 f = fanOrigin(seat);
		return anchor.set(seat == RIGHT ? f.x - fanW() : f.x + fanW(), f.y + fanH() / 2);
	}

	Vector2 dealerChipSpot(int seat) {
		return anchor.set(panelX(seat) + DEALER_CHIP_X, panelTop(seat) - DEALER_CHIP_Y);
	}

	Vector2 deckSpot(int seat) {
		seat = spot(seat);
		if (seat == Seating.YOU) {
			return anchor.set(panelX(Seating.YOU) + PANEL_W - fanW(), panelTop(Seating.YOU) + FAN_DROP + fanH() / 2);
		}
		return seatAnchor(seat);
	}

	Vector2 dealSpot(int seat) {
		Vector2 trick = trickSlot(seat);
		return slot.set(trick.x + Assets.CARD_W / 2f, trick.y + Assets.CARD_H / 2f);
	}

	float centreX() {
		return w / 2;
	}

	float centreY() {
		return h / 2 + CENTRE_RAISE;
	}

	Vector2 trickSlot(int seat) {
		float x = w / 2 - Assets.CARD_W / 2f, y = h / 2 + TRICK_RAISE - Assets.CARD_H / 2f;
		switch (spot(seat)) {
		case Seating.YOU -> y -= TRICK_DY;
		case LEFT -> x -= TRICK_DX;
		case ACROSS -> y += TRICK_DY;
		default -> x += TRICK_DX;
		}
		return slot.set(x, y);
	}

	float trumpW() {
		return Assets.CARD_W * TRUMP_SCALE;
	}

	float trumpH() {
		return Assets.CARD_H * TRUMP_SCALE;
	}

	float trumpX() {
		return w - EDGE - trumpW();
	}

	float trumpY() {
		return h - EDGE - trumpH();
	}

	float hintY() {
		return HAND_Y + handCardH() + HINT_ABOVE_HAND;
	}
}
