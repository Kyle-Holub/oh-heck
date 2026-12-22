package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The buttons in the table's corner (Menu, the stopwatch, a campaign table's dare, dev mode's way through), and what the
 * stopwatch and the dare pop up, one at a time.
 */
final class TableButtons {

	private static final float BUTTON_H = 38, GAP = 10, MENU_W = 2 * BUTTON_H + GAP, MENU_Y = 10, WATCH_ICON = 28, CHALLENGE_RING = 30, CHALLENGE_DIM = 0.6f;

	private final Painter paint;
	private final TableScene scene;
	private final OverlayTargets targets;
	private final TableLayout layout;
	private final Stopwatch stopwatch;
	private final ChallengePopup challenge;
	private final Rectangle screen = new Rectangle();

	TableButtons(Painter paint, TableScene scene, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.targets = targets;
		this.layout = scene.layout();
		this.stopwatch = new Stopwatch(paint);
		this.challenge = new ChallengePopup(paint);
	}

	void pressStopwatch() {
		challenge.hide();
		stopwatch.press();
	}

	Stopwatch.Tap tapStopwatch(float x, float y) {
		Stopwatch.Tap tap = stopwatch.tap(x, y, targets.button(OverlayTargets.Button.STOPWATCH));
		if (tap == Stopwatch.Tap.SHOWN) {
			challenge.hide();
		}
		return tap;
	}

	void pressChallenge() {
		stopwatch.hide();
		challenge.press();
	}

	boolean tapChallenge(float x, float y) {
		boolean tapped = challenge.tap(x, y, targets.button(OverlayTargets.Button.CHALLENGE));
		if (tapped) {
			stopwatch.hide();
		}
		return tapped;
	}

	String tag() {
		return stopwatch.tag() + challenge.tag();
	}

	void update(float step) {
		stopwatch.update(step);
		challenge.update(step);
	}

	void drawPopups() {
		stopwatch.draw(targets.button(OverlayTargets.Button.STOPWATCH), screen.set(0, 0, layout.w, layout.h), scene.match().clock());
		challenge.draw(scene.challenge(), scene.match(), targets.button(OverlayTargets.Button.CHALLENGE), layout.w);
	}

	void draw() {
		Rectangle menuButton = targets.button(OverlayTargets.Button.MENU).set(layout.w - TableLayout.EDGE - MENU_W, MENU_Y, MENU_W, BUTTON_H);
		paint.frame(paint.assets.buttonAlt, menuButton.x, menuButton.y, menuButton.width, menuButton.height);
		BitmapFont f = paint.ui(1.2f, Palette.CREAM);
		paint.textIn(f, "Menu", menuButton);
		float above = menuButton.y + menuButton.height + GAP;
		Rectangle watch = targets.button(OverlayTargets.Button.STOPWATCH).set(menuButton.x + menuButton.width - BUTTON_H, above, BUTTON_H,
				BUTTON_H);
		paint.frame(paint.assets.buttonAlt, watch.x, watch.y, watch.width, watch.height);
		paint.batch.draw(paint.assets.stopwatchIcon, watch.x + (watch.width - WATCH_ICON) / 2, watch.y + (watch.height - WATCH_ICON) / 2, WATCH_ICON,
				WATCH_ICON);
		drawChallengeButton(menuButton);
		Rectangle win = targets.button(OverlayTargets.Button.FORCE_WIN);
		String dev = scene.devButton();
		if (dev != null) {
			win.set(menuButton.x - GAP - MENU_W, MENU_Y, MENU_W, BUTTON_H);
			paint.frame(paint.assets.button, win.x, win.y, win.width, win.height);
			paint.textIn(f, dev, win);
		} else {
			win.set(0, 0, 0, 0);
		}
	}

	private void drawChallengeButton(Rectangle menuButton) {
		Rectangle button = targets.button(OverlayTargets.Button.CHALLENGE);
		ChallengeView c = scene.challenge();
		if (c == null || scene.state() == TableState.GAME_OVER) {
			button.set(0, 0, 0, 0);
			return;
		}
		button.set(menuButton.x, menuButton.y + menuButton.height + GAP, BUTTON_H, BUTTON_H);
		paint.frame(paint.assets.buttonAlt, button.x, button.y, button.width, button.height);
		float ring = CHALLENGE_RING, rx = button.x + (button.width - ring) / 2, ry = button.y + (button.height - ring) / 2;
		paint.batch.setColor(1, 1, 1, c.met(scene.match()) ? 1 : CHALLENGE_DIM);
		paint.batch.draw(paint.assets.emblem(c.chapter.emblem), rx + ring / 4, ry + ring / 4, ring / 2, ring / 2);
		paint.batch.draw(paint.assets.giltRing, rx, ry, ring, ring);
		paint.batch.setColor(Color.WHITE);
	}
}
