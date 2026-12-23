package ohheck.screens;

import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Briefing;
import ohheck.ui.CardArt;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TipPanel;

/*
 * A briefing of what is about to happen, over the campaign: a chapter's as tips over the hall (and its Board arrow)
 * or over its notice board, as in the practice round, each ringing what it is about, tapped through, the last tap closing
 * it; a stage's as a StageBriefing over a darkened backdrop.
 */
final class BriefingView {

	private static final Tween LAYING = Tween.over(0.35f, Ease.OUT);

	private final Painter paint;
	private final StageBriefing stage;
	private final StageHall hall;
	private final NoticeBoard board;
	private final Rectangle toBoard;
	private final TipPanel tips;
	private Briefing briefing;
	private Runnable afterBriefing;
	private int page;
	private float briefedFor, w, h;
	private boolean onBoard;

	BriefingView(Painter paint, CardArt art, StageHall hall, NoticeBoard board, Rectangle toBoard) {
		this.board = board;
		this.toBoard = toBoard;
		this.paint = paint;
		this.hall = hall;
		this.tips = new TipPanel(paint);
		this.stage = new StageBriefing(paint, art);
	}

	boolean showing() {
		return briefing != null;
	}

	boolean showingTips() {
		return showing() && !briefing.isStage();
	}

	String tag() {
		return briefing.tag();
	}

	void close() {
		briefing = null;
	}

	void update(float dt) {
		briefedFor += dt;
	}

	void show(Briefing b, Runnable then) {
		briefing = b;
		afterBriefing = then;
		briefedFor = 0;
		page = 0;
		stage.show(b);
	}

	void go() {
		Runnable then = afterBriefing;
		briefing = null;
		then.run();
	}

	void back() {
		if (!briefing.isStage() && page > 0) {
			page--;
		} else {
			briefing = null;
		}
	}

	void tap(float x, float y, boolean backTapped) {
		if (briefing.isStage()) {
			if (backTapped) {
				briefing = null;
			} else if (stage.goAt(x, y)) {
				go();
			}
			return;
		}
		if (backTapped) {
			back();
		} else if (page < briefing.pages().size() - 1) {
			page++;
			briefedFor = LAYING.end() / 2;
		} else {
			go();
		}
	}

	void draw(float width, float height, boolean facingBoard) {
		w = width;
		h = height;
		onBoard = facingBoard;
		if (showingTips()) {
			drawTip(briefing.pages().get(page));
			return;
		}
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		stage.draw(LAYING.progress(briefedFor), w, h);
	}

	private void drawTip(Briefing.Page p) {
		Rectangle about = onBoard ? boardAnchor(p.picture()) : hallAnchor(p.picture());
		tips.draw(p.line(), about, w, h);
	}

	private Rectangle hallAnchor(Briefing.Picture picture) {
		return switch (picture) {
		case WIN -> hall.arch(StageHall.FIRST);
		case TWIST -> hall.arch(StageHall.THIRD);
		case SHOTS, INFO -> toBoard;
		default -> null;
		};
	}

	private Rectangle boardAnchor(Briefing.Picture picture) {
		return switch (picture) {
		case WIN -> board.tally();
		case SHOTS -> board.puzzle(0);
		case INFO -> board.toDoors();
		case RULE -> board.ruleCard();
		case HABIT -> board.newHabits();
		case ENVELOPE -> board.envelope().bounds();
		default -> null;
		};
	}
}
