package ohheck.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.rules.Card;
import ohheck.rules.Rank;
import ohheck.rules.Suit;
import ohheck.ui.Assets;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The deck you wear in custom games, looked through a card at a time: the one in the middle large, its neighbours smaller beside it. A
 * drag runs along the row, which settles on a card when let go; a tap on a neighbour brings it to the middle, and the
 * suits below jump to their aces.
 */
public class DeckScreen extends BaseScreen {

	private static final float CARD_H = 272, CARD_W = CARD_H * Assets.CARD_W / Assets.CARD_H, SMALL = 0.62f, NEXT = 184, PITCH = 144;
	private static final float CARDS_Y = 244, LIFT = 8, SETTLE = 9, FLING = 0.16f, SUIT_Y = 50, SUIT_SIZE = 46, SUIT_GAP = 84, FAINT = 0.4f;

	private final MenuChrome chrome = new MenuChrome(paint);
	private final Rectangle backButton = new Rectangle();
	private final List<Card> cards = new ArrayList<Card>();
	private final Rectangle[] places, suits = new Rectangle[Suit.values().length];
	private float at, target, lastX, speed;
	private boolean held;

	public DeckScreen(GameHost game) {
		super(game);
		for (Suit s : Suit.values()) {
			for (Rank r : Rank.values()) {
				cards.add(Card.of(r, s));
			}
			suits[s.ordinal()] = new Rectangle();
		}
		places = new Rectangle[cards.size()];
		for (int i = 0; i < places.length; i++) {
			places[i] = new Rectangle();
		}
	}

	@Override
	public void show() {
		super.show();
		at = target = speed = 0;
		held = false;
	}

	public void turnTo(int card) {
		target = MathUtils.clamp(card, 0, cards.size() - 1);
	}

	@Override
	protected void touchDown(float x, float y) {
		super.touchDown(x, y);
		lastX = x;
		speed = 0;
		held = true;
	}

	@Override
	protected void touchDragged(float x, float y) {
		float moved = (lastX - x) / PITCH;
		at = MathUtils.clamp(at + moved, 0, cards.size() - 1);
		target = at;
		speed = MathUtils.lerp(speed, moved / Math.max(Gdx.graphics.getDeltaTime(), STEP), 0.5f);
		lastX = x;
	}

	@Override
	protected void touchUp(float x, float y) {
		held = false;
		turnTo(Math.round(at + speed * FLING));
		super.touchUp(x, y);
	}

	@Override
	protected void update(float step) {
		shownFor += step;
		if (!held) {
			at += (target - at) * Math.min(1, step * SETTLE);
		}
	}

	@Override
	protected void draw() {
		begin(Palette.BG);
		batch.draw(assets.table, 0, 0, w, h);
		int middle = Math.round(at);
		for (int away = cards.size(); away >= 0; away--) {
			drawCard(middle - away);
			if (away > 0) {
				drawCard(middle + away);
			}
		}
		drawSuits(cards.get(middle).suit());
		chrome.header(game.settings().cardFaces().facesLabel(), backButton, w, h);
		batch.end();
	}

	private void drawCard(int i) {
		if (i < 0 || i >= cards.size()) {
			return;
		}
		float off = i - at, away = Math.abs(off), size = MathUtils.lerp(1, SMALL, Math.min(1, away));
		float x = w / 2 + Math.signum(off) * (NEXT * Math.min(1, away) + PITCH * Math.max(0, away - 1));
		Rectangle place = Painter.centred(places[i], x, CARDS_Y - CARD_H * size / 2, CARD_W * size, CARD_H * size);
		if (place.x > w || place.x + place.width < 0) {
			return;
		}
		paint.art.sized(place.width, place.height).shadow(place.x, place.y, LIFT * size);
		batch.draw(assets.face(cards.get(i)), place.x, place.y, place.width, place.height);
	}

	private void drawSuits(Suit shown) {
		for (Suit s : Suit.values()) {
			float x = w / 2 + (s.ordinal() - (suits.length - 1) / 2f) * SUIT_GAP;
			Painter.centred(suits[s.ordinal()], x, SUIT_Y - SUIT_SIZE / 2, SUIT_SIZE, SUIT_SIZE);
			batch.setColor(1, 1, 1, s == shown ? 1 : FAINT);
			paint.centred(assets.emblem(s), x, SUIT_Y, SUIT_SIZE);
		}
		batch.setColor(Color.WHITE);
	}

	@Override
	protected void tap(float x, float y) {
		if (backButton.contains(x, y)) {
			back();
			return;
		}
		for (Suit s : Suit.values()) {
			if (suits[s.ordinal()].contains(x, y)) {
				turnTo(s.ordinal() * Rank.values().length);
				return;
			}
		}
		for (int i = 0; i < places.length; i++) {
			if (Math.abs(i - at) < w / PITCH && places[i].contains(x, y)) {
				turnTo(i);
				return;
			}
		}
	}

	@Override
	protected void back() {
		game.back();
	}

	@Override
	public String stateTag() {
		return "deck";
	}
}
