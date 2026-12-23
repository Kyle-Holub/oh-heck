package ohheck.table;

import java.util.List;

import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.math.Rectangle;

import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TapAreas;

/*
 * The hand's tricks, opened from the score card's Tricks button: each trick's winning card in order, up to seven a row so a
 * thirteen-card hand fits in two, with who won it; tap one and the whole trick lays out, every card under the
 * name of who played it, the lead marked and the winner lit.
 */
final class TrickReview {

	private static final int PER_ROW = 7;
	private static final float MARGIN_X = 70, MARGIN_Y = 40, TITLE_DROP = 26;
	private static final float BUTTON_W = 150, BUTTON_H = 40, BUTTON_RISE = 18, BUTTON_INSET = 20 + BUTTON_W / 2;
	private static final float CARD = 0.85f, CELL_GAP = 34, ROW_GAP = 64, WINNERS_DROP = 80, CELLS_DROP = 26,
			NUMBER_RISE = 22, WINNER_NAME_DROP = 10, PICK_DROP = 6;
	private static final float OPEN_CARD = 0.95f, OPEN_GAP = 48, LINE_RISE = 60, LED_RISE = 20, NAME_DROP = 14;
	private static final float GLOW_BESIDE = 0.4f, GLOW_BELOW = 0.3f, GLOW_W = 1.8f, GLOW_H = 1.6f;
	private static final String TITLE = "Tricks - hand ", PICK = "Tap a trick to see every card", LED = "LED", BACK = "Back",
			CLOSE = "Close";

	private final Painter paint;
	private final CardArt art;
	private final TableScene scene;
	private final TableLayout layout;
	private final OverlayTargets targets;
	private String title, trickLine;
	private int titleFor = -1, trickFor = -1;

	TrickReview(Painter paint, CardArt art, TableScene scene, TableLayout layout, OverlayTargets targets) {
		this.paint = paint;
		this.art = art;
		this.scene = scene;
		this.layout = layout;
		this.targets = targets;
	}

	void draw() {
		if (targets.review() == OverlayTargets.REVIEW_CLOSED) {
			return;
		}
		Match m = scene.match();
		int players = m.players(), count = m.playedThisHand().size() / players;
		float pw = layout.w - 2 * MARGIN_X, ph = layout.h - 2 * MARGIN_Y, px = MARGIN_X, py = MARGIN_Y;
		paint.rect(0, 0, layout.w, layout.h, Palette.BACKDROP);
		paint.frame(paint.assets.panel, px, py, pw, ph);
		nameHand(m);
		paint.text(paint.serif(1.5f, Palette.GOLD_LIGHT), title, layout.w / 2, py + ph - TITLE_DROP, true);
		button(OverlayTargets.Button.REVIEW_CLOSE, px + pw - BUTTON_INSET, py, CLOSE, paint.assets.button);
		int open = targets.review();
		if (open >= 0 && open < count) {
			drawTrick(m, open, py + ph / 2);
			paint.back(targets.button(OverlayTargets.Button.REVIEW_BACK));
			button(OverlayTargets.Button.REVIEW_BACK, px + BUTTON_INSET, py, BACK, paint.assets.buttonAlt);
		} else {
			drawWinners(m, count, py + ph - WINNERS_DROP);
		}
	}

	private void nameHand(Match m) {
		if (titleFor != m.handIndex()) {
			titleFor = m.handIndex();
			title = scene.shot() != null ? scene.shot().shot.title : TITLE + (titleFor + 1);
			trickFor = -1;
		}
	}

	private void button(OverlayTargets.Button which, float cx, float py, String label, NinePatch style) {
		paint.button(Painter.centred(targets.button(which), cx, py + BUTTON_RISE, BUTTON_W, BUTTON_H), label, style);
	}

	private void drawWinners(Match m, int count, float top) {
		List<Rectangle> cells = targets.tricks();
		TapAreas.sizeTo(cells, count);
		float cw = Assets.CARD_W * CARD, ch = Assets.CARD_H * CARD, rowH = ch + ROW_GAP;
		for (int k = 0; k < count; k++) {
			int row = k / PER_ROW, inRow = Math.min(PER_ROW, count - row * PER_ROW), col = k - row * PER_ROW;
			float span = inRow * cw + (inRow - 1) * CELL_GAP, x = (layout.w - span) / 2 + col * (cw + CELL_GAP);
			float y = top - CELLS_DROP - ch - row * rowH;
			cells.get(k).set(x, y, cw, ch);
			drawWinner(m, k, cells.get(k));
		}
		paint.text(paint.ui(0.95f, Palette.MUTED), PICK, layout.w / 2, top - CELLS_DROP - (count > PER_ROW ? 2 : 1) * rowH - PICK_DROP, true);
	}

	private void drawWinner(Match m, int k, Rectangle cell) {
		float x = cell.x, y = cell.y, cw = cell.width, ch = cell.height;
		int winner = winnerOf(m, k);
		paint.pressable(cell);
		paint.text(paint.ui(0.9f, Palette.MUTED), Numbers.text(k + 1), x + cw / 2, y + ch + NUMBER_RISE, true);
		art.sized(cw, ch).shadow(x, y, 3);
		paint.batch.draw(paint.assets.face(card(m, k, winner)), x, y, cw, ch);
		paint.text(paint.ui(0.9f, Palette.CREAM), scene.cast().name(winner), x + cw / 2, y - WINNER_NAME_DROP, true);
	}

	private void drawTrick(Match m, int k, float cy) {
		int players = m.players(), winner = winnerOf(m, k);
		float cw = Assets.CARD_W * OPEN_CARD, ch = Assets.CARD_H * OPEN_CARD, span = players * cw + (players - 1) * OPEN_GAP;
		if (trickFor != k) {
			trickFor = k;
			trickLine = "Trick " + (k + 1) + ", won by " + scene.cast().name(winner);
		}
		paint.text(paint.ui(1.1f, Palette.GOLD), trickLine, layout.w / 2, cy + ch / 2 + LINE_RISE, true);
		for (int i = 0; i < players; i++) {
			float x = (layout.w - span) / 2 + i * (cw + OPEN_GAP), y = cy - ch / 2;
			drawPlayed(k, i, winner, x, y);
		}
	}

	private void drawPlayed(int k, int i, int winner, float x, float y) {
		Match m = scene.match();
		int at = k * m.players() + i, seat = m.playedThisHandSeats().get(at);
		float cw = Assets.CARD_W * OPEN_CARD, ch = Assets.CARD_H * OPEN_CARD;
		if (seat == winner) {
			paint.glow(x - cw * GLOW_BESIDE, y - ch * GLOW_BELOW, cw * GLOW_W, ch * GLOW_H, paint.faded(Palette.EMBER, 0.55f));
		}
		if (i == 0) {
			paint.text(paint.ui(0.85f, Palette.MUTED), LED, x + cw / 2, y + ch + LED_RISE, true);
		}
		art.sized(cw, ch).shadow(x, y, 4);
		paint.batch.draw(paint.assets.face(m.playedThisHand().get(at)), x, y, cw, ch);
		paint.text(paint.ui(1.05f, seat == winner ? Palette.GOLD_LIGHT : Palette.CREAM), scene.cast().name(seat), x + cw / 2, y - NAME_DROP, true);
	}

	private static int winnerOf(Match m, int k) {
		int players = m.players();
		List<Card> trick = m.playedThisHand().subList(k * players, (k + 1) * players);
		return m.playedThisHandSeats().get(k * players + m.rules().trickWinner(trick, m.trump()));
	}

	private static Card card(Match m, int k, int seat) {
		int players = m.players();
		for (int i = 0; i < players; i++) {
			if (m.playedThisHandSeats().get(k * players + i) == seat) {
				return m.playedThisHand().get(k * players + i);
			}
		}
		return null;
	}
}
