package ohheck.screens;

import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.ui.Assets;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The panel that offers the practice round. Arriving from the title, someone new to the game is first asked whether to
 * learn it that way; the ? in the Play menu's header asks again at any time, its panel closing instead of skipping the
 * tutorial. Skipping it says where the ? is.
 */
final class TutorialAsk {

	private static final Tween ASK_IN = Tween.over(0.3f, Ease.OUT).after(0.55f);
	private static final float RISE = 40;
	private static final float ASK_W = 560, ASK_H = 190, TITLE_DROP = 24, LINE_DROP = 80;
	private static final float ASK_BUTTON_W = 250, BUTTON_H = 46, BUTTONS_RISE = 20, BUTTONS_APART = ASK_BUTTON_W / 2 + 8;
	private static final String ASK_TITLE = "New to Oh Heck?", ASK_LINE = "A short practice round teaches the game as you play.",
			SKIPPED_TITLE = "Tutorial skipped", SKIPPED_LINE = "Play it any time from the ? at the top.";

	private enum Ask {
		NONE, NEW, HELP, SKIPPED
	}

	private final GameHost game;
	private final Painter paint;
	private final Rectangle askPanel = new Rectangle(), teachButton = new Rectangle(), skipButton = new Rectangle();
	private Ask ask = Ask.NONE;
	private float askFor;

	TutorialAsk(GameHost game, Painter paint) {
		this.game = game;
		this.paint = paint;
	}

	void askIfNew() {
		ask = game.settings().knowsHowToPlay() || game.options().autoplayHuman ? Ask.NONE : Ask.NEW;
	}

	void askForHelp() {
		ask = Ask.HELP;
		askFor = ASK_IN.start();
	}

	void skipTutorial() {
		game.settings().setKnowsHowToPlay(true);
		ask = Ask.SKIPPED;
		askFor = ASK_IN.start();
	}

	void restart() {
		askFor = 0;
	}

	void update(float step) {
		askFor += step;
	}

	boolean showing() {
		return ask != Ask.NONE;
	}

	boolean opening() {
		return showing() && !ASK_IN.done(askFor);
	}

	void dismiss() {
		ask = Ask.NONE;
	}

	void draw(float w, float h) {
		float a = ASK_IN.progress(askFor);
		Assets assets = paint.assets;
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		float pw = ASK_W, ph = ASK_H, px = (w - pw) / 2, py = (h - ph) / 2 - (1 - a) * RISE;
		askPanel.set(px, py, pw, ph);
		paint.fade(a);
		paint.frame(assets.panel, px, py, pw, ph);
		boolean skipped = ask == Ask.SKIPPED;
		paint.text(paint.serif(1.7f, Palette.GOLD, a), skipped ? SKIPPED_TITLE : ASK_TITLE, w / 2, py + ph - TITLE_DROP, true);
		paint.text(paint.ui(1.1f, Palette.CREAM, a), skipped ? SKIPPED_LINE : ASK_LINE, w / 2, py + ph - LINE_DROP, true);
		if (skipped) {
			paint.button(Painter.centred(skipButton, w / 2, py + BUTTONS_RISE, ASK_BUTTON_W, BUTTON_H), "Got it", assets.button);
		} else {
			paint.button(Painter.centred(teachButton, w / 2 - BUTTONS_APART, py + BUTTONS_RISE, ASK_BUTTON_W, BUTTON_H), "Teach me", assets.button);
			paint.button(Painter.centred(skipButton, w / 2 + BUTTONS_APART, py + BUTTONS_RISE, ASK_BUTTON_W, BUTTON_H), ask == Ask.HELP ? "Close" : "Skip tutorial",
					assets.buttonAlt);
		}
		paint.fade(1f);
	}

	void tap(float x, float y) {
		if (!ASK_IN.done(askFor)) {
			return;
		}
		if (ask != Ask.SKIPPED && teachButton.contains(x, y)) {
			ask = Ask.NONE;
			game.playPractice(!game.settings().knowsHowToPlay());
		} else if (ask == Ask.NEW && skipButton.contains(x, y)) {
			skipTutorial();
		} else if (skipButton.contains(x, y)) {
			ask = Ask.NONE;
		} else if (!askPanel.contains(x, y)) {
			ask = Ask.NONE;
		}
	}

	String stateTag() {
		return ask == Ask.SKIPPED ? "skipped" : "ask";
	}
}
