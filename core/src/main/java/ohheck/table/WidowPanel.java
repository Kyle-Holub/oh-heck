package ohheck.table;

import com.badlogic.gdx.math.Rectangle;

import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* The widow's two cards, one of them raised once you tap it, and the button to keep your hand as it is. */
final class WidowPanel {

	private static final float W = 470, H = 236, CARD = 0.62f, GAP = 0.42f, RAISE = 0.18f, CHOSEN_RIM = 5;
	private static final String TITLE = "The widow", HELP = "Tap one, then a card of yours to swap", KEEP = "Keep my hand";

	private final Painter paint;
	private final TableScene scene;
	private final OverlayTargets targets;
	private final TableLayout layout;

	WidowPanel(Painter paint, TableScene scene, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.targets = targets;
		this.layout = scene.layout();
	}

	void draw() {
		float cx = layout.w / 2, py = layout.centreY() - H / 2 + 10;
		paint.frame(paint.assets.panel, cx - W / 2, py, W, H);
		paint.text(paint.serif(1.3f, Palette.GOLD_LIGHT), TITLE, cx, py + H - 30, true);
		float cw = TableLayout.handCardW() * CARD, ch = TableLayout.handCardH() * CARD, top = py + H - 60;
		placeWidowCards(cx, top, cw, ch);
		for (int i = 0; i < 2; i++) {
			Rectangle r = targets.widowCard(i);
			paint.art.sized(cw, ch).shadow(r.x, r.y, 3);
			paint.art.sized(cw, ch).flip(scene.match().widow().get(i), r.x, r.y, 1);
			paint.pressable(r);
		}
		paint.text(paint.ui(0.85f, Palette.CREAM), HELP, cx, top - ch - 14, true);
		paint.button(Painter.centred(targets.button(OverlayTargets.Button.KEEP_HAND), cx, py + 14, 200, 40), KEEP, paint.assets.buttonAlt);
	}

	private void placeWidowCards(float cx, float top, float cw, float ch) {
		Rectangle[] cards = targets.widowCards();
		int chosen = targets.widowChoice();
		for (int i = 0; i < cards.length; i++) {
			float x = cx + (i == 0 ? -cw * GAP / 2 - cw : cw * GAP / 2);
			Rectangle r = cards[i].set(x, top - ch + (chosen == i ? cw * RAISE : 0), cw, ch);
			if (chosen == i) {
				paint.frame(paint.assets.panelTurn, r.x - CHOSEN_RIM, r.y - CHOSEN_RIM, r.width + 2 * CHOSEN_RIM, r.height + 2 * CHOSEN_RIM);
			}
		}
	}
}
