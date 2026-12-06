package ohheck.ui;

import com.badlogic.gdx.math.Rectangle;

import ohheck.rules.Suit;

/*
 * The rows a player chooses from, shared by the table and the trick shots: four suit buttons for picking trump, and
 * the widow's two cards side by side, the chosen one raised and framed. Each screen draws the widow's cards itself,
 * so its own cards can glide.
 */
public final class ChoiceRows {

	private static final float WIDOW_GAP = 0.42f, WIDOW_RAISE = 0.18f, CHOSEN_RIM = 5, EMBLEM = 0.62f;

	private ChoiceRows() {
	}

	public static void suits(Painter paint, float cx, float y, float size, float gap, Rectangle[] into) {
		float x = cx - (4 * size + 3 * gap) / 2;
		for (Suit s : Suit.values()) {
			Rectangle r = into[s.ordinal()].set(x + s.ordinal() * (size + gap), y, size, size);
			paint.frame(paint.assets.button, r.x, r.y, r.width, r.height);
			paint.pressable(r);
			float e = size * EMBLEM;
			paint.batch.draw(paint.assets.emblem(s), r.x + (r.width - e) / 2, r.y + (r.height - e) / 2, e, e);
		}
	}

	public static void widow(Painter paint, int chosen, float cx, float top, float cw, float ch, Rectangle[] into) {
		for (int i = 0; i < into.length; i++) {
			float x = cx + (i == 0 ? -cw * WIDOW_GAP / 2 - cw : cw * WIDOW_GAP / 2);
			Rectangle r = into[i].set(x, top - ch + (chosen == i ? cw * WIDOW_RAISE : 0), cw, ch);
			if (chosen == i) {
				paint.frame(paint.assets.panelTurn, r.x - CHOSEN_RIM, r.y - CHOSEN_RIM, r.width + 2 * CHOSEN_RIM,
						r.height + 2 * CHOSEN_RIM);
			}
		}
	}
}
