package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;

import ohheck.rules.RuleSet;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Pulse;

/*
 * A placard's trick icons: the bid and the tricks taken, or an hourglass before the bid. When a hand is scored your bid's icons
 * flash gold if you made it, or dim if you were set.
 */
final class TrickIcons {

	private static final float ICON_GAP = 3, ICON_ASPECT = 18f / 14f;
	private static final float ICON_MAX_W = 28, ICON_ROOM_H = 42, BAG_ROOM = 40;
	private static final Color BID_FADE = new Color(1f, 1f, 1f, 0.32f);
	private static final float GILT_GLOW = 0.9f;
	private static final Pulse YOUR_SAND = new Pulse(0.75f, 0.25f, 4f);
	private static final float STILL_SAND = 0.55f;

	private final Painter paint;
	private final Color was = new Color();
	private final Rectangle spot = new Rectangle();
	private float iw, ih;
	private int rows, perRow;

	TrickIcons(Painter paint) {
		this.paint = paint;
	}

	void measure(SeatState seat) {
		rows = rows(seat.handSize);
		perRow = perRow(seat.handSize);
		iw = iconWidth(seat);
		ih = iw * ICON_ASPECT;
	}

	private static int rows(int handSize) {
		return handSize > RuleSet.USUAL_CARDS ? 2 : 1;
	}

	private static int perRow(int handSize) {
		return (Math.max(1, handSize) + rows(handSize) - 1) / rows(handSize);
	}

	private float iconWidth(SeatState seat) {
		float room = PlayerPanel.W - 2 * PlayerPanel.INSET - (seat.showsBags() ? BAG_ROOM : 0);
		float fitsRow = room / perRow - ICON_GAP;
		float fitsRows = ((ICON_ROOM_H - (rows - 1) * ICON_GAP) / rows) / ICON_ASPECT;
		return Math.min(ICON_MAX_W, Math.min(fitsRow, fitsRows));
	}

	private float iconsWidth(SeatState seat) {
		int shown = Math.max(1, Math.max(seat.bid, seat.won));
		return Math.min(shown, perRow) * (iw + ICON_GAP) - ICON_GAP;
	}

	void gild(SeatState seat, float x, float y) {
		float tall = ih * rows, w = iconsWidth(seat);
		paint.glow(x - iw, y - tall / 2, w + 2 * iw, tall * 2, paint.faded(Palette.GOLD_LIGHT, GILT_GLOW * seat.gilt));
	}

	void drawHourglass(SeatState seat, float x, float y, float time) {
		float a = seat.turn ? YOUR_SAND.at(time) : STILL_SAND;
		paint.batch.setColor(1f, 1f, 1f, a);
		paint.batch.draw(paint.assets.waitingIcon, x, y, iw, ih);
		paint.batch.setColor(Color.WHITE);
	}

	void drawTricks(SeatState seat, float x, float y) {
		int bid = seat.bid, won = seat.won;
		int tricks = Math.max(bid, won), first = bid == 0 && won == 0 ? 1 : 0;
		float topRow = y + (rows - 1) * (ih + ICON_GAP);
		float sx = seat.flip * (1 + seat.stamp), sy = 1 + seat.stamp, dx = iw * (1 - sx) / 2, dy = ih * (1 - sy) / 2, dw = iw * sx, dh = ih * sy;
		if (first == 1) {
			paint.batch.draw(paint.assets.zeroIcon, x + dx, topRow + dy, dw, dh);
		}
		for (int i = 0; i < tricks; i++) {
			int k = first + i;
			float ix = x + (k % perRow) * (iw + ICON_GAP), iy = topRow - (k / perRow) * (ih + ICON_GAP);
			ix += dx;
			iy += dy;
			drawIcon(i, seat, spot.set(ix, iy, dw, dh));
		}
	}

	private void drawIcon(int i, SeatState seat, Rectangle at) {
		Assets assets = paint.assets;
		if (i < Math.min(seat.bid, seat.won)) {
			paint.batch.draw(assets.trickIcon, at.x, at.y, at.width, at.height);
		} else if (i < seat.bid) {
			was.set(paint.batch.getColor());
			paint.batch.setColor(BID_FADE.r * was.r, BID_FADE.g * was.g, BID_FADE.b * was.b, BID_FADE.a * was.a);
			paint.batch.draw(assets.trickIcon, at.x, at.y, at.width, at.height);
			paint.batch.setColor(was);
		} else {
			paint.batch.draw(assets.overIcon, at.x, at.y, at.width, at.height);
		}
	}
}
