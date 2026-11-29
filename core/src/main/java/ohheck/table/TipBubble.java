package ohheck.table;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.campaign.PracticeCoach;
import ohheck.rules.Match;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* A practice tip: the table dimmed around what it's about, ringed in gold, and the tip's text in a panel beside it. */
final class TipBubble {

	private static final float TIP_W = 440, TIP_PAD = 18, TIP_GAP = 18, TIP_RING = 6, TIP_LINE = 3;
	private static final String TIP_TAP = "Tap to continue";
	private final Rectangle anchor = new Rectangle();

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;
	private final OverlayTargets targets;

	TipBubble(Painter paint, TableScene scene, TableLayout layout, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.layout = layout;
		this.targets = targets;
	}

	void draw(PracticeCoach.Tip tip, Match match) {
		boolean pointed = anchorOf(tip, match);
		float hx = anchor.x - TIP_RING, hy = anchor.y - TIP_RING, hw = anchor.width + 2 * TIP_RING, hh = anchor.height + 2 * TIP_RING;
		paint.fade(0.5f);
		if (pointed) {
			paint.rect(0, 0, layout.w, hy, Palette.BACKDROP);
			paint.rect(0, hy + hh, layout.w, layout.h - hy - hh, Palette.BACKDROP);
			paint.rect(0, hy, hx, hh, Palette.BACKDROP);
			paint.rect(hx + hw, hy, layout.w - hx - hw, hh, Palette.BACKDROP);
		} else {
			paint.rect(0, 0, layout.w, layout.h, Palette.BACKDROP);
		}
		paint.fade(1f);
		if (pointed) {
			paint.rect(hx, hy, hw, TIP_LINE, Palette.GOLD);
			paint.rect(hx, hy + hh - TIP_LINE, hw, TIP_LINE, Palette.GOLD);
			paint.rect(hx, hy, TIP_LINE, hh, Palette.GOLD);
			paint.rect(hx + hw - TIP_LINE, hy, TIP_LINE, hh, Palette.GOLD);
		}
		BitmapFont f = paint.ui(1.05f, Palette.CREAM);
		paint.glyphs.setText(f, tip.text(), Palette.CREAM, TIP_W - 2 * TIP_PAD, Align.left, true);
		float bh = paint.glyphs.height + 2 * TIP_PAD + 26, bw = TIP_W;
		float cx = pointed ? anchor.x + anchor.width / 2 : layout.w / 2;
		float by = !pointed ? layout.h / 2 - bh / 2
				: anchor.y + anchor.height / 2 > layout.h / 2 ? anchor.y - TIP_GAP - TIP_RING - bh : anchor.y + anchor.height + TIP_GAP + TIP_RING;
		float bx = MathUtils.clamp(cx - bw / 2, 12, layout.w - 12 - bw);
		by = MathUtils.clamp(by, 12, layout.h - 12 - bh);
		paint.frame(paint.assets.panelTurn, bx, by, bw, bh);
		f.draw(paint.batch, tip.text(), bx + TIP_PAD, by + bh - TIP_PAD, bw - 2 * TIP_PAD, Align.left, true);
		paint.text(paint.ui(0.9f, Palette.GOLD), TIP_TAP, bx + bw - TIP_PAD, by + TIP_PAD + 8, false);
	}

	private boolean anchorOf(PracticeCoach.Tip tip, Match match) {
		switch (tip.anchor()) {
		case DEALER:
			anchor.set(layout.panelX(match.dealer()), layout.panelTop(match.dealer()) - PlayerPanel.H, PlayerPanel.W, PlayerPanel.H);
			return true;
		case TALLY:
			anchor.set(10, layout.h - 58, 150, 50);
			return true;
		case TRACKER:
			anchor.set(10, layout.h - 100, 150, 38);
			return true;
		case TRUMP:
			anchor.set(layout.trumpX(), layout.trumpY(), layout.trumpW(), layout.trumpH());
			return true;
		case CARD:
			int i = scene.layout().handOrder.indexOf(tip.card());
			if (i < 0 || i >= scene.layout().handRects.size()) {
				return false;
			}
			anchor.set(scene.layout().handRects.get(i));
			return true;
		case BID:
			Rectangle b = targets.bid(tip.number());
			if (b == null || b.width <= 0) {
				return false;
			}
			anchor.set(b);
			return true;
		case SCORE_ROW:
			anchor.set(layout.w / 2 - ScoreCard.W / 2, layout.centreY() - ScoreCard.H / 2, ScoreCard.W, ScoreCard.H);
			return true;
		default:
			return false;
		}
	}
}
