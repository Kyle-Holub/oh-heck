package ohheck.table;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Phases;
import ohheck.anim.Tween;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;

/* The shuffle and the deal's timing. A new game's deck is shuffled twice, once at the fast game speed. */
final class DealAnimation {

	static final float FLIP_TIME = 0.32f;
	static final float DEAL_INTERVAL = 0.09f, DEAL_FLIGHT = 0.4f;
	private static final float GATHER = 0.4f, SPLIT = 0.3f, RIFFLE = 0.85f, SETTLE = 0.3f, EXIT = 0.5f;
	private static final float PASS = SPLIT + RIFFLE + SETTLE;
	private static final int RIFFLE_CARDS = 24, DECK = 52;
	private static final float DROP = 0.15f;
	static final float DECK_SCALE = 0.85f, CLEAR_OF_PLACARD = 0.45f;
	private static final float HALF_GAP = 52f;

	private static final Tween GATHERING = Tween.over(GATHER, Ease.OUT), SPLITTING = Tween.over(SPLIT, Ease.OUT),
			LEAVING = Tween.over(EXIT, Ease.IN);
	private static final Phases PASS_STAGES = new Phases(SPLIT, RIFFLE, SETTLE);

	private int handSize, dealer, players, passes, soundsPlayed;
	private boolean shuffleOnce;
	private float t, shuffleLength, exitStart, length;

	void start(int handSize, int dealer, int players, boolean newGame) {
		this.handSize = handSize;
		this.dealer = dealer;
		this.players = players;
		passes = newGame && !shuffleOnce ? 2 : 1;
		shuffleLength = GATHER + passes * PASS;
		float cardsLanded = cardsDealt() * DEAL_INTERVAL + DEAL_FLIGHT + FLIP_TIME + 0.1f;
		exitStart = cardsDealt() * DEAL_INTERVAL;
		length = shuffleLength + Math.max(cardsLanded, exitStart + EXIT);
		t = 0;
		soundsPlayed = 0;
	}

	void shuffleOnce(boolean once) {
		shuffleOnce = once;
	}

	boolean update(float dt) {
		t += dt;
		if (soundsPlayed < passes && t >= GATHER + soundsPlayed * PASS + SPLIT) {
			soundsPlayed++;
			return true;
		}
		return false;
	}

	boolean isShuffling() {
		return t < shuffleLength;
	}

	boolean isDone() {
		return t >= length;
	}

	float dealTime() {
		return Math.max(0, t - shuffleLength);
	}

	float startOf(int seat, int j) {
		int k = ((seat - dealer - 1) % players + players) % players + players * j;
		return k * DEAL_INTERVAL;
	}

	int dealer() {
		return dealer;
	}

	private int cardsDealt() {
		return players * handSize;
	}

	private int cardsLeftIn(float dealTime) {
		return DECK - Math.min(cardsDealt(), (int) (dealTime / DEAL_INTERVAL) + 1);
	}

	void drawDeck(CardArt art, TableLayout layout) {
		float cw = Assets.CARD_W * DECK_SCALE, ch = Assets.CARD_H * DECK_SCALE;
		Vector2 home = layout.deckSpot(dealer);
		float homeX = home.x, homeY = home.y;
		Vector2 spot = layout.dealSpot(dealer);
		float cx = spot.x, cy = spot.y, hx = MathUtils.lerp(homeX, cx, CLEAR_OF_PLACARD), hy = MathUtils.lerp(homeY, cy, CLEAR_OF_PLACARD);
		if (t < GATHER) {
			float p = GATHERING.progress(t);
			art.sized(cw, ch).stack(MathUtils.lerp(hx, cx, p), MathUtils.lerp(hy, cy, p), DECK, 0);
		} else if (isShuffling()) {
			drawPass((t - GATHER) % PASS, art.sized(cw, ch), cx, cy);
		} else if (dealTime() < exitStart) {
			art.sized(cw, ch).stack(cx, cy, cardsLeftIn(dealTime()), 0);
		} else {
			float p = LEAVING.progress(dealTime() - exitStart);
			float ox = layout.w + cw, oy = layout.h + ch;
			art.sized(cw, ch).stack(MathUtils.lerp(cx, ox, p), MathUtils.lerp(cy, oy, p), cardsLeftIn(dealTime()), 0);
		}
	}

	private void drawPass(float u, CardArt art, float cx, float cy) {
		int step = PASS_STAGES.at(u);
		float v = PASS_STAGES.into(u);
		if (step == 0) {
			float p = SPLITTING.progress(v);
			art.stack(cx - HALF_GAP * p, cy, DECK / 2, 8 * p);
			art.stack(cx + HALF_GAP * p, cy, DECK / 2, -8 * p);
		} else if (step == 1) {
			drawRiffle(art, v, cx, cy);
		} else {
			art.stack(cx, cy, DECK, 0);
		}
	}

	private void drawRiffle(CardArt art, float t, float cx, float cy) {
		float step = (RIFFLE - DROP) / RIFFLE_CARDS;
		int perHalf = RIFFLE_CARDS / 2;
		art.stack(cx - HALF_GAP, cy, 26 * (perHalf - released(t, step, 0)) / perHalf + 1, 8);
		art.stack(cx + HALF_GAP, cy, 26 * (perHalf - released(t, step, 1)) / perHalf + 1, -8);
		art.stack(cx, cy, landed(t, step) * 52 / RIFFLE_CARDS, 0);
		for (int i = 0; i < RIFFLE_CARDS; i++) {
			float p = (t - i * step) / DROP;
			if (p >= 0 && p < 1) {
				boolean left = i % 2 == 0;
				float x = MathUtils.lerp(left ? cx - HALF_GAP : cx + HALF_GAP, cx, p), y = cy + 8 + MathUtils.sin(MathUtils.PI * p) * 16;
				float rot = MathUtils.lerp(left ? 8 : -8, 0, p);
				art.back(x, y, rot);
			}
		}
	}

	private static int released(float t, float step, int half) {
		int n = 0;
		for (int i = half; i < RIFFLE_CARDS; i += 2) {
			n += t >= i * step ? 1 : 0;
		}
		return n;
	}

	private static int landed(float t, float step) {
		int n = 0;
		for (int i = 0; i < RIFFLE_CARDS; i++) {
			n += t >= i * step + DROP ? 1 : 0;
		}
		return n;
	}
}
