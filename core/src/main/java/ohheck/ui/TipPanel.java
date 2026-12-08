package ohheck.ui;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

/*
 * A tip over the screen, tapped away: everything but what it's about dimmed, that ringed in gold, and the tip's text in
 * a panel beside it: below it if it sits high on the screen, above it if low, else whichever has room, else to its side.
 * A tip about nothing in particular dims the whole screen and sits in the middle.
 */
public final class TipPanel {

	private static final float W = 440, PAD = 18, GAP = 18, RING = 6, LINE = 3, MARGIN = 12;
	private static final String TAP = "Tap to continue";

	private final Painter paint;
	private final Rectangle hole = new Rectangle(), box = new Rectangle();

	public TipPanel(Painter paint) {
		this.paint = paint;
	}

	public void draw(String text, Rectangle about, float w, float h) {
		if (about == null) {
			paint.rect(0, 0, w, h, Palette.BACKDROP);
		} else {
			hole.set(about.x - RING, about.y - RING, about.width + 2 * RING, about.height + 2 * RING);
			dimAround(hole, w, h);
			ring(hole);
		}
		BitmapFont f = paint.ui(1.05f, Palette.CREAM);
		paint.glyphs.setText(f, text, Palette.CREAM, W - 2 * PAD, Align.left, true);
		float bh = paint.glyphs.height + 2 * PAD + 26;
		box.set(w / 2 - W / 2, h / 2 - bh / 2, W, bh);
		if (about != null) {
			placeBeside(about, w, h);
		}
		box.x = MathUtils.clamp(box.x, MARGIN, w - MARGIN - box.width);
		box.y = MathUtils.clamp(box.y, MARGIN, h - MARGIN - box.height);
		paint.frame(paint.assets.panelTurn, box.x, box.y, box.width, box.height);
		f.draw(paint.batch, text, box.x + PAD, box.y + box.height - PAD, box.width - 2 * PAD, Align.left, true);
		paint.text(paint.ui(0.9f, Palette.GOLD), TAP, box.x + box.width - PAD, box.y + PAD + 8, false);
	}

	private void dimAround(Rectangle r, float w, float h) {
		paint.rect(0, 0, w, r.y, Palette.BACKDROP);
		paint.rect(0, r.y + r.height, w, h - r.y - r.height, Palette.BACKDROP);
		paint.rect(0, r.y, r.x, r.height, Palette.BACKDROP);
		paint.rect(r.x + r.width, r.y, w - r.x - r.width, r.height, Palette.BACKDROP);
	}

	private void ring(Rectangle r) {
		paint.rect(r.x, r.y, r.width, LINE, Palette.GOLD);
		paint.rect(r.x, r.y + r.height - LINE, r.width, LINE, Palette.GOLD);
		paint.rect(r.x, r.y, LINE, r.height, Palette.GOLD);
		paint.rect(r.x + r.width - LINE, r.y, LINE, r.height, Palette.GOLD);
	}

	private void placeBeside(Rectangle about, float w, float h) {
		float bw = box.width, bh = box.height;
		float below = about.y - GAP - RING - bh, above = about.y + about.height + GAP + RING;
		boolean fitsBelow = below >= MARGIN, fitsAbove = above + bh <= h - MARGIN;
		boolean high = about.y + about.height / 2 > h / 2;
		box.x = about.x + about.width / 2 - bw / 2;
		if (fitsBelow && (high || !fitsAbove)) {
			box.y = below;
		} else if (fitsAbove) {
			box.y = above;
		} else {
			float right = about.x + about.width + GAP + RING, left = about.x - GAP - RING - bw;
			box.x = right + bw <= w - MARGIN ? right : left;
			box.y = about.y + about.height / 2 - bh / 2;
		}
	}
}
