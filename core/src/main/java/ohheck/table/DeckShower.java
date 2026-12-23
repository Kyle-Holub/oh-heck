package ohheck.table;

import java.util.Random;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.Card;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;

/*
 * At a lost game's end: a deck near the top of the screen sprays its cards out, each in its own arc to one side.
 * Its update says when to riffle: every few cards, so the sound runs as long as the spray. The riffles are close enough
 * to overlap even at the standard game speed, or the sound breaks up between them.
 */
final class DeckShower {

	private static final float ARRIVE = 0.5f, FIRST = 0.7f, EVERY = 0.045f, GRAVITY = 900;
	private static final int CARDS_PER_RIFFLE = 5;
	private static final float SIDE_MIN = 120, SIDE_RANGE = 340, UP_MIN = 80, UP_RANGE = 240, SPIN = 720;
	private static final float DECK_SCALE = 0.8f, DECK_DROP = 150, DECK_RISE = 220;
	private static final float DECK_CARD_W = Assets.CARD_W * DECK_SCALE, DECK_CARD_H = Assets.CARD_H * DECK_SCALE;
	private static final Tween ARRIVING = Tween.over(ARRIVE, Ease.OUT);

	private static final class Flying {
		Card card;
		float x, y, vx, vy, turn, spin;
		boolean launched, gone;
	}

	private final Flying[] flying = new Flying[Card.COUNT];
	private boolean started;
	private float t;

	DeckShower() {
		for (int i = 0; i < Card.COUNT; i++) {
			flying[i] = new Flying();
		}
	}

	void start(long seed) {
		Random rng = new Random(seed);
		shuffle(rng);
		for (Flying f : flying) {
			aim(f, rng);
		}
		t = 0;
		started = true;
	}

	private void shuffle(Random rng) {
		for (int i = 0; i < Card.COUNT; i++) {
			flying[i].card = Card.ofIndex(i);
		}
		for (int i = Card.COUNT - 1; i > 0; i--) {
			int j = rng.nextInt(i + 1);
			Card c = flying[i].card;
			flying[i].card = flying[j].card;
			flying[j].card = c;
		}
	}

	private static void aim(Flying f, Random rng) {
		f.vx = (rng.nextBoolean() ? 1 : -1) * (SIDE_MIN + rng.nextFloat() * SIDE_RANGE);
		f.vy = UP_MIN + rng.nextFloat() * UP_RANGE;
		f.spin = (rng.nextFloat() - 0.5f) * SPIN;
		f.turn = 0;
		f.launched = false;
		f.gone = false;
	}

	void clear() {
		started = false;
	}

	boolean update(float dt, float w, float h) {
		boolean riffle = false;
		if (!started) {
			return false;
		}
		t += dt;
		for (int i = 0; i < Card.COUNT; i++) {
			Flying f = flying[i];
			if (f.gone || t < launchAt(i)) {
				continue;
			}
			if (!f.launched) {
				f.launched = true;
				riffle |= i % CARDS_PER_RIFFLE == 0;
				f.x = w / 2;
				f.y = deckY(h);
			}
			fly(f, dt, w);
		}
		return riffle;
	}

	private static void fly(Flying f, float dt, float w) {
		f.vy -= GRAVITY * dt;
		f.x += f.vx * dt;
		f.y += f.vy * dt;
		f.turn += f.spin * dt;
		f.gone = f.y < -DECK_CARD_H || f.x < -DECK_CARD_W || f.x > w + DECK_CARD_W;
	}

	boolean active() {
		return started && !done();
	}

	boolean done() {
		if (!started) {
			return false;
		}
		for (Flying f : flying) {
			if (!f.gone) {
				return false;
			}
		}
		return true;
	}

	void draw(SpriteBatch batch, Assets assets, CardArt art, float w, float h) {
		if (!started || done()) {
			return;
		}
		int left = 0;
		for (Flying f : flying) {
			left += f.launched ? 0 : 1;
		}
		if (left > 0) {
			float arrive = ARRIVING.progress(t);
			art.sized(DECK_CARD_W, DECK_CARD_H).stack(w / 2, MathUtils.lerp(deckY(h) + DECK_RISE, deckY(h), arrive), left, 0);
		}
		for (Flying f : flying) {
			if (f.launched && !f.gone) {
				batch.draw(assets.face(f.card), f.x - DECK_CARD_W / 2, f.y - DECK_CARD_H / 2, DECK_CARD_W / 2, DECK_CARD_H / 2,
						DECK_CARD_W, DECK_CARD_H, 1, 1, f.turn);
			}
		}
	}

	private static float launchAt(int i) {
		return FIRST + i * EVERY;
	}

	private static float deckY(float h) {
		return h - DECK_DROP;
	}
}
