package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

import ohheck.rules.RuleSet;
import ohheck.ui.Assets;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A player's placard: name, score, dealer mark, the bid and tricks, and the bags when they count. Your placard breathes once when your
 * turn comes.
 */
public final class PlayerPanel {

	public static final float W = 214, H = 80;

	static final float INSET = 10;
	private static final float TURN_FRAME = 4, PULSE_GROW = 10;
	private static final float NAME_DROP = 9, NAME_TEXT = 1.3f, CHIP = 26, CHIP_X = 16;
	private static final float ICONS_RISE = 6, BAGS_RISE = 38, BAGS_LABEL_RISE = 12;
	private static final int BAGS_WARNING = RuleSet.BAG_LIMIT - 1;
	private static final String BAGS_LABEL = "bags";
	private static final Color WAIT_TEXT = new Color(0.72f, 0.66f, 0.58f, 1f), WAIT_SCORE = new Color(0.62f, 0.5f, 0.3f, 1f);

	private final Painter paint;
	private final TrickIcons icons;

	public PlayerPanel(Painter paint) {
		this.paint = paint;
		this.icons = new TrickIcons(paint);
	}

	public void draw(SeatState seat, float x, float top, float time) {
		float y = top - H;
		drawFrame(seat, x, y);
		drawNameAndScore(seat, x, top);
		if (seat.showsBags()) {
			drawBags(seat, x + W - INSET, y + ICONS_RISE);
		}
		float iy = y + ICONS_RISE;
		icons.measure(seat);
		if (seat.hasBid()) {
			if (seat.cracked) {
				paint.batch.setColor(Palette.CARD_DIM);
			}
			icons.drawTricks(seat, x + INSET, iy);
			paint.batch.setColor(Color.WHITE);
			if (seat.gilt > 0) {
				icons.gild(seat, x + INSET, iy);
			}
		} else if (seat.waiting()) {
			icons.drawHourglass(seat, x + INSET, iy, time);
		}
	}

	private void drawFrame(SeatState seat, float x, float y) {
		Assets assets = paint.assets;
		if (seat.turn) {
			paint.frame(assets.panelTurn, x - TURN_FRAME, y - TURN_FRAME, W + 2 * TURN_FRAME, H + 2 * TURN_FRAME);
			if (seat.pulse > 0) {
				float grow = TURN_FRAME + PULSE_GROW * seat.pulse;
				paint.fade(seat.pulse);
				paint.frame(assets.panelTurn, x - grow, y - grow, W + 2 * grow, H + 2 * grow);
				paint.fade(1f);
			}
		} else if (seat.waiting()) {
			paint.frame(assets.panelWait, x, y, W, H);
		} else {
			paint.frame(assets.panel, x, y, W, H);
		}
	}

	private void drawNameAndScore(SeatState seat, float x, float top) {
		boolean waiting = seat.waiting();
		BitmapFont f = paint.ui(NAME_TEXT, nameColour(seat));
		paint.glyphs.setText(f, seat.name);
		float nameW = paint.glyphs.width, nameH = paint.glyphs.height;
		f.draw(paint.batch, seat.name, x + INSET, top - NAME_DROP);
		if (seat.dealer) {
			float mid = top - NAME_DROP - nameH / 2;
			paint.batch.draw(paint.assets.dealerIcon, x + CHIP_X + nameW, mid - CHIP / 2, CHIP, CHIP);
		}
		f.setColor(waiting && !seat.turn ? WAIT_SCORE : Palette.GOLD);
		String score = Numbers.text(seat.score);
		paint.text(f, score, x + W - INSET, top - NAME_DROP, false);
	}

	private void drawBags(SeatState seat, float right, float bottom) {
		Color colour = seat.bags >= BAGS_WARNING ? Palette.RED : Palette.MUTED;
		paint.text(paint.ui(1.2f, colour), Numbers.text(seat.bags), right, bottom + BAGS_RISE, false);
		paint.text(paint.ui(0.75f, Palette.MUTED), BAGS_LABEL, right, bottom + BAGS_LABEL_RISE, false);
	}

	private static Color nameColour(SeatState seat) {
		if (seat.turn) {
			return Palette.GOLD_LIGHT;
		}
		return seat.waiting() ? WAIT_TEXT : Palette.CREAM;
	}
}
