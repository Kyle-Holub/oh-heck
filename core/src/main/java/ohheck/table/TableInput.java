package ohheck.table;

import java.util.List;

import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.PracticeCoach;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Suit;
import ohheck.ui.Wording;

/* Turns touches at the table into actions. */
public final class TableInput {

	private static final float DRAG_START = 12f, DROP_ABOVE_HAND = 10, EMPTY_HAND_TOP = 150;

	private final TableScene scene;
	private final TableActions actions;
	private final OverlayTargets targets;

	private boolean menuOpen;
	private MenuItem asking;
	private Card pressed, hovered, refused;
	private float refusedAt = -99;
	private float downY;
	private boolean dragging;
	private float dragX, dragY;

	TableInput(TableScene scene, TableActions actions, OverlayTargets targets) {
		this.scene = scene;
		this.actions = actions;
		this.targets = targets;
	}

	boolean menuOpen() {
		return menuOpen;
	}

	MenuItem asking() {
		return asking;
	}

	boolean dragging() {
		return dragging;
	}

	Card pressed() {
		return pressed;
	}

	Card hovered() {
		return dragging ? null : hovered;
	}

	Card refused() {
		return refused;
	}

	float refusedFor() {
		return scene.time() - refusedAt;
	}

	float dragX() {
		return dragX;
	}

	float dragY() {
		return dragY;
	}

	public void touchDown(float x, float y) {
		clearTouch();
		int i = cardAt(x, y);
		if (i < 0 || menuOpen) {
			return;
		}
		hovered = scene.layout().handOrder.get(i);
		downY = y;
		if (scene.humanCanPlay()) {
			pressed = hovered;
			dragX = x;
			dragY = y;
		}
	}

	public void touchDragged(float x, float y) {
		if (hovered == null) {
			return;
		}
		if (!dragging) {
			int i = cardAt(x, y);
			Card under = i >= 0 ? scene.layout().handOrder.get(i) : hovered;
			if (under != hovered) {
				hovered = under;
				actions.touchedCard();
				if (pressed != null) {
					pressed = under;
				}
			}
		}
		if (pressed == null) {
			return;
		}
		if (!dragging && y - downY > DRAG_START && scene.playable(pressed)) {
			dragging = true;
		}
		dragX = x;
		dragY = y;
	}

	public boolean touchUp(float x, float y) {
		if (!dragging) {
			pressed = null;
			hovered = null;
			return false;
		}
		Card c = pressed;
		clearTouch();
		if (y > handTop() + DROP_ABOVE_HAND && scene.humanCanPlay()) {
			actions.play(c);
		}
		return true;
	}

	private float handTop() {
		List<Rectangle> hand = scene.layout().handRects;
		return hand.isEmpty() ? EMPTY_HAND_TOP : hand.get(0).y + hand.get(0).height;
	}

	public void tap(float x, float y) {
		if (!menuOpen && takenAboveTheTable(x, y)) {
			return;
		}
		if (menuOpen && asking != null) {
			answer(x, y);
		} else if (menuOpen) {
			MenuItem item = targets.menuItemAt(x, y);
			if (item != null) {
				choose(item);
			}
		} else if (targets.hit(OverlayTargets.Button.MENU, x, y)) {
			openMenu();
		} else if (targets.hit(OverlayTargets.Button.FORCE_WIN, x, y)) {
			actions.forceWin();
		} else {
			scene.state().tap(this, x, y);
		}
	}

	private boolean takenAboveTheTable(float x, float y) {
		if (scene.finishing() || scene.tip() != null && !tapGoesPastTip()) {
			return true;
		}
		return actions.tapStopwatch(x, y) || actions.tapChallenge(x, y);
	}

	private boolean tapGoesPastTip() {
		boolean pointsAtBids = scene.tip().anchor() == PracticeCoach.Anchor.BID;
		actions.dismissTip();
		return pointsAtBids;
	}

	void skip() {
		actions.skip();
	}

	void nextHand() {
		targets.review(OverlayTargets.REVIEW_CLOSED);
		actions.nextHand();
	}

	void tapResults(float x, float y) {
		if (!tapTricks(x, y)) {
			nextHand();
		}
	}

	void tapShotOver(float x, float y) {
		if (tapTricks(x, y)) {
			return;
		}
		if (targets.hit(OverlayTargets.Button.SHOT_AGAIN, x, y)) {
			replayShot();
		} else if (targets.hit(OverlayTargets.Button.SHOT_BACK, x, y)) {
			actions.leaveTable();
		}
	}

	private boolean tapTricks(float x, float y) {
		if (targets.review() != OverlayTargets.REVIEW_CLOSED) {
			tapReview(x, y);
			return true;
		}
		if (targets.hit(OverlayTargets.Button.TRICKS, x, y)) {
			targets.review(OverlayTargets.REVIEW_ALL);
			return true;
		}
		return false;
	}

	private void replayShot() {
		if (scene.shot().solved()) {
			actions.leaveTable();
		} else {
			actions.playAgain();
		}
	}

	private void tapReview(float x, float y) {
		int open = targets.review();
		if (targets.hit(OverlayTargets.Button.REVIEW_CLOSE, x, y)) {
			targets.review(OverlayTargets.REVIEW_CLOSED);
		} else if (open >= 0 && targets.hit(OverlayTargets.Button.REVIEW_BACK, x, y)) {
			targets.review(OverlayTargets.REVIEW_ALL);
		} else if (open == OverlayTargets.REVIEW_ALL && targets.trickAt(x, y) >= 0) {
			targets.review(targets.trickAt(x, y));
		}
	}

	void tapTurn(float x, float y) {
		Match m = scene.match();
		if (m.currentSeat() != Seating.YOU) {
			skip();
			return;
		}
		if (m.choosing()) {
			tapChoice(x, y);
		} else if (m.swapping()) {
			tapWidow(x, y);
		} else if (m.pickingTrump()) {
			Suit s = targets.suitAt(x, y);
			if (s != null) {
				actions.pickTrump(s);
			}
		} else if (m.phase() == Match.Phase.BIDDING) {
			tapBid(x, y);
		} else {
			tapCard(x, y);
		}
	}

	void tapGameOver(float x, float y) {
		if (!scene.resultsShown()) {
			actions.skipGameEnd();
		} else if (targets.hit(OverlayTargets.Button.CONTINUE, x, y)) {
			actions.leaveTable();
		} else if (targets.hit(OverlayTargets.Button.RETRY, x, y)) {
			actions.playAgain();
		}
	}

	private void tapChoice(float x, float y) {
		if (targets.hit(OverlayTargets.Button.KEEP_CARD, x, y)) {
			actions.keepOrRefuse(true);
		} else if (targets.hit(OverlayTargets.Button.TAKE_HIDDEN, x, y)) {
			actions.keepOrRefuse(false);
		}
	}

	private void tapWidow(float x, float y) {
		int w = targets.widowAt(x, y);
		if (w >= 0) {
			targets.chooseWidow(w == targets.widowChoice() ? -1 : w);
			actions.liftWidow();
			return;
		}
		if (targets.hit(OverlayTargets.Button.KEEP_HAND, x, y)) {
			targets.chooseWidow(-1);
			actions.swapWidow(null, null);
			return;
		}
		int i = cardAt(x, y);
		if (i >= 0 && targets.widowChoice() >= 0) {
			Card take = scene.match().widow().get(targets.widowChoice());
			targets.chooseWidow(-1);
			actions.swapWidow(scene.layout().handOrder.get(i), take);
		}
	}

	private void tapBid(float x, float y) {
		if (!scene.flow().handSorted()) {
			return;
		}
		int b = targets.bidAt(x, y);
		if (b >= 0 && !actions.bid(b)) {
			actions.refuseBid(b);
			actions.hint(Wording.dealerCantBid(b, scene.match().handSize()));
		}
	}

	private void tapCard(float x, float y) {
		int i = cardAt(x, y);
		if (i < 0) {
			return;
		}
		Card c = scene.layout().handOrder.get(i);
		if (!scene.match().isLegalPlay(Seating.YOU, c)) {
			refused = c;
			refusedAt = scene.time();
			actions.refuseCard(c);
			Suit led = scene.match().leadSuit();
			actions.hint(led == null ? Wording.TRUMPS_NOT_BROKEN : Wording.mustFollow(led));
			return;
		}
		if (!scene.playable(c)) {
			return;
		}
		actions.play(c);
	}

	private int cardAt(float x, float y) {
		for (int i = scene.layout().handRects.size() - 1; i >= 0; i--) {
			if (scene.layout().handRects.get(i).contains(x, y)) {
				return i;
			}
		}
		return -1;
	}

	void clearTouch() {
		pressed = null;
		hovered = null;
		dragging = false;
	}

	public void back() {
		if (targets.review() >= 0) {
			targets.review(OverlayTargets.REVIEW_ALL);
		} else if (targets.review() == OverlayTargets.REVIEW_ALL) {
			targets.review(OverlayTargets.REVIEW_CLOSED);
		} else if (asking != null) {
			asking = null;
		} else if (menuOpen) {
			menuOpen = false;
		} else {
			openMenu();
		}
	}

	void openMenu() {
		menuOpen = true;
		asking = null;
		clearTouch();
	}

	private void choose(MenuItem item) {
		if (item.asksFirst()) {
			asking = item;
			return;
		}
		if (item.closesMenu()) {
			menuOpen = false;
		}
		item.choose(actions);
	}

	private void answer(float x, float y) {
		MenuItem item = asking;
		if (targets.hit(OverlayTargets.Button.CONFIRM, x, y)) {
			asking = null;
			menuOpen = false;
			item.choose(actions);
		} else if (targets.hit(OverlayTargets.Button.CANCEL, x, y)) {
			asking = null;
		}
	}
}
