package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.RuleSet;
import ohheck.ui.Assets;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A player's placard: name, score, dealer mark, the bid and tricks, and the bags when they count. Your placard breathes once when your
 * turn comes. A placard struck by a set or a trick too many rattles and flushes red, and a rival's catches the light when they make their bid.
 */
public final class PlayerPanel {

	public static final float W = 214, H = 80;

	static final float INSET = 10, NAME_TEXT = 1.3f, ICONS_RISE = 6;
	private static final float TURN_FRAME = 4, PULSE_GROW = 10;
	static final float CHIP = 26;
	private static final float NAME_DROP = 9, CHIP_X = 16;
	private static final float BAGS_RISE = 38, BAGS_LABEL_RISE = 12;
	private static final Tween RATTLE = Tween.over(0.6f, Ease.LINEAR), FLUSH = Tween.over(1.3f, Ease.OUT), SHINE = Tween.over(0.7f, Ease.LINEAR);
	private static final float RATTLE_SHIFT = 7, RATTLE_TILT = 3, RATTLE_SPEED = 44, FLUSH_RED = 0.8f;
	private static final float SHINE_W = 110, SHINE_H = 190, SHINE_LIGHT = 0.6f, SHINE_INSET = 2;
	private static final int BAGS_WARNING = RuleSet.BAG_LIMIT - 1;
	private static final String BAGS_LABEL = "bags";
	private static final Color WAIT_TEXT = new Color(0.72f, 0.66f, 0.58f, 1f), WAIT_SCORE = new Color(0.62f, 0.5f, 0.3f, 1f);

	private final Painter paint;
	private final TrickIcons icons;
	private final Matrix4 still = new Matrix4(), rattled = new Matrix4();
	private final Rectangle face = new Rectangle();

	public PlayerPanel(Painter paint) {
		this.paint = paint;
		this.icons = new TrickIcons(paint);
	}

	public void draw(SeatState seat, float x, float top, float time) {
		float y = top - H;
		if (!RATTLE.active(seat.sinceStruck)) {
			drawStill(seat, x, y, time);
			return;
		}
		still.set(paint.batch.getTransformMatrix());
		float swing = MathUtils.sin(seat.sinceStruck * RATTLE_SPEED) * (1 - RATTLE.progress(seat.sinceStruck));
		paint.batch.setTransformMatrix(rattled.set(still).translate(x + W / 2 + swing * RATTLE_SHIFT, y + H / 2, 0).rotate(0, 0, 1, swing * RATTLE_TILT)
				.translate(-x - W / 2, -y - H / 2, 0));
		drawStill(seat, x, y, time);
		paint.batch.setTransformMatrix(still);
	}

	private void drawStill(SeatState seat, float x, float y, float time) {
		drawFrame(seat, x, y);
		if (FLUSH.active(seat.sinceStruck)) {
			paint.fade(FLUSH_RED * (1 - FLUSH.progress(seat.sinceStruck)));
			paint.frame(paint.assets.button, x, y, W, H);
			paint.fade(1f);
		}
		drawNameAndScore(seat, x, y + H);
		if (seat.showsBags()) {
			drawBags(seat, x + W - INSET, y + ICONS_RISE);
		}
		drawIcons(seat, x, y, time);
		if (SHINE.active(seat.sinceShone)) {
			drawShine(x, y, SHINE.progress(seat.sinceShone));
		}
	}

	private void drawIcons(SeatState seat, float x, float y, float time) {
		if (seat.hasBid()) {
			if (seat.cracked) {
				paint.batch.setColor(Palette.CARD_DIM);
			}
			icons.drawTricks(seat, x, y);
			paint.batch.setColor(Color.WHITE);
			icons.drawLanding(seat, x, y, time);
			if (seat.gilt > 0) {
				icons.gild(seat, x, y);
			}
		} else if (seat.waiting()) {
			icons.drawHourglass(seat, x, y, time);
		}
	}

	private void drawShine(float x, float y, float p) {
		if (paint.clipTo(face.set(x + SHINE_INSET, y + SHINE_INSET, W - 2 * SHINE_INSET, H - 2 * SHINE_INSET))) {
			paint.glowAt(MathUtils.lerp(x - SHINE_W / 2, x + W + SHINE_W / 2, p), y + H / 2, SHINE_W, SHINE_H, paint.faded(Palette.LAMP, SHINE_LIGHT));
			paint.unclip();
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
