package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Cosmetic;
import ohheck.fx.FallingCards;
import ohheck.platform.Audio;
import ohheck.records.SavedGame;
import ohheck.ui.Assets;
import ohheck.ui.BaseScreen;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * Where to play, as a row of cards dealt onto the felt: carry on the game in progress, the
 * campaign or a custom game. Each card grows up out of the felt a beat after the one before. Choosing the campaign pitches the
 * camera down: the menu (MenuPicture) rises out of view while mist and sparkles rise into view, and the campaign carries on
 * from there. Choosing Continue opens that card over the game in progress (ResumeView) rather than going straight to the table.
 */
public class PlayMenuScreen extends BaseScreen {

	private static final float CARD_W = 186, CARD_H = CARD_W * Assets.CARD_H / Assets.CARD_W, GAP = 24;
	static final float ICON = 132, ICON_DROP = 12, TITLE_DROP = 50, TITLE_H = 28, TITLE_TEXT = 1.2f;
	private static final float CARD_LIFT = 6;
	private static final float EMERGE_RISE = 14, EMERGE_FROM = 0.8f, STAGGER = 0.08f, FALL = 60;
	private static final Tween RISING = Tween.over(0.35f, Ease.OUT).after(0.2f);
	private static final float HELP_W = 40;
	private static final String HELP = "?";
	private static final float PITCH_LENGTH = 0.85f, PITCH_LIFT = 0.8f, PITCH_ANGLE = 70f, PITCH_DARK = 0.6f;
	private static final float EDGE = 0.22f, EDGE_IN = 4, HAZE_BELOW = 0.6f;
	private static final Tween PITCH = Tween.over(PITCH_LENGTH, Ease.IN), HAZE_IN = Tween.over(0.6f, Ease.SMOOTH).after(0.2f);

	private enum Choice {
		CONTINUE("Continue"), CAMPAIGN("Campaign"), CUSTOM("Custom game");

		final String title;

		Choice(String title) {
			this.title = title;
		}
	}

	private final MenuChrome chrome = new MenuChrome(paint);
	private final CardArt art;
	private final FallingCards haze;
	private final Matrix4 still = new Matrix4(), emerging = new Matrix4();
	private final Rectangle helpButton = new Rectangle(), backButton = new Rectangle();
	private final Rectangle[] cards = new Rectangle[Choice.values().length];
	private final ResumeView resume;
	private final TutorialAsk tutorial;
	private final MenuPicture picture;
	private float pitchFor = -1;

	public PlayMenuScreen(GameHost game, FallingCards mist) {
		super(game);
		art = paint.art;
		haze = mist;
		resume = new ResumeView(game, paint);
		tutorial = new TutorialAsk(game, paint);
		picture = new MenuPicture(batch);
		for (int i = 0; i < cards.length; i++) {
			cards[i] = new Rectangle();
		}
	}

	public void askIfNew() {
		tutorial.askIfNew();
	}

	public void askForHelp() {
		tutorial.askForHelp();
	}

	@Override
	public void show() {
		super.show();
		tutorial.restart();
		pitchFor = -1;
		resume.close();
		assets.campaignMap.prepare();
	}

	@Override
	protected void update(float step) {
		shownFor += step;
		tutorial.update(step);
		resume.update(step);
		if (pitchFor < 0) {
			return;
		}
		pitchFor += step;
		haze.update(step, w, h);
		if (pitchFor >= PITCH_LENGTH) {
			pitchFor = -1;
			game.showCampaign();
		}
	}

	@Override
	public boolean animating() {
		return pitchFor >= 0 || resume.animating() || !RISING.done(shownFor - STAGGER * cards.length) || tutorial.opening();
	}

	private boolean shown(Choice c) {
		return c != Choice.CONTINUE || game.hasGameInProgress();
	}

	@Override
	protected void draw() {
		if (pitchFor < 0) {
			if (resume.showing()) {
				resume.capture();
			}
			begin(Palette.BG);
			drawMenu();
			batch.end();
			return;
		}
		drawPitch();
	}

	private void drawPitch() {
		if (!picture.taken()) {
			picture.take(viewport, this::drawMenu);
		}
		float pitch = PITCH.progress(pitchFor);
		begin(Color.BLACK);
		float tilt = pitch * PITCH_ANGLE, lift = pitch * h * PITCH_LIFT;
		picture.draw(tilt, lift, w, h);
		paint.shade(w, h, Color.BLACK, PITCH_DARK * pitch);
		float bottom = picture.bottom(tilt, lift, h);
		batch.setColor(0, 0, 0, Math.min(1, pitch * EDGE_IN));
		batch.draw(assets.fadeDown, 0, bottom - 1, w, h * EDGE, 0, 0, assets.fadeDown.getWidth(), assets.fadeDown.getHeight(), false, true);
		batch.setColor(Color.WHITE);
		float cy = MathUtils.lerp(-h * HAZE_BELOW, h / 2, pitch);
		haze.drawMist(batch, w / 2, cy, HAZE_IN.progress(pitchFor));
		haze.draw(batch, w / 2, cy);
		batch.end();
	}

	private void drawMenu() {
		batch.draw(assets.table, 0, 0, w, h);
		resume.drawBackdrop(w, h);
		float away = resume.menuAway();
		int n = cardsShown();
		float span = n * CARD_W + (n - 1) * GAP, x = (w - span) / 2, base = (h - MenuChrome.HEADER_H) / 2 - CARD_H / 2;
		int k = 0;
		for (Choice c : Choice.values()) {
			Rectangle r = cards[c.ordinal()];
			if (!shown(c)) {
				r.set(0, 0, 0, 0);
				continue;
			}
			float p = RISING.progress(shownFor - k * STAGGER), y = base - (1 - p) * EMERGE_RISE;
			r.set(x, y, CARD_W, CARD_H);
			growCard(c, r, p, away);
			x += CARD_W + GAP;
			k++;
		}
		chrome.header("Play", backButton, w, h);
		chrome.headerButton(helpButton, HELP, HELP_W, false);
		if (resume.showing()) {
			resume.drawCard(w, h);
		}
		if (tutorial.showing()) {
			tutorial.draw(w, h);
		}
	}

	private int cardsShown() {
		int n = 0;
		for (Choice c : Choice.values()) {
			n += shown(c) ? 1 : 0;
		}
		return n;
	}

	private void growCard(Choice c, Rectangle r, float p, float away) {
		float grow = MathUtils.lerp(EMERGE_FROM, 1, p), cx = Painter.midX(r), cy = Painter.midY(r);
		batch.setTransformMatrix(emerging.idt().translate(cx, cy, 0).scale(grow, grow, 1).translate(-cx, -cy, 0));
		if (!(c == Choice.CONTINUE && resume.showing())) {
			drawCard(c, r.x, r.y - away * FALL, p * (1 - away));
		}
		batch.setTransformMatrix(still);
	}

	@Override
	public void dispose() {
		super.dispose();
		resume.dispose();
		picture.dispose();
	}

	private void drawCard(Choice c, float x, float y, float alpha) {
		art.sized(CARD_W, CARD_H).shadow(x, y, CARD_LIFT, alpha);
		batch.setColor(1, 1, 1, alpha);
		batch.draw(assets.campaignFace, x, y, CARD_W, CARD_H);
		paint.centred(icon(c), x + CARD_W / 2, y + CARD_H / 2 - ICON_DROP, ICON);
		batch.setColor(Color.WHITE);
		paint.textIn(paint.serif(TITLE_TEXT, Palette.GOLD_LIGHT, alpha), c.title, paint.box(x, y + CARD_H - TITLE_DROP, CARD_W, TITLE_H));
	}

	private Texture icon(Choice c) {
		return switch (c) {
		case CONTINUE -> assets.menuContinue;
		case CAMPAIGN -> assets.menuCampaign;
		case CUSTOM -> assets.menuCustom;
		};
	}

	@Override
	protected void tap(float x, float y) {
		if (pitchFor >= 0) {
			return;
		}
		if (tutorial.showing()) {
			tutorial.tap(x, y);
			return;
		}
		if (backButton.contains(x, y)) {
			back();
			return;
		}
		if (resume.showing()) {
			resume.tap(x, y);
			return;
		}
		if (helpButton.contains(x, y)) {
			askForHelp();
			return;
		}
		if (cards[Choice.CONTINUE.ordinal()].contains(x, y)) {
			openResume();
		} else if (cards[Choice.CAMPAIGN.ordinal()].contains(x, y)) {
			pitchIntoCampaign();
		} else if (cards[Choice.CUSTOM.ordinal()].contains(x, y)) {
			game.showGameSetup();
		}
	}

	public void skipTutorial() {
		tutorial.skipTutorial();
	}

	public void openResume() {
		SavedGame saved = game.gameInProgress();
		if (saved.chapter() != null) {
			assets.prepareLook(Cosmetic.at(saved.chapter(), saved.stage()));
		}
		resume.open(cards[Choice.CONTINUE.ordinal()], assets.menuContinue);
	}

	public void playOn() {
		resume.playOn();
	}

	public void pitchIntoCampaign() {
		pitchFor = 0;
		picture.forget();
		haze.fly(0, 0);
		game.audio().play(Audio.Effect.WHOOSH);
	}

	@Override
	protected void back() {
		if (pitchFor >= 0) {
			return;
		}
		if (tutorial.showing()) {
			tutorial.dismiss();
		} else if (resume.showing()) {
			resume.close();
		} else {
			game.back();
		}
	}

	@Override
	public String stateTag() {
		if (pitchFor >= 0) {
			return "pitching";
		}
		if (resume.showing()) {
			return resume.stateTag();
		}
		return tutorial.showing() ? tutorial.stateTag() : "play";
	}
}
