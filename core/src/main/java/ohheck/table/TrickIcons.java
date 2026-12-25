package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.RuleSet;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Pulse;

/*
 * A placard's trick icons: the bid and the tricks taken, or an hourglass before the bid. The newest trick pops as it lands, your
 * first one over your bid slamming down instead, and a gold rim stays round your icons while you are right on your bid. When a hand is
 * scored your bid's icons flash gold if you made it, or dim if you were set.
 */
final class TrickIcons {

	static final Tween SLAM = Tween.over(0.16f, Ease.IN);
	private static final float ICON_GAP = 3, ICON_ASPECT = 18f / 14f;
	private static final float ICON_MAX_W = 28, ICON_ROOM_H = 42, BAG_ROOM = 40;
	private static final Color BID_FADE = new Color(1f, 1f, 1f, 0.32f);
	private static final float GILT_GLOW = 0.9f;
	private static final Pulse YOUR_SAND = new Pulse(0.75f, 0.25f, 4f), RIM_BREATH = new Pulse(0.75f, 0.25f, 3f);
	private static final float STILL_SAND = 0.55f;
	private static final float POP_SIZE = 0.55f, SLAM_SIZE = 2, LAND_GLOW = 0.9f, LAND_GLOW_SIZE = 3.6f, SHIMMER_SIZE = 2.6f, SHIMMER_STEP = 0.13f, RIM_GAP = 4;
	private static final Tween POP = Tween.over(0.28f, Ease.OUT), LANDED = Tween.over(0.4f, Ease.LINEAR),
			SHIMMER = Tween.over(0.42f, Ease.LINEAR).after(0.12f), RIM = Tween.over(0.4f, Ease.OUT).after(0.45f);

	private final Painter paint;
	private final Color was = new Color();
	private final Rectangle spot = new Rectangle();

	TrickIcons(Painter paint) {
		this.paint = paint;
	}

	private static int rows(int handSize) {
		return handSize > RuleSet.USUAL_CARDS ? 2 : 1;
	}

	private static int perRow(int handSize) {
		return (Math.max(1, handSize) + rows(handSize) - 1) / rows(handSize);
	}

	private static float width(int handSize, boolean bags) {
		int rows = rows(handSize);
		float room = PlayerPanel.W - 2 * PlayerPanel.INSET - (bags ? BAG_ROOM : 0);
		float fitsRow = room / perRow(handSize) - ICON_GAP;
		float fitsRows = ((ICON_ROOM_H - (rows - 1) * ICON_GAP) / rows) / ICON_ASPECT;
		return Math.min(ICON_MAX_W, Math.min(fitsRow, fitsRows));
	}

	static Rectangle place(int i, int handSize, boolean bags, Rectangle out) {
		int perRow = perRow(handSize);
		float w = width(handSize, bags), h = w * ICON_ASPECT;
		return out.set(PlayerPanel.INSET + i % perRow * (w + ICON_GAP), PlayerPanel.ICONS_RISE + (rows(handSize) - 1 - i / perRow) * (h + ICON_GAP), w, h);
	}

	private Rectangle place(int i, SeatState seat, float x, float y) {
		place(i, seat.handSize, seat.showsBags(), spot);
		return spot.setPosition(x + spot.x, y + spot.y);
	}

	private Rectangle around(SeatState seat, float x, float y) {
		int shown = Math.max(1, Math.max(seat.bid, seat.won)), across = Math.min(shown, perRow(seat.handSize));
		place(0, seat, x, y);
		float top = spot.y + spot.height;
		float w = across * (spot.width + ICON_GAP) - ICON_GAP;
		place(shown - 1, seat, x, y);
		return spot.set(x + PlayerPanel.INSET, spot.y, w, top - spot.y);
	}

	void gild(SeatState seat, float x, float y) {
		Rectangle r = around(seat, x, y);
		paint.glowAt(Painter.midX(r), Painter.midY(r), r.width + 2 * ICON_MAX_W, r.height * 2, paint.faded(Palette.GOLD_LIGHT, GILT_GLOW * seat.gilt));
	}

	void drawHourglass(SeatState seat, float x, float y, float time) {
		Rectangle at = place(0, seat, x, y);
		float a = seat.turn ? YOUR_SAND.at(time) : STILL_SAND;
		paint.batch.setColor(1f, 1f, 1f, a);
		paint.batch.draw(paint.assets.waitingIcon, at.x, at.y, at.width, at.height);
		paint.batch.setColor(Color.WHITE);
	}

	void drawTricks(SeatState seat, float x, float y) {
		int tricks = Math.max(seat.bid, seat.won);
		float across = seat.flip * (1 + seat.stamp), up = 1 + seat.stamp;
		if (tricks == 0) {
			Rectangle at = grown(place(0, seat, x, y), across, up);
			paint.batch.draw(paint.assets.zeroIcon, at.x, at.y, at.width, at.height);
		}
		for (int i = 0; i < tricks; i++) {
			float pop = i == seat.won - 1 ? landingSize(seat) : 1;
			drawIcon(i, seat, grown(place(i, seat, x, y), across * pop, up * pop));
		}
	}

	private static float landingSize(SeatState seat) {
		return 1 + (seat.slammed ? SLAM_SIZE * (1 - SLAM.progress(seat.sinceLanded)) : POP_SIZE * (1 - POP.progress(seat.sinceLanded)));
	}

	private static Rectangle grown(Rectangle r, float across, float up) {
		float w = r.width * across, h = r.height * up;
		return r.set(r.x + (r.width - w) / 2, r.y + (r.height - h) / 2, w, h);
	}

	void drawLanding(SeatState seat, float x, float y, float time) {
		if (seat.won == 0) {
			return;
		}
		if (LANDED.active(seat.sinceLanded)) {
			Color c = seat.won > seat.bid ? Palette.RED : Palette.SPARKLE;
			glowOn(place(seat.won - 1, seat, x, y), LAND_GLOW_SIZE, paint.faded(c, LAND_GLOW * (1 - LANDED.progress(seat.sinceLanded))));
		}
		if (!seat.level) {
			return;
		}
		for (int i = 0; i < seat.won; i++) {
			float p = SHIMMER.raw(seat.sinceLanded - i * SHIMMER_STEP);
			if (p > 0 && p < 1) {
				glowOn(place(i, seat, x, y), SHIMMER_SIZE, paint.faded(Palette.SPARKLE, MathUtils.sin(p * MathUtils.PI)));
			}
		}
		Rectangle rim = around(seat, x, y);
		rim.set(rim.x - RIM_GAP, rim.y - RIM_GAP, rim.width + 2 * RIM_GAP, rim.height + 2 * RIM_GAP);
		paint.highlight(rim, RIM.progress(seat.sinceLanded) * RIM_BREATH.at(time));
	}

	private void glowOn(Rectangle icon, float size, Color c) {
		paint.glowAt(Painter.midX(icon), Painter.midY(icon), icon.width * size, c);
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
			was.set(paint.batch.getColor());
			float in = seat.slammed ? SLAM.progress(seat.sinceLanded) : 1;
			paint.batch.setColor(was.r, was.g, was.b, was.a * in);
			paint.batch.draw(assets.overIcon, at.x, at.y, at.width, at.height);
			paint.batch.setColor(was);
		}
	}
}
