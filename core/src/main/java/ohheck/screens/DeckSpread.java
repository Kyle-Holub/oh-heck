package ohheck.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Glide;
import ohheck.anim.Tween;
import ohheck.rules.Card;
import ohheck.rules.Rank;
import ohheck.rules.Suit;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;

/*
 * The whole deck you wear in custom games, dealt out from the middle of the table, a row to a suit. A tap lifts a card
 * up large over the others, and the next one puts it back. Gathered, the cards go back to the middle.
 */
final class DeckSpread {

	private static final Suit[] ROWS = { Suit.SPADES, Suit.HEARTS, Suit.CLUBS, Suit.DIAMONDS };
	private static final int COLUMNS = Rank.values().length, PILE_TILTS = 5;
	private static final float DEALS_IN = 0.7f, COLUMN_LATER = 0.014f, ROW_LATER = 0.05f, DEALT_BY = DEALS_IN + COLUMNS * COLUMN_LATER + ROWS.length * ROW_LATER;
	private static final float PILE_W = 133, PILE_TILT = 6, EDGE = 26, CARD_W = 71, GAP = 5, ROW_GAP = 7, LIFTED_MARGIN = 37;
	private static final Color VEIL = new Color(0.024f, 0.012f, 0.008f, 0.74f);
	private static final int NONE = -1;

	private final Painter paint;
	private final List<Card> cards = new ArrayList<Card>();
	private final List<CardFlight> flights = new ArrayList<CardFlight>();
	private final List<Rectangle> places = new ArrayList<Rectangle>();
	private final Glide dealt = new Glide(Tween.over(DEALT_BY, Ease.LINEAR), 0), lift = new Glide(Tween.over(0.35f, Ease.OUT), 0);
	private final Rectangle raised = new Rectangle();
	private final Vector2 screen = new Vector2();
	private int lifted = NONE;

	DeckSpread(Painter paint) {
		this.paint = paint;
		for (int row = 0; row < ROWS.length; row++) {
			for (Rank r : Rank.values()) {
				float tilt = (cards.size() % PILE_TILTS - PILE_TILTS / 2) * PILE_TILT;
				Tween way = Tween.over(DEALS_IN, Ease.OUT).after(r.ordinal() * COLUMN_LATER + row * ROW_LATER);
				flights.add(new CardFlight(new Vector2(0.5f, 0.5f), PILE_W, tilt, way));
				cards.add(Card.of(r, ROWS[row]));
				places.add(new Rectangle());
			}
		}
	}

	void clear() {
		dealt.snapTo(0);
		lift.snapTo(0);
		lifted = NONE;
	}

	void deal() {
		dealt.send(DEALT_BY);
	}

	void gather() {
		dealt.send(0);
	}

	float dealtFor() {
		return dealt.value();
	}

	boolean still() {
		return dealt.done() && lift.done();
	}

	String tag() {
		return cardUp() ? "hall:deck:card" : "hall:deck";
	}

	boolean cardUp() {
		return lift.target() > 0;
	}

	void lift(Card c) {
		lifted = cards.indexOf(c);
		lift.send(1);
	}

	void putBack() {
		lift.send(0);
	}

	void update(float dt) {
		dealt.update(dt);
		lift.update(dt);
	}

	void draw(float w, float h) {
		float time = dealt.value();
		if (time <= 0) {
			return;
		}
		screen.set(w, h);
		layOut(w, h - MenuChrome.HEADER_H);
		for (int i = 0; i < cards.size(); i++) {
			flights.get(i).towards(places.get(i), 0, time, screen).shadow(paint);
		}
		for (int i = 0; i < cards.size(); i++) {
			if (i != lifted || lift.value() <= 0) {
				flights.get(i).draw(paint, paint.assets.face(cards.get(i)));
			}
		}
		if (lift.value() > 0) {
			drawLifted(w, h);
		}
	}

	private void layOut(float w, float room) {
		float pitch = (w - 2 * EDGE) / COLUMNS, cw = Math.min(CARD_W, pitch - GAP), ch = cw * CardFlight.SHAPE, rowPitch = ch + ROW_GAP;
		for (int i = 0; i < places.size(); i++) {
			float cx = w / 2 + (i % COLUMNS - (COLUMNS - 1) / 2f) * pitch, cy = room / 2 + ((ROWS.length - 1) / 2f - i / COLUMNS) * rowPitch;
			Painter.centred(places.get(i), cx, cy - ch / 2, cw, ch);
		}
	}

	private void drawLifted(float w, float h) {
		float up = lift.value(), full = h - MenuChrome.HEADER_H - 2 * LIFTED_MARGIN;
		Rectangle from = places.get(lifted);
		float ch = MathUtils.lerp(from.height, full, up), cw = ch / CardFlight.SHAPE;
		float cx = MathUtils.lerp(Painter.midX(from), w / 2, up), cy = MathUtils.lerp(Painter.midY(from), LIFTED_MARGIN + full / 2, up);
		paint.shade(w, h, VEIL, up);
		Painter.centred(raised, cx, cy - ch / 2, cw, ch);
		paint.art.sized(cw, ch).shadow(raised.x, raised.y, LIFTED_MARGIN * up);
		paint.batch.draw(paint.assets.face(cards.get(lifted)), raised.x, raised.y, cw, ch);
	}

	void tap(float x, float y) {
		if (cardUp()) {
			putBack();
			return;
		}
		for (int i = 0; i < places.size(); i++) {
			if (places.get(i).contains(x, y)) {
				lift(cards.get(i));
			}
		}
	}
}
