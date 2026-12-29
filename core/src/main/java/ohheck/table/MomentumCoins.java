package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Pulse;

/*
 * Under momentum each player has a stack of coins on the table beside their placard (above yours, clear of your hand):
 * a coin for each bid made in a row, and at the third, all three glowing under an x2 while that hand's score shows,
 * before the stack clears.
 */
final class MomentumCoins {

	private static final float COIN_W = 30, COIN_H = COIN_W / 2, COIN_STEP = 7, STACK_H = COIN_STEP * (Match.PAID - 1) + COIN_H,
			COIN_GAP = 6, COIN_INSET = 10, COIN_FALL = 18, DOUBLED_SIZE = 0.9f, DOUBLED_RISE = 16;
	private static final String DOUBLED = "x2";
	private static final Tween DROPPING = Tween.over(0.35f, Ease.LINEAR);
	private static final Pulse PAID_GLOW = new Pulse(0.45f, 0.15f, 4);
	private static final float LONG_AGO = -99;

	private final Stack[] stacks = { new Stack(), new Stack(), new Stack(), new Stack() };
	private final Vector2 foot = new Vector2();
	private final TableScene scene;
	private final SpriteBatch batch;
	private final Painter paint;
	private final Assets assets;
	private final TableLayout layout;
	private Match momentumOf;

	MomentumCoins(TableScene scene, Painter paint) {
		this.scene = scene;
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.layout = scene.layout();
	}

	void draw() {
		Match m = scene.match();
		if (!m.rules().momentum) {
			return;
		}
		float now = scene.time();
		for (int seat = 0; seat < m.players(); seat++) {
			Stack stack = stacks[seat];
			int coins = coinsShown(m, seat);
			if (m == momentumOf && coins != stack.coins) {
				stack.changedAt = now;
			}
			stack.coins = coins;
			coinStack(seat, coins, DROPPING.progress(now - stack.changedAt), now);
		}
		momentumOf = m;
	}

	private static int coinsShown(Match m, int seat) {
		boolean handShown = m.phase() == Match.Phase.HAND_OVER || m.phase() == Match.Phase.GAME_OVER;
		int streak = m.streak(seat);
		if (streak == Match.PAID) {
			return handShown ? Match.PAID : 0;
		}
		return streak;
	}

	private void coinStack(int seat, int coins, float in, float now) {
		if (coins == 0) {
			return;
		}
		findFoot(seat);
		boolean paid = coins == Match.PAID;
		if (paid) {
			paint.glow(foot.x - COIN_W, foot.y - COIN_H / 2, COIN_W * 2, STACK_H + COIN_H, paint.faded(Palette.GOLD, PAID_GLOW.at(now)));
		}
		drawCoins(coins, in);
		if (paid) {
			drawDoubled(in);
		}
	}

	private void findFoot(int seat) {
		int spot = layout.spot(seat);
		if (spot == Seating.YOU) {
			foot.set(layout.panelX(seat) + PlayerPanel.W - COIN_W / 2 - COIN_INSET, layout.panelTop(seat) + COIN_GAP);
		} else {
			boolean left = spot == TableLayout.ACROSS || spot == TableLayout.RIGHT;
			float x = left ? layout.panelX(seat) - COIN_GAP - COIN_W / 2 : layout.panelX(seat) + PlayerPanel.W + COIN_GAP + COIN_W / 2;
			foot.set(x, layout.panelTop(seat) - PlayerPanel.H / 2 - STACK_H / 2);
		}
	}

	private void drawCoins(int coins, float in) {
		for (int k = 0; k < Match.PAID; k++) {
			float y = foot.y + k * COIN_STEP;
			if (k >= coins) {
				batch.draw(assets.momentumSlot, foot.x - COIN_W / 2, y, COIN_W, COIN_H);
				continue;
			}
			boolean newest = k == coins - 1;
			float drop = newest ? COIN_FALL * (1 - in) : 0;
			batch.setColor(1, 1, 1, newest ? in : 1);
			batch.draw(assets.momentumCoin, foot.x - COIN_W / 2, y + drop, COIN_W, COIN_H);
			batch.setColor(Color.WHITE);
		}
	}

	private void drawDoubled(float in) {
		paint.centred(paint.serif(DOUBLED_SIZE, Palette.GOLD_LIGHT, in), DOUBLED, foot.x, foot.y + STACK_H + DOUBLED_RISE);
	}

	private static final class Stack {
		int coins;
		float changedAt = LONG_AGO;
	}
}
