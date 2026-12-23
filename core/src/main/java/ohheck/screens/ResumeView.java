package ohheck.screens;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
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
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The Play menu's Continue card opened up: it rises from its place to the middle of the screen and grows, its icon
 * giving way to where the game in progress stands (the chapter and table, or the custom game's mode, which hand it
 * is on, and everyone's score in order). Behind it is that game's own table (BlurredTable). Play on bursts the card
 * into sparks as the table comes into focus, then the table takes over; Back folds the card back into the menu.
 */
final class ResumeView implements Disposable {

	enum Phase {
		CLOSED, OPENING, OPEN, CLOSING, LEAVING
	}

	private record Row(String name, String score, boolean you) {
	}

	private static final Tween OPENING = Tween.over(0.5f, Ease.SMOOTH), CLOSING = Tween.over(0.35f, Ease.SMOOTH), LEAVING = Tween.over(0.6f, Ease.OUT);
	private static final float BIG_H = 380, BIG_W = BIG_H * Assets.CARD_W / Assets.CARD_H, LEAVE_GROW = 0.12f;
	private static final float GLOW_BESIDE = 0.25f, GLOW_BELOW = 0.15f, GLOW_W = 1.5f, GLOW_H = 1.3f, GLOW_STRENGTH = 0.35f;
	private static final float ICON = 132, ICON_DROP = 12, TITLE_DROP = 50, TITLE_H = 28;
	private static final float DETAILS_FROM = 0.55f, EMBLEM = 58, FACE_DROP = 62, HEADING_DROP = 132, WHERE_DROP = 150, WHEN_DROP = 180,
			NOTE_TEXT = 0.85f, NOTE_FADE = 0.8f;
	private static final float ROWS_DROP = 200, ROW_H = 24, ROW_INSET = 34, ROW_SPILL = 6, ROW_TEXT_DROP = 5, YOUR_ROW_GLOW = 0.14f;
	private static final float BUTTON_W = 170, BUTTON_H = 44, BUTTON_RISE = 22;
	private static final int BURSTS = 6, BURST_SPARKS = 18;
	private static final String TITLE = "Continue", PLAY_ON = "Play on", CUSTOM = "Custom game", LAST_HAND = "Last hand",
			SUDDEN_DEATH = "Sudden death";

	private final GameHost game;
	private final Painter paint;
	private final Assets assets;
	private final SpriteBatch batch;
	private final Sparks sparks = new Sparks();
	private final Rectangle from = new Rectangle(), card = new Rectangle(), playButton = new Rectangle();
	private final BlurredTable behind;
	private Phase phase = Phase.CLOSED;
	private float phaseFor;
	private Texture face, icon;
	private String heading, where, when;
	private final List<Row> standings = new ArrayList<Row>();

	ResumeView(GameHost game, Painter paint) {
		this.game = game;
		this.paint = paint;
		this.assets = paint.assets;
		this.batch = paint.batch;
		this.behind = new BlurredTable(game, batch);
	}

	void open(Rectangle slot, Texture slotIcon) {
		SavedGame saved = game.gameInProgress();
		if (saved == null) {
			return;
		}
		from.set(slot);
		icon = slotIcon;
		describe(saved);
		behind.forget();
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
		Integer[] order = new Integer[m.players()];
		for (int s = 0; s < order.length; s++) {
			order[s] = s;
		}
		Arrays.sort(order, (a, b) -> m.score(b) - m.score(a));
		standings.clear();
		for (int s : order) {
			boolean you = s == Seating.YOU;
			standings.add(new Row(you ? "You" : saved.players().at(s).name, Integer.toString(m.score(s)), you));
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

	private float leaving() {
		return phase == Phase.LEAVING ? LEAVING.progress(phaseFor) : 0;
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

	void tap(float x, float y) {
		if (phase == Phase.OPEN && playButton.contains(x, y)) {
			playOn();
		}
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
		behind.capture();
	}

	void drawBackdrop(float w, float h) {
		behind.draw(menuAway(), leaving(), w, h);
	}

	void drawCard(float w, float h) {
		float open = menuAway(), leave = leaving();
		placeCard(open, leave, w, h);
		float a = 1 - leave;
		if (a > 0) {
			paint.glow(card.x - card.width * GLOW_BESIDE, card.y - card.height * GLOW_BELOW, card.width * GLOW_W, card.height * GLOW_H,
					paint.faded(Palette.GOLD, GLOW_STRENGTH * open * a));
			batch.setColor(1, 1, 1, a);
			batch.draw(assets.campaignFace, card.x, card.y, card.width, card.height);
			batch.setColor(1, 1, 1, a * (1 - Math.min(1, open * 2)));
			paint.centred(icon, Painter.midX(card), Painter.midY(card) - ICON_DROP, ICON);
			batch.setColor(Color.WHITE);
			paint.textIn(paint.serif(1.2f, Palette.GOLD_LIGHT, a), TITLE, paint.box(card.x, card.y + card.height - TITLE_DROP, card.width, TITLE_H));
			drawDetails(MathUtils.clamp((open - DETAILS_FROM) / (1 - DETAILS_FROM), 0, 1) * a);
		}
		sparks.draw(batch, assets.glow);
	}

	private void placeCard(float open, float leave, float w, float h) {
		float grow = 1 + leave * LEAVE_GROW;
		float bw = BIG_W * grow, bh = BIG_H * grow, cx = w / 2, cy = (h - MenuChrome.HEADER_H) / 2;
		card.set(MathUtils.lerp(from.x, cx - bw / 2, open), MathUtils.lerp(from.y, cy - bh / 2, open), MathUtils.lerp(from.width, bw, open),
				MathUtils.lerp(from.height, bh, open));
	}

	private void drawDetails(float a) {
		if (a <= 0) {
			return;
		}
		float cx = Painter.midX(card), top = card.y + card.height;
		batch.setColor(1, 1, 1, a);
		batch.draw(face, cx - EMBLEM / 2, top - FACE_DROP - EMBLEM, EMBLEM, EMBLEM);
		batch.setColor(Color.WHITE);
		paint.centred(paint.ui(NOTE_TEXT, Palette.CREAM, a * NOTE_FADE), heading, cx, top - HEADING_DROP);
		paint.centred(paint.serif(1.25f, Palette.GOLD_LIGHT, a), where, cx, top - WHERE_DROP);
		paint.centred(paint.ui(NOTE_TEXT, Palette.CREAM, a * NOTE_FADE), when, cx, top - WHEN_DROP);
		drawStandings(top, a);
		paint.fade(a);
		paint.button(Painter.centred(playButton, cx, card.y + BUTTON_RISE, BUTTON_W, BUTTON_H), PLAY_ON, assets.button);
		paint.fade(1f);
	}

	private void drawStandings(float top, float a) {
		float left = card.x + ROW_INSET, right = card.x + card.width - ROW_INSET, y = top - ROWS_DROP;
		for (Row row : standings) {
			y -= ROW_H;
			if (row.you()) {
				paint.rect(left - ROW_SPILL, y, right - left + 2 * ROW_SPILL, ROW_H, paint.faded(Palette.GOLD, YOUR_ROW_GLOW * a));
			}
			BitmapFont f = paint.serif(0.95f, row.you() ? Palette.GOLD_LIGHT : Palette.CREAM, a);
			f.draw(batch, row.name(), left, y + ROW_H - ROW_TEXT_DROP);
			paint.text(f, row.score(), right, y + ROW_H - ROW_TEXT_DROP, false);
		}
	}

	String stateTag() {
		return phase == Phase.LEAVING ? "resume:leaving" : "resume";
	}

	@Override
	public void dispose() {
		behind.dispose();
	}
}
