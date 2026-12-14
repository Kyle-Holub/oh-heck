package ohheck.screens;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.fx.FallingCards;
import ohheck.fx.Sparks;
import ohheck.platform.GameOptions;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TapAreas;

/*
 * The main menu, over falling cards. Quitting fades the menu away, leaves the cards to a splash of sparks, then exits.
 * Play flies the camera forward through the cards and sparkles down onto the felt, which brightens to the play
 * menu's, and the play menu opens under a warm flash.
 */
public class TitleScreen extends BaseScreen {

	private final FallingCards cards;

	private static final float SCENE_START = 0.4f, SCENE_FADE = 0.9f, TITLE_START = 1.0f, TITLE_FADE = 1.6f,
			CARDS_START = TITLE_START + TITLE_FADE, MENU_START = 5.0f, MENU_FADE = 0.8f,
			INTRO_END = MENU_START + MENU_FADE;
	private static final Tween SCENE_IN = Tween.over(SCENE_FADE, Ease.LINEAR).after(SCENE_START),
			TITLE_IN = Tween.over(TITLE_FADE, Ease.SMOOTH).after(TITLE_START),
			MENU_IN = Tween.over(MENU_FADE, Ease.SMOOTH).after(MENU_START);
	private static final float BUTTON_W = 297, BUTTON_H = 51, BUTTON_GAP = 11, MENU_GAP = 18, MENU_DROP = 12;
	private static final float QUIT_LENGTH = 1.3f;
	private static final int SPLASH = 130;
	private static final Tween QUIT_MENU_OUT = Tween.over(0.25f, Ease.SMOOTH), QUIT_DARK = Tween.over(0.3f, Ease.SMOOTH).after(QUIT_LENGTH - 0.3f);
	private static final float ZOOM_LENGTH = 0.9f, FLY_DEPTH = 2500f, FELT_DEPTH = 40000f;
	private static final Tween ZOOM_MENU_OUT = Tween.over(0.18f, Ease.SMOOTH), FLY = Tween.over(ZOOM_LENGTH, Ease.IN),
			FELT_LIGHT = Tween.over(ZOOM_LENGTH, Ease.SMOOTH), ZOOM_FLASH = Tween.over(0.2f, Ease.IN).after(ZOOM_LENGTH - 0.2f);
	private final Sparks sparks = new Sparks();
	private float introT, quitFor = -1, zoomFor = -1;
	private final List<String> items = new ArrayList<String>();
	private final List<Rectangle> hits = new ArrayList<Rectangle>();

	public TitleScreen(GameHost game) {
		super(game);
		cards = new FallingCards(assets, GameOptions.random(game.options().seed, 0x717EL), true);
	}

	private void buildItems() {
		items.clear();
		items.add("Play");
		items.add("Hall of Fame");
		items.add("Options");
		items.add("Quit");
	}

	public void replayIntro() {
		introT = 0;
	}

	@Override
	public void show() {
		super.show();
		zoomFor = -1;
		cards.fly(0, 0);
		if (introT > 0) {
			introT = Math.max(introT, INTRO_END);
		}
		buildItems();
		if (introT >= INTRO_END) {
			game.audio().startMusic();
		}
	}

	@Override
	public boolean animating() {
		return true;
	}

	@Override
	protected void update(float step) {
		advance(step);
	}

	@Override
	protected void draw() {
		begin(Color.BLACK);
		if (introT >= SCENE_START) {
			drawScene();
		}
		float titleY = drawTitle();
		paint.fade(MENU_IN.progress(introT) * menuLeft());
		TapAreas.sizeTo(hits, items.size());
		if (paint.fade() > 0) {
			drawMenu(titleY);
		}
		paint.fade(1f);
		if (quitFor >= 0) {
			sparks.draw(batch, assets.glow);
			paint.shade(w, h, Color.BLACK, QUIT_DARK.progress(quitFor));
		}
		if (zoomFor >= 0) {
			paint.flash(w, h, ZOOM_FLASH.progress(zoomFor));
		}
		batch.end();
	}

	private float menuLeft() {
		return (1 - QUIT_MENU_OUT.progress(quitFor)) * (1 - ZOOM_MENU_OUT.progress(zoomFor));
	}

	private void advance(float dt) {
		if (zoomFor >= 0) {
			zoomFor += dt;
			float camera = FLY.progress(zoomFor) * FLY_DEPTH;
			cards.fly(camera, camera - FLY.progress(zoomFor - FallingCards.STREAK_STEP) * FLY_DEPTH);
			if (zoomFor >= ZOOM_LENGTH) {
				game.showPlayMenu();
				return;
			}
		}
		if (quitFor >= 0) {
			quitFor += dt;
			sparks.step(dt);
			if (quitFor >= QUIT_LENGTH) {
				Gdx.app.exit();
			}
		}
		introT += dt;
		if (introT >= SCENE_START) {
			cards.setFalling(introT >= CARDS_START);
			cards.update(dt, w, h);
		}
		if (introT >= INTRO_END && introT - dt < INTRO_END) {
			game.audio().startMusic();
		}
		if (introT >= INTRO_END) {
			shownFor += dt;
		}
	}

	private void drawScene() {
		float light = zoomFor >= 0 ? FELT_LIGHT.progress(zoomFor) : 0;
		float felt = 0.5f + 0.5f * light, grow = FELT_DEPTH / (FELT_DEPTH - FLY.progress(zoomFor) * FLY_DEPTH);
		batch.setColor(felt, felt, felt, 1f);
		batch.draw(assets.table, (w - w * grow) / 2, (h - h * grow) / 2, w * grow, h * grow);
		batch.setColor(Color.WHITE);
		cards.draw(batch, w / 2, h / 2);
		paint.shade(w, h, Palette.SHADE, 1 - light);
		if (zoomFor >= 0) {
			float fly = FLY.progress(zoomFor), size = w * (0.2f + fly * 1.3f);
			paint.glow(w / 2 - size / 2, h / 2 - size * 0.35f, size, size * 0.7f, paint.faded(Palette.LAMP, 0.5f * fly * (1 - ZOOM_FLASH.progress(zoomFor))));
		}
		float dark = 1f - SCENE_IN.progress(introT);
		if (dark > 0) {
			paint.shade(w, h, Color.BLACK, dark);
		}
	}

	private float drawTitle() {
		float tw = assets.titleText.getWidth() * 0.85f, th = assets.titleText.getHeight() * 0.85f;
		float titleY = h - 30 - th;
		float titleA = TITLE_IN.progress(introT) * menuLeft();
		batch.setColor(1f, 1f, 1f, titleA);
		batch.draw(assets.titleText, (w - tw) / 2, titleY, tw, th);
		batch.setColor(Color.WHITE);
		return titleY;
	}

	private static final String COPYRIGHT = "\u00a9" + Calendar.getInstance().get(Calendar.YEAR) + " Kyle Holub";

	private void drawMenu(float titleY) {
		float y = titleY - MENU_GAP - BUTTON_H + (1 - paint.fade()) * -MENU_DROP;
		for (int i = 0; i < items.size(); i++) {
			paint.button(Painter.centred(hits.get(i), w / 2, y, BUTTON_W, BUTTON_H), items.get(i), i == 0 ? assets.button : assets.buttonAlt);
			if (items.get(i).equals("Quit")) {
				paint.quiet(hits.get(i));
			}
			y -= BUTTON_H + BUTTON_GAP;
		}
		BitmapFont f = paint.ui(0.9f, Palette.MUTED, paint.fade());
		glyphs.setText(f, COPYRIGHT);
		f.draw(batch, COPYRIGHT, w - 10 - glyphs.width, 22);
	}

	@Override
	protected void tap(float x, float y) {
		if (quitFor >= 0 || zoomFor >= 0) {
			return;
		}
		if (introT < INTRO_END) {
			introT = Math.max(introT, INTRO_END);
			game.audio().startMusic();
			return;
		}
		for (int i = 0; i < hits.size(); i++) {
			if (hits.get(i).contains(x, y)) {
				choose(items.get(i));
				return;
			}
		}
	}

	private void choose(String item) {
		if (item.equals("Play")) {
			play();
		} else if (item.equals("Hall of Fame")) {
			game.showHallOfFame(null);
		} else if (item.equals("Options")) {
			game.showOptions();
		} else if (item.equals("Quit")) {
			quit();
		}
	}

	public void play() {
		zoomFor = 0;
	}

	private void quit() {
		if (quitFor < 0) {
			quitFor = 0;
			sparks.burst(w / 2, h * 0.4f, SPLASH);
		}
	}

	@Override
	protected void back() {
		if (zoomFor < 0) {
			quit();
		}
	}

	@Override
	public String stateTag() {
		if (quitFor >= 0) {
			return "quitting";
		}
		if (zoomFor >= 0) {
			return "zooming";
		}
		return introT < INTRO_END ? "intro" : "title";
	}
}
