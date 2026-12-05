package ohheck.screens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import ohheck.fx.Glints;
import ohheck.platform.Settings;
import ohheck.rules.Card;
import ohheck.rules.HandSort;
import ohheck.rules.Suit;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* A sample hand above the hand settings, laid out as they ask; the cards slide to their new places when one changes. */
final class HandPreview extends OptionItem {

	private static final float HEIGHT = 118, CARD_H = 78, CARD_W = CARD_H * Assets.CARD_W / Assets.CARD_H, STEP = 40,
			SLIDE = 10f;
	private static final Suit TRUMP = Suit.HEARTS;
	private static final List<Card> HAND = cards("AH 7H 3H KS 9S QD 5D JC 4C");

	private final Settings settings;
	private final List<Card> order = new ArrayList<Card>(HAND);
	private final float[] slot = new float[HAND.size()];
	private HandSort laidSort;
	private boolean laidRight;
	private CardArt art;
	private float time;

	HandPreview(Settings settings) {
		super("", "");
		this.settings = settings;
	}

	private static List<Card> cards(String hand) {
		List<Card> cards = new ArrayList<Card>();
		for (String c : hand.split(" ")) {
			cards.add(Card.parse(c));
		}
		return cards;
	}

	@Override
	float height() {
		return HEIGHT;
	}

	@Override
	boolean dividedBelow() {
		return false;
	}

	@Override
	void shown() {
		sortIfChanged();
		for (int i = 0; i < slot.length; i++) {
			slot[i] = order.indexOf(HAND.get(i));
		}
	}

	@Override
	void update(float dt) {
		time += dt;
		sortIfChanged();
		float k = Math.min(1, dt * SLIDE);
		for (int i = 0; i < slot.length; i++) {
			slot[i] += (order.indexOf(HAND.get(i)) - slot[i]) * k;
		}
	}

	private void sortIfChanged() {
		if (settings.handSort() == laidSort && settings.highOnRight() == laidRight) {
			return;
		}
		laidSort = settings.handSort();
		laidRight = settings.highOnRight();
		order.sort(laidSort.order(TRUMP));
		if (laidRight) {
			Collections.reverse(order);
		}
	}

	@Override
	void draw(Painter paint, float x, float y, float w) {
		bounds.set(x, y, w, HEIGHT);
		if (art == null) {
			art = new CardArt(paint.batch, paint.assets);
		}
		float left = x + (w - CARD_W - STEP * (HAND.size() - 1)) / 2, cy = y + HEIGHT - CARD_H - 8;
		for (int i = 0; i < order.size(); i++) {
			Card c = order.get(i);
			float cx = left + slot[HAND.indexOf(c)] * STEP;
			art.shadow(cx, cy, CARD_W, CARD_H, 3);
			paint.batch.draw(paint.assets.face(c), cx, cy, CARD_W, CARD_H);
			if (c.suit() == TRUMP) {
				Glints.draw(paint.batch, paint.assets.glow, c, cx, cy, CARD_W, CARD_H, i == order.size() - 1 ? CARD_W : STEP, 0,
						time, 1);
			}
		}
		paint.centred(paint.ui(0.85f, Palette.MUTED), "Hearts are trumps", x + w / 2, y + 16);
	}

	@Override
	void drawControl(Painter paint, float right, float y, float h) {
	}

	@Override
	void tap(float x, float y) {
	}
}
