package ohheck.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

/*
 * A tip over the screen, tapped away: everything but what it's about dimmed, that ringed in gold, and the tip's text in
 * a panel beside it. A tip about nothing in particular dims the whole screen and sits in the middle.
 */
public final class TipPanel {

	private static final float W = 440, PAD = 18, GAP = 18, RING = 6, LINE = 3;
	private static final String TAP = "Tap to continue";

	private final Painter paint;

	public TipPanel(Painter paint) {
		this.paint = paint;
	}

	public void draw(String text, Rectangle about, float w, float h) {
		boolean pointed = about != null;
		float hx = pointed ? about.x - RING : 0, hy = pointed ? about.y - RING : 0;
		float hw = pointed ? about.width + 2 * RING : 0, hh = pointed ? about.height + 2 * RING : 0;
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
		if (pointed) {
			paint.rect(hx, hy, hw, LINE, Palette.GOLD);
			paint.rect(hx, hy + hh - LINE, hw, LINE, Palette.GOLD);
			paint.rect(hx, hy, LINE, hh, Palette.GOLD);
			paint.rect(hx + hw - LINE, hy, LINE, hh, Palette.GOLD);
		}
		BitmapFont f = paint.ui(1.05f, Palette.CREAM);
		paint.glyphs.setText(f, text, Palette.CREAM, W - 2 * PAD, Align.left, true);
		float bh = paint.glyphs.height + 2 * PAD + 26, bw = W;
		float cx = pointed ? about.x + about.width / 2 : w / 2;
		float by = !pointed ? h / 2 - bh / 2
				: about.y + about.height / 2 > h / 2 ? about.y - GAP - RING - bh : about.y + about.height + GAP + RING;
		float bx = MathUtils.clamp(cx - bw / 2, 12, w - 12 - bw);
		by = MathUtils.clamp(by, 12, h - 12 - bh);
		paint.frame(paint.assets.panelTurn, bx, by, bw, bh);
		f.draw(paint.batch, text, bx + PAD, by + bh - PAD, bw - 2 * PAD, Align.left, true);
		paint.text(paint.ui(0.9f, Palette.GOLD), TAP, bx + bw - PAD, by + PAD + 8, false);
	}
}
