package ohheck.table;

import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * Keep or refuse: the card you're offered beside the hidden one, each a button. Once you choose, the card you took
 * leaves for your hand and the one you passed up stays, turned face up, until the other player has chosen.
 */
final class ChoicePanel {

	private static final float W = 400, H = 218, TILE_W = 172, TILE_H = 140, TILE_GAP = 12, CARD = 0.8f;
	private static final float TITLE_DROP = 22, TILES_DROP = 42, CARD_DROP = 10, LABEL_RISE = 25, NOTE_RISE = 24;
	private static final String KEEP = "Keep", TAKE = "Take hidden", KEPT = "Kept", PASSED = "Passed up", REFUSED = "Refused", TOOK = "Took";
	private static final Tween TURNING = Tween.over(DealAnimation.FLIP_TIME, Ease.LINEAR);

	private final Painter paint;
	private final TableScene scene;
	private final OverlayTargets targets;
	private final TableLayout layout;

	ChoicePanel(Painter paint, TableScene scene, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.targets = targets;
		this.layout = scene.layout();
	}

	void draw() {
		Match m = scene.match();
		Move.Choose made = scene.flow().yourChoiceShown();
		float cx = layout.w / 2, top = layout.centreY() + H / 2;
		paint.frame(paint.assets.panel, cx - W / 2, top - H, W, H);
		int number = m.hand(Seating.YOU).size() + (made == null ? 1 : 0);
		paint.text(paint.serif(1.2f, Palette.GOLD_LIGHT), Wording.choice(number, m.handSize()), cx, top - TITLE_DROP, true);
		place(targets.button(OverlayTargets.Button.KEEP_CARD), layout.offered, cx - (TILE_W + TILE_GAP) / 2, top - TILES_DROP);
		place(targets.button(OverlayTargets.Button.TAKE_HIDDEN), layout.hidden, cx + (TILE_W + TILE_GAP) / 2, top - TILES_DROP);
		if (made == null) {
			ask(m);
		} else {
			reveal(m, made.keep());
		}
		String note = note(m);
		if (note != null) {
			paint.text(paint.ui(0.95f, Palette.CREAM), note, cx, top - H + NOTE_RISE, true);
		}
	}

	private static void place(Rectangle tile, Rectangle card, float cx, float top) {
		float cw = TableLayout.handCardW() * CARD, ch = TableLayout.handCardH() * CARD;
		tile.set(cx - TILE_W / 2, top - TILE_H, TILE_W, TILE_H);
		card.set(cx - cw / 2, top - CARD_DROP - ch, cw, ch);
	}

	private void ask(Match m) {
		button(OverlayTargets.Button.KEEP_CARD);
		button(OverlayTargets.Button.TAKE_HIDDEN);
		card(m.offered(), layout.offered, 1);
		card(m.offered(), layout.hidden, 0);
		label(OverlayTargets.Button.KEEP_CARD, KEEP);
		label(OverlayTargets.Button.TAKE_HIDDEN, TAKE);
	}

	private void reveal(Match m, boolean kept) {
		Card passed = m.passed(Seating.YOU).get(m.passed(Seating.YOU).size() - 1);
		Rectangle taken = kept ? layout.offered : layout.hidden;
		paint.batch.draw(paint.assets.cardSlot, taken.x, taken.y, taken.width, taken.height);
		if (kept) {
			card(passed, layout.hidden, TURNING.progress(scene.stateTime()));
		} else {
			card(passed, layout.offered, 1);
		}
		label(OverlayTargets.Button.KEEP_CARD, kept ? KEPT : REFUSED);
		label(OverlayTargets.Button.TAKE_HIDDEN, kept ? PASSED : TOOK);
	}

	private void button(OverlayTargets.Button which) {
		Rectangle r = targets.button(which);
		paint.frame(paint.assets.button, r.x, r.y, r.width, r.height);
		paint.pressable(r);
	}

	private void card(Card c, Rectangle r, float turned) {
		paint.art.sized(r.width, r.height).shadow(r.x, r.y, 3);
		paint.art.sized(r.width, r.height).flip(c, r.x, r.y, turned);
	}

	private void label(OverlayTargets.Button which, String words) {
		Rectangle r = targets.button(which);
		paint.text(paint.serif(1.15f, Palette.CREAM), words, r.x + r.width / 2, r.y + LABEL_RISE, true);
	}

	private String note(Match m) {
		Move last = m.moves().isEmpty() ? null : m.moves().get(m.moves().size() - 1);
		return last instanceof Move.Choose c && c.seat() != Seating.YOU ? Wording.choseLast(scene.cast().name(c.seat()), c.keep()) : null;
	}
}
