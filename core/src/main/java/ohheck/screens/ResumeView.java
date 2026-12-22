package ohheck.screens;

import java.util.Arrays;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Disposable;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.players.Seating;
import ohheck.records.SavedGame;
import ohheck.rules.GameMode;
import ohheck.rules.Match;
import ohheck.ui.Assets;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The Play menu's Continue card opened up: it rises from its place to the middle of the screen and grows, its icon
 * giving way to where the game in progress stands (the chapter and table, or the custom game's mode, which hand it
 * is on, and everyone's score in order). Behind it is that game's own table, loaded from the save and drawn once,
 * out of focus and dimmed. Play on bursts the card into sparks as the table comes into focus, then the table takes
 * over; Back folds the card back into the menu.
 */
final class ResumeView implements Disposable {

	enum Phase {
		CLOSED, OPENING, OPEN, CLOSING, LEAVING
	}

	private static final Tween OPENING = Tween.over(0.5f, Ease.SMOOTH), CLOSING = Tween.over(0.35f, Ease.SMOOTH), LEAVING = Tween.over(0.6f, Ease.OUT);
	private static final float BIG_H = 380, BIG_W = BIG_H * 73 / 98, ICON = 132, EMBLEM = 58, ROW_H = 24, ROW_INSET = 34, BUTTON_W = 170,
			BUTTON_H = 44, DIM = 0.45f, LEAVE_GROW = 0.12f, DETAILS_FROM = 0.55f;
	private static final int DOWNSCALE = 4, BLUR_PASSES = 4, BURSTS = 6, BURST_SPARKS = 18;
	private static final String TITLE = "Continue", PLAY_ON = "Play on", CUSTOM = "Custom game", LAST_HAND = "Last hand",
			SUDDEN_DEATH = "Sudden death";

	private final GameHost game;
	private final Painter paint;
	private final Assets assets;
	private final SpriteBatch batch;
	private final Sparks sparks = new Sparks();
	private final Rectangle from = new Rectangle(), card = new Rectangle(), playButton = new Rectangle();
	private FrameBuffer sharp, blurred, spare;
	private boolean captured;
	private Phase phase = Phase.CLOSED;
	private float phaseFor;
	private Texture face, icon;
	private String heading, where, when;
	private final String[] names = new String[Seating.SEATS], scores = new String[Seating.SEATS];
	private final boolean[] yours = new boolean[Seating.SEATS];
	private int rows;

	ResumeView(GameHost game, Painter paint) {
		this.game = game;
		this.paint = paint;
		this.assets = paint.assets;
		this.batch = paint.batch;
	}

	void open(Rectangle slot, Texture slotIcon) {
		SavedGame saved = game.gameInProgress();
		if (saved == null) {
			return;
		}
		from.set(slot);
		icon = slotIcon;
		describe(saved);
		captured = false;
		phase = Phase.OPENING;
		phaseFor = OPENING.start();
		game.audio().play(Audio.Effect.WHOOSH);
	}

	private void describe(SavedGame saved) {
		Match m = saved.match();
		boolean custom = saved.chapter() == null;
		face = custom ? assets.menuCustom : assets.emblem(saved.chapter().emblem);
		heading = custom ? CUSTOM : "Chapter " + saved.chapter().numeral();
		where = custom ? GameMode.of(m.rules()).label : saved.stage().title;
		when = stage(m);
		rows = m.players();
		Integer[] order = new Integer[rows];
		for (int s = 0; s < rows; s++) {
			order[s] = s;
		}
		Arrays.sort(order, (a, b) -> m.score(b) - m.score(a));
		for (int k = 0; k < rows; k++) {
			int s = order[k];
			yours[k] = s == Seating.YOU;
			names[k] = yours[k] ? "You" : saved.players().at(s).name;
			scores[k] = Integer.toString(m.score(s));
		}
	}

	private static String stage(Match m) {
		if (m.suddenDeath()) {
			return SUDDEN_DEATH;
		}
		int hands = m.rules().numberOfHands();
		return m.handIndex() >= hands - 1 ? LAST_HAND : "Hand " + (m.handIndex() + 1) + " of " + hands;
	}

	boolean showing() {
		return phase != Phase.CLOSED;
	}

	boolean animating() {
		return phase != Phase.CLOSED && phase != Phase.OPEN || sparks.active();
	}

	float menuAway() {
		return switch (phase) {
		case CLOSED -> 0;
		case OPENING -> OPENING.progress(phaseFor);
		case CLOSING -> 1 - CLOSING.progress(phaseFor);
		default -> 1;
		};
	}

	void update(float step) {
		phaseFor += step;
		sparks.step(step);
		if (phase == Phase.OPENING && OPENING.done(phaseFor)) {
			phase = Phase.OPEN;
		} else if (phase == Phase.CLOSING && CLOSING.done(phaseFor)) {
			phase = Phase.CLOSED;
		} else if (phase == Phase.LEAVING && LEAVING.done(phaseFor)) {
			phase = Phase.CLOSED;
			game.continueGame();
		}
	}

	boolean tap(float x, float y) {
		if (phase != Phase.OPEN) {
			return true;
		}
		if (playButton.contains(x, y)) {
			playOn();
		}
		return true;
	}

	void playOn() {
		phase = Phase.LEAVING;
		phaseFor = LEAVING.start();
		for (int i = 0; i < BURSTS; i++) {
			sparks.burst(card.x + card.width * MathUtils.random(), card.y + card.height * MathUtils.random(), BURST_SPARKS);
		}
		game.audio().play(Audio.Effect.WHOOSH);
	}

	void close() {
		if (phase == Phase.OPEN) {
			phase = Phase.CLOSING;
			phaseFor = CLOSING.start();
		}
	}

	void capture() {
		if (captured) {
			return;
		}
		BaseScreen table = game.tableInProgress();
		int bw = Gdx.graphics.getBackBufferWidth(), bh = Gdx.graphics.getBackBufferHeight();
		if (table == null || bw <= 0 || bh <= 0) {
			return;
		}
		allocate(bw, bh);
		table.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		game.drawOffscreen(table, sharp);
		game.post().blur(sharp.getColorBufferTexture(), blurred, spare, BLUR_PASSES);
		captured = true;
	}

	private void allocate(int bw, int bh) {
		if (sharp != null && sharp.getWidth() == bw && sharp.getHeight() == bh) {
			return;
		}
		dispose();
		sharp = buffer(bw, bh);
		blurred = buffer(Math.max(1, bw / DOWNSCALE), Math.max(1, bh / DOWNSCALE));
		spare = buffer(blurred.getWidth(), blurred.getHeight());
	}

	private static FrameBuffer buffer(int bw, int bh) {
		FrameBuffer f = new FrameBuffer(Pixmap.Format.RGBA8888, bw, bh, false);
		f.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		return f;
	}

	void drawBackdrop(float w, float h) {
		if (!captured) {
			return;
		}
		float in = menuAway(), focus = phase == Phase.LEAVING ? LEAVING.progress(phaseFor) : 0, light = MathUtils.lerp(DIM, 1, focus);
		batch.setColor(light, light, light, in);
		whole(blurred.getColorBufferTexture(), w, h);
		if (focus > 0) {
			batch.setColor(light, light, light, focus);
			whole(sharp.getColorBufferTexture(), w, h);
		}
		batch.setColor(Color.WHITE);
	}

	private void whole(Texture t, float w, float h) {
		batch.draw(t, 0, 0, w, h, 0, 0, t.getWidth(), t.getHeight(), false, true);
	}

	void drawCard(float w, float h) {
		float open = menuAway(), leave = phase == Phase.LEAVING ? LEAVING.progress(phaseFor) : 0, grow = 1 + leave * LEAVE_GROW;
		float bw = BIG_W * grow, bh = BIG_H * grow, cx = w / 2, cy = (h - MenuChrome.HEADER_H) / 2;
		card.set(MathUtils.lerp(from.x, cx - bw / 2, open), MathUtils.lerp(from.y, cy - bh / 2, open), MathUtils.lerp(from.width, bw, open),
				MathUtils.lerp(from.height, bh, open));
		float a = 1 - leave;
		if (a > 0) {
			paint.glow(card.x - card.width * 0.25f, card.y - card.height * 0.15f, card.width * 1.5f, card.height * 1.3f, paint.faded(Palette.GOLD, 0.35f * open * a));
			batch.setColor(1, 1, 1, a);
			batch.draw(assets.campaignFace, card.x, card.y, card.width, card.height);
			batch.setColor(1, 1, 1, a * (1 - Math.min(1, open * 2)));
			batch.draw(icon, card.x + card.width / 2 - ICON / 2, card.y + card.height / 2 - ICON / 2 - 12, ICON, ICON);
			batch.setColor(Color.WHITE);
			paint.textIn(paint.serif(1.2f, Palette.GOLD_LIGHT, a), TITLE, paint.box(card.x, card.y + card.height - 50, card.width, 28));
			drawDetails(MathUtils.clamp((open - DETAILS_FROM) / (1 - DETAILS_FROM), 0, 1) * a);
		}
		sparks.draw(batch, assets.glow);
	}

	private void drawDetails(float a) {
		if (a <= 0) {
			return;
		}
		float cx = card.x + card.width / 2, top = card.y + card.height;
		batch.setColor(1, 1, 1, a);
		batch.draw(face, cx - EMBLEM / 2, top - 62 - EMBLEM, EMBLEM, EMBLEM);
		batch.setColor(Color.WHITE);
		paint.centred(paint.ui(0.85f, Palette.CREAM, a * 0.8f), heading, cx, top - 132);
		paint.centred(paint.serif(1.25f, Palette.GOLD_LIGHT, a), where, cx, top - 150);
		paint.centred(paint.ui(0.85f, Palette.CREAM, a * 0.8f), when, cx, top - 180);
		float left = card.x + ROW_INSET, right = card.x + card.width - ROW_INSET, y = top - 200;
		for (int k = 0; k < rows; k++) {
			y -= ROW_H;
			if (yours[k]) {
				paint.rect(left - 6, y, right - left + 12, ROW_H, paint.faded(Palette.GOLD, 0.14f * a));
			}
			BitmapFont f = paint.serif(0.95f, yours[k] ? Palette.GOLD_LIGHT : Palette.CREAM, a);
			f.draw(batch, names[k], left, y + ROW_H - 5);
			paint.text(f, scores[k], right, y + ROW_H - 5, false);
		}
		paint.fade(a);
		paint.button(Painter.centred(playButton, cx, card.y + 22, BUTTON_W, BUTTON_H), PLAY_ON, assets.button);
		paint.fade(1f);
	}

	String stateTag() {
		return phase == Phase.LEAVING ? "resume:leaving" : "resume";
	}

	@Override
	public void dispose() {
		for (FrameBuffer f : new FrameBuffer[] { sharp, blurred, spare }) {
			if (f != null) {
				f.dispose();
			}
		}
		sharp = blurred = spare = null;
		captured = false;
	}
}
