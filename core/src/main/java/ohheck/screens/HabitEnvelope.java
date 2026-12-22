package ohheck.screens;

import java.util.Locale;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.players.Player;
import ohheck.rules.Suit;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The champion's habit on a chapter's notice board: an envelope under a wax seal below the roster, dressed in the
 * board's look (nailed up, pinned, laid on a silver tray or tied with gold ribbon), put up once the chapter's three
 * tables have been played; the first time, it drifts down onto the board like a falling leaf and is pinned in place.
 * A tap opens it over the board, the flap folding back and the letter rising out to be read.
 */
final class HabitEnvelope {

	private static final float W = 130, SEAL = 30, CREST = 17, PIN = 18, SHADOW = 4, LABEL_Y = 18, CAPTION_GAP = 10,
			PULSE = 2.5f, GLOW = 2.4f, TRAY_PAD = 18, RIBBON = 7;
	private static final float OPEN_W = 320, OPEN_BOTTOM = 36, LETTER_INSET = 22, LETTER_H = 180, LETTER_SUNK = 4, LETTER_RISEN = 110,
			LETTER_PAD = 16, VEIL = 0.6f;
	private static final float LABEL = 0.62f, CAPTION = 0.72f, WRITER = 0.9f, HABIT = 1.3f, LINE = 0.85f;
	static final float LANDED = 1000;
	private static final float FALL_FROM = 560, SWAY = 46, TILT = 16, SWAYS = 5.5f, PIN_FROM = 2.4f, NEWS_PAUSE = 0.6f;
	private static final Tween FALL = Tween.over(1.8f, Ease.OUT).after(0.3f), PIN_IN = Tween.over(0.2f, Ease.IN).after(FALL.end());
	private static final Tween FLAP = Tween.over(0.25f, Ease.SMOOTH), RISE = Tween.over(0.5f, Ease.OUT).after(0.2f);
	private static final Color CREST_INK = new Color(0.33f, 0.05f, 0.04f, 0.85f);
	private static final String CHAMPIONS_HABIT = "CHAMPION'S HABIT", TAP = "Tap to open", FOLD = "Tap to fold it away";

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Rectangle closed = new Rectangle();
	private final Matrix4 still = new Matrix4(), tilted = new Matrix4();
	private Suit emblem;
	private BoardLook look;
	private boolean shown, reading;
	private float readFor;
	private String writer = "", habit = "", line = "";

	HabitEnvelope(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
	}

	void show(Chapter c, Campaign progress) {
		Player champion = c.champion();
		shown = progress.finalTableDone(c);
		emblem = c.emblem;
		look = BoardLook.of(c);
		writer = (champion.name + "'s habit").toUpperCase(Locale.US);
		habit = champion.style.label;
		line = champion.trait;
		reading = false;
	}

	boolean shown() {
		return shown;
	}

	boolean opensAt(float x, float y) {
		return shown && closed.contains(x, y);
	}

	void open() {
		reading = true;
		readFor = 0;
	}

	void close() {
		reading = false;
	}

	boolean reading() {
		return reading;
	}

	void update(float dt) {
		readFor += dt;
	}

	boolean pinned(float arriving) {
		return PIN_IN.done(arriving);
	}

	boolean arrived(float arriving) {
		return arriving >= PIN_IN.end() + NEWS_PAUSE;
	}

	float pinX() {
		return closed.x + W / 2;
	}

	float pinY() {
		return closed.y + closed.height;
	}

	Rectangle bounds() {
		return closed;
	}

	float height() {
		return heightOf(W);
	}

	void drawClosed(float cx, float top, float time, float arriving) {
		float h = height();
		closed.set(cx - W / 2, top - h, W, h);
		paint.pressable(closed);
		if (look == BoardLook.VELVET) {
			batch.draw(assets.tray, closed.x - TRAY_PAD, closed.y - TRAY_PAD, W + 2 * TRAY_PAD, h + 2 * TRAY_PAD);
		}
		boolean falling = !FALL.done(arriving);
		if (falling) {
			tilt(cx, top - h / 2, arriving);
		}
		drawEnvelope(cx, top, h, time);
		if (falling) {
			batch.setTransformMatrix(still);
			return;
		}
		fasten(cx, top, PIN_IN.progress(arriving));
		paint.ui(CAPTION, look.caption).draw(batch, TAP, closed.x, closed.y - CAPTION_GAP, W, Align.center, true);
	}

	private void tilt(float cx, float cy, float arriving) {
		float left = 1 - FALL.progress(arriving), swing = arriving * SWAYS;
		still.set(batch.getTransformMatrix());
		tilted.set(still).translate(cx + SWAY * MathUtils.sin(swing) * left, cy + FALL_FROM * left, 0)
				.rotate(0, 0, 1, TILT * MathUtils.cos(swing) * left).translate(-cx, -cy, 0);
		batch.setTransformMatrix(tilted);
	}

	private void drawEnvelope(float cx, float top, float h, float time) {
		float flapH = flapHeight(W);
		paint.rect(closed.x + SHADOW, closed.y - SHADOW, W, h, NoticeBoard.SHADOW);
		batch.setColor(look.paper);
		batch.draw(assets.envelopeBack, closed.x, closed.y, W, h);
		batch.draw(assets.envelopePocket, closed.x, closed.y, W, h);
		batch.draw(assets.envelopeFlap, closed.x, top - flapH, W, flapH);
		batch.setColor(Color.WHITE);
		if (look == BoardLook.TWEED) {
			paint.rect(closed.x, closed.y + h * 0.42f, W, RIBBON, Palette.GOLD);
			paint.rect(cx - RIBBON / 2 - W * 0.3f, closed.y, RIBBON, h, Palette.GOLD);
		}
		float glow = SEAL * GLOW, pulse = 0.25f + 0.15f * MathUtils.sin(time * PULSE);
		paint.glow(cx - glow / 2, top - flapH - glow / 2, glow, glow, paint.faded(Palette.GOLD, pulse));
		drawSeal(cx, top - flapH, 1);
		paint.centred(paint.serif(LABEL, NoticeBoard.INK_RED), CHAMPIONS_HABIT, cx, closed.y + LABEL_Y);
	}

	private void fasten(float cx, float top, float in) {
		Texture t = fastener();
		if (t == null || in <= 0) {
			return;
		}
		float size = PIN * MathUtils.lerp(PIN_FROM, 1, in);
		batch.setColor(1, 1, 1, in);
		batch.draw(t, cx - size / 2, top - size * 0.7f, size, size);
		batch.setColor(Color.WHITE);
	}

	private Texture fastener() {
		return switch (look) {
		case PLANKS -> assets.nail;
		case CORK -> assets.pin;
		case VELVET, TWEED -> null;
		};
	}

	private void drawSeal(float cx, float cy, float light) {
		batch.setColor(light, light, light, 1);
		batch.draw(look.wax(assets), cx - SEAL / 2, cy - SEAL / 2, SEAL, SEAL);
		batch.setColor(CREST_INK.r * light, CREST_INK.g * light, CREST_INK.b * light, CREST_INK.a);
		batch.draw(assets.emblem(emblem), cx - CREST / 2, cy - CREST / 2, CREST, CREST);
		batch.setColor(Color.WHITE);
	}

	void drawOpen(float w, float h) {
		paint.rect(0, 0, w, h, paint.faded(Color.BLACK, VEIL));
		float x = w / 2 - OPEN_W / 2, y = OPEN_BOTTOM, eh = heightOf(OPEN_W), fh = flapHeight(OPEN_W), flap = FLAP.progress(readFor);
		batch.setColor(look.paper);
		batch.draw(assets.envelopeBack, x, y, OPEN_W, eh);
		batch.setColor(Color.WHITE);
		if (flap > 0.5f) {
			drawFlap(x, y + eh, fh * (2 * flap - 1), true);
		}
		drawLetter(x + LETTER_INSET, RISE.value(readFor, y + LETTER_SUNK, y + LETTER_RISEN), OPEN_W - 2 * LETTER_INSET);
		batch.setColor(look.paper);
		batch.draw(assets.envelopePocket, x, y, OPEN_W, eh);
		batch.setColor(Color.WHITE);
		if (flap <= 0.5f) {
			float folding = fh * (1 - 2 * flap);
			drawFlap(x, y + eh - folding, folding, false);
			drawSeal(w / 2, y + eh - folding, 1);
		}
		paint.centred(paint.ui(CAPTION, NoticeBoard.CHALK), FOLD, w / 2, y - CAPTION_GAP);
	}

	private void drawFlap(float x, float y, float height, boolean folded) {
		Texture t = assets.envelopeFlap;
		batch.setColor(look.paper);
		batch.draw(t, x, y, OPEN_W, height, 0, 0, t.getWidth(), t.getHeight(), false, folded);
		batch.setColor(Color.WHITE);
	}

	private void drawLetter(float x, float y, float width) {
		paint.frame(look.note(assets), x, y, width, LETTER_H);
		float top = y + LETTER_H, cx = x + width / 2;
		paint.centred(paint.serif(WRITER, NoticeBoard.INK_RED), writer, cx, top - 26);
		paint.centred(paint.serif(HABIT, NoticeBoard.INK), habit, cx, top - 56);
		paint.ui(LINE, NoticeBoard.INK).draw(batch, line, x + LETTER_PAD, top - 84, width - 2 * LETTER_PAD, Align.center, true);
	}

	private float heightOf(float width) {
		return width * assets.envelopeBack.getHeight() / assets.envelopeBack.getWidth();
	}

	private float flapHeight(float width) {
		return width * assets.envelopeFlap.getHeight() / assets.envelopeFlap.getWidth();
	}
}
