package ohheck.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.fx.FallingCards;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.ui.BaseScreen;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Palette;

/*
 * Where to play, as a row of cards dealt onto the felt: carry on the game in progress, the
 * campaign or a custom game. Each card grows up out of the felt a beat after the one before. Choosing the campaign pitches the
 * camera down: the menu, held as one picture, turns about its middle as it rises out of view, its top swinging towards
 * the eye as the map's does when it comes in, while mist and sparkles rise into view, and the campaign carries on from there.
 * Arriving from the title, someone new to the game is first asked whether to learn it in a practice round.
 */
public class PlayMenuScreen extends BaseScreen {

	private static final float CARD_W = 186, CARD_H = CARD_W * 98 / 73, GAP = 24, ICON = 84, RISE = 40, EMERGE_RISE = 14, EMERGE_FROM = 0.8f, STAGGER = 0.08f;
	private static final Tween RISING = Tween.over(0.35f, Ease.OUT).after(0.2f), ASK_IN = Tween.over(0.3f, Ease.OUT).after(0.55f);
	private static final float ASK_W = 560, ASK_H = 190, ASK_BUTTON_W = 250;
	private static final String ASK_TITLE = "New to Oh Heck?", ASK_LINE = "A short practice round teaches the game as you play.";
	private final Rectangle askPanel = new Rectangle(), teachButton = new Rectangle(), knowButton = new Rectangle();
	private boolean asking;


	private enum Choice {
		CONTINUE("Continue", "Back to your game"), CAMPAIGN("Campaign", ""), CUSTOM("Custom game", "Your table, your rules");

		final String title, note;

		Choice(String title, String note) {
			this.title = title;
			this.note = note;
		}
	}

	private static final float PITCH_LENGTH = 0.85f, PITCH_LIFT = 0.8f, PITCH_ANGLE = 70f, FOCAL = 700f, EDGE = 0.22f;
	private static final int STRIPS = 96;
	private static final Tween PITCH = Tween.over(PITCH_LENGTH, Ease.IN), HAZE_IN = Tween.over(0.6f, Ease.SMOOTH).after(0.2f);
	private final MenuChrome chrome = new MenuChrome(paint);
	private final CardArt art;
	private final FallingCards haze;
	private final Matrix4 still = new Matrix4(), emerging = new Matrix4();
	private final float[] quad = new float[20];
	private FrameBuffer snapshot;
	private boolean snapped;
	private final Color shade = new Color();
	private float pitchFor = -1;
	private final Rectangle backButton = new Rectangle();
	private final Rectangle[] cards = new Rectangle[Choice.values().length];
	private String campaignNote = "";

	public PlayMenuScreen(GameHost game) {
		super(game);
		art = new CardArt(batch, assets);
		haze = new FallingCards(assets, GameOptions.random(game.options().seed, 0xF06L), true);
		haze.setFalling(false);
		for (int i = 0; i < cards.length; i++) {
			cards[i] = new Rectangle();
		}
	}

	public void askIfNew() {
		asking = !game.settings().knowsHowToPlay() && !game.options().autoplayHuman;
	}

	@Override
	public void show() {
		super.show();
		shownFor = 0;
		pitchFor = -1;
		campaignNote = campaignNote(game.records().campaign());
	}

	private static String campaignNote(Campaign progress) {
		for (Chapter c : Chapter.values()) {
			if (progress.open(c) && !progress.cleared(c)) {
				return "Chapter " + c.number() + ": " + c.mode.label;
			}
		}
		return "Every chapter cleared";
	}

	@Override
	protected void update(float step) {
		shownFor += step;
		if (pitchFor < 0) {
			return;
		}
		pitchFor += step;
		if (pitchFor >= PITCH_LENGTH) {
			pitchFor = -1;
			game.showCampaign();
		}
	}

	@Override
	public boolean animating() {
		return pitchFor >= 0 || !RISING.done(shownFor - STAGGER * cards.length) || asking && !ASK_IN.done(shownFor);
	}

	private boolean shown(Choice c) {
		return c != Choice.CONTINUE || game.hasGameInProgress();
	}

	@Override
	protected void draw() {
		if (pitchFor < 0) {
			ScreenUtils.clear(Palette.BG);
			begin();
			drawMenu();
			batch.end();
			return;
		}
		if (!snapped) {
			snap();
		}
		float pitch = PITCH.progress(pitchFor);
		ScreenUtils.clear(Color.BLACK);
		begin();
		float tilt = pitch * PITCH_ANGLE, lift = pitch * h * PITCH_LIFT;
		drawTilted(tilt, lift);
		paint.rect(0, 0, w, h, shade.set(0, 0, 0, 0.6f * pitch));
		float bottom = h / 2 + lift - FOCAL * (h / 2) * MathUtils.cosDeg(tilt) / (FOCAL + h / 2 * MathUtils.sinDeg(tilt));
		batch.setColor(0, 0, 0, Math.min(1, pitch * 4));
		batch.draw(assets.fadeDown, 0, bottom - 1, w, h * EDGE, 0, 0, assets.fadeDown.getWidth(), assets.fadeDown.getHeight(), false, true);
		batch.setColor(Color.WHITE);
		float cy = MathUtils.lerp(-h * 0.6f, h / 2, pitch);
		haze.drawMist(batch, w / 2, cy, HAZE_IN.progress(pitchFor));
		haze.draw(batch, w / 2, cy);
		batch.end();
	}

	private void snap() {
		int sw = Gdx.graphics.getBackBufferWidth(), sh = Gdx.graphics.getBackBufferHeight();
		if (snapshot == null || snapshot.getWidth() != sw || snapshot.getHeight() != sh) {
			if (snapshot != null) {
				snapshot.dispose();
			}
			snapshot = new FrameBuffer(Pixmap.Format.RGBA8888, sw, sh, false);
			snapshot.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		}
		snapshot.begin();
		ScreenUtils.clear(Palette.BG);
		batch.setProjectionMatrix(viewport.getCamera().combined);
		batch.begin();
		drawMenu();
		batch.end();
		snapshot.end();
		snapped = true;
	}

	private void drawTilted(float tilt, float lift) {
		Texture t = snapshot.getColorBufferTexture();
		float cos = MathUtils.cosDeg(tilt), sin = MathUtils.sinDeg(tilt), colour = Color.WHITE.toFloatBits();
		for (int k = 0; k < STRIPS; k++) {
			float y0 = -h / 2 + h * k / STRIPS, y1 = -h / 2 + h * (k + 1) / STRIPS, v0 = (float) k / STRIPS, v1 = (float) (k + 1) / STRIPS;
			corner(0, -w / 2, y0, 0, v0, cos, sin, lift, colour);
			corner(5, w / 2, y0, 1, v0, cos, sin, lift, colour);
			corner(10, w / 2, y1, 1, v1, cos, sin, lift, colour);
			corner(15, -w / 2, y1, 0, v1, cos, sin, lift, colour);
			batch.draw(t, quad, 0, 20);
		}
	}

	private void corner(int o, float x, float y, float u, float v, float cos, float sin, float lift, float colour) {
		float z = FOCAL - y * sin;
		quad[o] = w / 2 + FOCAL * x / z;
		quad[o + 1] = h / 2 + lift + FOCAL * y * cos / z;
		quad[o + 2] = colour;
		quad[o + 3] = u;
		quad[o + 4] = v;
	}

	private void drawMenu() {
		batch.draw(assets.table, 0, 0, w, h);
		int n = 0;
		for (Choice c : Choice.values()) {
			n += shown(c) ? 1 : 0;
		}
		float span = n * CARD_W + (n - 1) * GAP, x = (w - span) / 2, base = (h - MenuChrome.HEADER_H) / 2 - CARD_H / 2;
		int k = 0;
		for (Choice c : Choice.values()) {
			Rectangle r = cards[c.ordinal()];
			if (!shown(c)) {
				r.set(0, 0, 0, 0);
				continue;
			}
			float p = RISING.progress(shownFor - k * STAGGER), y = base - (1 - p) * EMERGE_RISE, grow = MathUtils.lerp(EMERGE_FROM, 1, p);
			r.set(x, y, CARD_W, CARD_H);
			float cx = x + CARD_W / 2, cy = y + CARD_H / 2;
			batch.setTransformMatrix(emerging.idt().translate(cx, cy, 0).scale(grow, grow, 1).translate(-cx, -cy, 0));
			drawCard(c, x, y, p);
			batch.setTransformMatrix(still);
			x += CARD_W + GAP;
			k++;
		}
		chrome.header("Play", backButton, w, h);
		if (asking) {
			drawAsk(ASK_IN.progress(shownFor));
		}
	}

	@Override
	public void dispose() {
		super.dispose();
		if (snapshot != null) {
			snapshot.dispose();
		}
	}

	private void drawCard(Choice c, float x, float y, float alpha) {
		art.shadow(x, y, CARD_W, CARD_H, 6, alpha);
		batch.setColor(1, 1, 1, alpha);
		batch.draw(assets.campaignFace, x, y, CARD_W, CARD_H);
		batch.draw(icon(c), x + CARD_W / 2 - ICON / 2, y + CARD_H / 2 - ICON / 2 + 6, ICON, ICON);
		batch.setColor(1, 1, 1, 1);
		paint.textIn(paint.serif(1.2f, Palette.GOLD_LIGHT, alpha), c.title, x, y + CARD_H - 50, CARD_W, 28);
		String note = c == Choice.CAMPAIGN ? campaignNote : c.note;
		paint.textIn(paint.ui(0.8f, Palette.CREAM, alpha), note, x, y + 24, CARD_W, 18);
	}

	private Texture icon(Choice c) {
		switch (c) {
		case CONTINUE:
			return assets.menuContinue;
		case CAMPAIGN:
			return assets.menuCampaign;
		default:
			return assets.menuCustom;
		}
	}

	@Override
	protected void tap(float x, float y) {
		if (pitchFor >= 0) {
			return;
		}
		if (asking) {
			if (!ASK_IN.done(shownFor)) {
				return;
			}
			if (teachButton.contains(x, y)) {
				asking = false;
				game.playPractice(true);
			} else if (knowButton.contains(x, y)) {
				asking = false;
				game.settings().setKnowsHowToPlay(true);
			} else if (!askPanel.contains(x, y)) {
				asking = false;
			}
			return;
		}
		if (backButton.contains(x, y)) {
			back();
			return;
		}
		if (cards[Choice.CONTINUE.ordinal()].contains(x, y)) {
			game.continueGame();
		} else if (cards[Choice.CAMPAIGN.ordinal()].contains(x, y)) {
			pitchIntoCampaign();
		} else if (cards[Choice.CUSTOM.ordinal()].contains(x, y)) {
			game.showGameSetup();
		}
	}

	public void pitchIntoCampaign() {
		pitchFor = 0;
		snapped = false;
		haze.update(0, w, h);
		game.audio().play(Audio.Effect.WHOOSH);
	}

	@Override
	protected void back() {
		if (pitchFor >= 0) {
			return;
		}
		if (asking) {
			asking = false;
		} else {
			game.back();
		}
	}

	private void drawAsk(float a) {
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		float pw = ASK_W, ph = ASK_H, px = (w - pw) / 2, py = (h - ph) / 2 - (1 - a) * RISE;
		askPanel.set(px, py, pw, ph);
		paint.fade(a);
		paint.frame(assets.panel, px, py, pw, ph);
		paint.text(paint.serif(1.7f, Palette.GOLD, a), ASK_TITLE, w / 2, py + ph - 24, true);
		paint.text(paint.ui(1.1f, Palette.CREAM, a), ASK_LINE, w / 2, py + ph - 80, true);
		paint.button(teachButton, "Teach me", w / 2 - ASK_BUTTON_W / 2 - 8, py + 20, ASK_BUTTON_W, 46, assets.button);
		paint.button(knowButton, "I know how to play", w / 2 + ASK_BUTTON_W / 2 + 8, py + 20, ASK_BUTTON_W, 46, assets.buttonAlt);
		paint.fade(1f);
	}

	@Override
	public String stateTag() {
		return pitchFor >= 0 ? "pitching" : asking ? "ask" : "play";
	}
}
