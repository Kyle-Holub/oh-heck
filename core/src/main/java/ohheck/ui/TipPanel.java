package ohheck.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

/*
 * A tip over the screen, tapped away: everything but what it's about dimmed, that ringed in gold (unless it frames itself), and the tip's text in
 * a panel beside it: below it if it sits high on the screen, above it if low, else whichever has room, else to its side.
 * A tip about nothing in particular dims the whole screen and sits in the middle.
 */
public final class TipPanel {

	private static final float W = 440, PAD = 18, GAP = 18, RING = 6, LINE = 3, MARGIN = 12;
	private static final String TAP = "Tap to continue";

	private final Painter paint;

	public TipPanel(Painter paint) {
		this.paint = paint;
	}

	public void draw(String text, Rectangle about, float w, float h) {
		draw(text, about, true, w, h);
	}

	public void draw(String text, Rectangle about, boolean ringed, float w, float h) {
		boolean pointed = about != null;
		float ring = ringed ? RING : 0;
		float hx = pointed ? about.x - ring : 0, hy = pointed ? about.y - ring : 0;
		float hw = pointed ? about.width + 2 * ring : 0, hh = pointed ? about.height + 2 * ring : 0;
		paint.fade(0.5f);
		if (pointed) {
			paint.rect(0, 0, w, hy, Palette.BACKDROP);
			paint.rect(0, hy + hh, w, h - hy - hh, Palette.BACKDROP);
			paint.rect(0, hy, hx, hh, Palette.BACKDROP);
			paint.rect(hx + hw, hy, w - hx - hw, hh, Palette.BACKDROP);
		} else {
			paint.rect(0, 0, w, h, Palette.BACKDROP);
		}
		paint.fade(1f);
		if (pointed && ringed) {
			paint.rect(hx, hy, hw, LINE, Palette.GOLD);
			paint.rect(hx, hy + hh - LINE, hw, LINE, Palette.GOLD);
			paint.rect(hx, hy, LINE, hh, Palette.GOLD);
			paint.rect(hx + hw - LINE, hy, LINE, hh, Palette.GOLD);
		}
		BitmapFont f = paint.ui(1.05f, Palette.CREAM);
		paint.glyphs.setText(f, text, Palette.CREAM, W - 2 * PAD, Align.left, true);
		float bh = paint.glyphs.height + 2 * PAD + 26, bw = W;
		float cx = pointed ? about.x + about.width / 2 : w / 2, bx = cx - bw / 2, by = h / 2 - bh / 2;
		if (pointed) {
			float below = about.y - GAP - RING - bh, above = about.y + about.height + GAP + RING;
			boolean fitsBelow = below >= MARGIN, fitsAbove = above + bh <= h - MARGIN;
			float right = about.x + about.width + GAP + RING, left = about.x - GAP - RING - bw;
			boolean high = about.y + about.height / 2 > h / 2;
			if (fitsBelow && (high || !fitsAbove)) {
				by = below;
			} else if (fitsAbove) {
				by = above;
			} else {
				bx = right + bw <= w - MARGIN ? right : left;
				by = about.y + about.height / 2 - bh / 2;
			}
		}
		bx = MathUtils.clamp(bx, MARGIN, w - MARGIN - bw);
		by = MathUtils.clamp(by, MARGIN, h - MARGIN - bh);
		paint.frame(paint.assets.panelTurn, bx, by, bw, bh);
		f.draw(paint.batch, text, bx + PAD, by + bh - PAD, bw - 2 * PAD, Align.left, true);
		paint.text(paint.ui(0.9f, Palette.GOLD), TAP, bx + bw - PAD, by + PAD + 8, false);
	}
}
