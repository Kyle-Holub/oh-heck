package ohheck.table;

import java.util.List;

import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.PracticeCoach;
import ohheck.rules.Match;
import ohheck.ui.Painter;
import ohheck.ui.TipPanel;

/* A practice tip, in a TipPanel pointing at what it's about on the table. */
final class TipBubble {

	private final Rectangle anchor = new Rectangle();
	private final TipPanel panel;
	private final TableScene scene;
	private final TableLayout layout;
	private final OverlayTargets targets;

	TipBubble(Painter paint, TableScene scene, TableLayout layout, OverlayTargets targets) {
		this.panel = new TipPanel(paint);
		this.scene = scene;
		this.layout = layout;
		this.targets = targets;
	}

	void draw(PracticeCoach.Tip tip, Match match, List<Integer> ranked) {
		panel.draw(tip.text(), anchorOf(tip, match, ranked) ? anchor : null, layout.w, layout.h);
	}

	private boolean anchorOf(PracticeCoach.Tip tip, Match match, List<Integer> ranked) {
		switch (tip.anchor()) {
		case DEALER:
			anchor.set(layout.panelX(match.dealer()), layout.panelTop(match.dealer()) - PlayerPanel.H, PlayerPanel.W, PlayerPanel.H);
			return true;
		case TALLY:
			anchor.set(layout.tally);
			return true;
		case TRACKER:
			anchor.set(layout.tracker);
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
			ScoreCard.rowArea(layout.w / 2, layout.centreY(), ranked.indexOf(tip.number()), anchor);
			return true;
		default:
			return false;
		}
	}
}
