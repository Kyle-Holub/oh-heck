package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.House;
import ohheck.rules.Suit;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The champion's rule on chapter 1's notice board: an envelope under a wax seal, pinned below the house rules. Once
 * the rule is known a tap opens it over the board, the flap folding back and the letter rising out to be read.
 */
final class RuleEnvelope {

	private static final float W = 200, SEAL = 40, CREST = 22, PIN = 18, SHADOW = 4, LABEL_Y = 22, CAPTION_GAP = 10, SEALED_DIM = 0.6f,
			PULSE = 2.5f, GLOW = 2.4f;
	private static final float OPEN_W = 320, OPEN_BOTTOM = 36, LETTER_INSET = 22, LETTER_H = 180, LETTER_SUNK = 4, LETTER_RISEN = 140,
			LETTER_PAD = 16, VEIL = 0.6f;
	private static final float LABEL = 0.62f, CAPTION = 0.72f, WRITER = 0.9f, RULE = 1.3f, LINE = 0.85f;
	private static final Tween FLAP = Tween.over(0.25f, Ease.SMOOTH), RISE = Tween.over(0.5f, Ease.OUT).after(0.2f);
	private static final Color CREST_INK = new Color(0.33f, 0.05f, 0.04f, 0.85f);
	private static final String CHAMPIONS_RULE = "CHAMPION'S RULE", TAP = "Tap to open", FOLD = "Tap to fold it away";

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Rectangle closed = new Rectangle();
	private Suit emblem;
	private boolean known, reading;
	private float readFor;
	private String sealedLine = "", writer = "", rule = "", line = "";

	RuleEnvelope(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
	}

	void show(Chapter c, Campaign progress) {
		House.Rule champions = House.championsRule(c, progress);
		known = champions.mark() != House.Mark.SEALED;
		sealedLine = champions.value();
		emblem = c.emblem;
		writer = (c.champion().name + "'s rule").toUpperCase();
		rule = c.twist.label;
		line = Character.toUpperCase(c.twist.line.charAt(0)) + c.twist.line.substring(1);
		reading = false;
	}

	boolean opensAt(float x, float y) {
		return known && closed.contains(x, y);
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

	float height() {
		return heightOf(W);
	}

	void drawClosed(float cx, float top, float time) {
		float h = height(), flapH = flapHeight(W);
		closed.set(cx - W / 2, top - h, W, h);
		if (known) {
			paint.pressable(closed);
		}
		paint.rect(closed.x + SHADOW, closed.y - SHADOW, W, h, NoticeBoard.SHADOW);
		batch.draw(assets.envelopeBack, closed.x, closed.y, W, h);
		batch.draw(assets.envelopePocket, closed.x, closed.y, W, h);
		batch.draw(assets.envelopeFlap, closed.x, top - flapH, W, flapH);
		batch.draw(assets.pin, cx - PIN / 2, top - PIN * 0.7f, PIN, PIN);
		if (known) {
			float glow = SEAL * GLOW, pulse = 0.25f + 0.15f * MathUtils.sin(time * PULSE);
			paint.glow(cx - glow / 2, top - flapH - glow / 2, glow, glow, paint.faded(Palette.GOLD, pulse));
		}
		drawSeal(cx, top - flapH, known ? 1 : SEALED_DIM);
		paint.centred(paint.serif(LABEL, NoticeBoard.INK_RED), CHAMPIONS_RULE, cx, closed.y + LABEL_Y);
		paint.ui(CAPTION, NoticeBoard.CHALK).draw(batch, known ? TAP : sealedLine, closed.x, closed.y - CAPTION_GAP, W, Align.center, true);
	}

	private void drawSeal(float cx, float cy, float light) {
		batch.setColor(light, light, light, 1);
		batch.draw(assets.waxSeal, cx - SEAL / 2, cy - SEAL / 2, SEAL, SEAL);
		batch.setColor(CREST_INK.r * light, CREST_INK.g * light, CREST_INK.b * light, CREST_INK.a);
		batch.draw(assets.emblem(emblem), cx - CREST / 2, cy - CREST / 2, CREST, CREST);
		batch.setColor(Color.WHITE);
	}

	void drawOpen(float w, float h) {
		paint.rect(0, 0, w, h, paint.faded(Color.BLACK, VEIL));
		float x = w / 2 - OPEN_W / 2, y = OPEN_BOTTOM, eh = heightOf(OPEN_W), fh = flapHeight(OPEN_W), flap = FLAP.progress(readFor);
		batch.draw(assets.envelopeBack, x, y, OPEN_W, eh);
		if (flap > 0.5f) {
			drawFlap(x, y + eh, fh * (2 * flap - 1), true);
		}
		drawLetter(x + LETTER_INSET, RISE.value(readFor, y + LETTER_SUNK, y + LETTER_RISEN), OPEN_W - 2 * LETTER_INSET);
		batch.draw(assets.envelopePocket, x, y, OPEN_W, eh);
		if (flap <= 0.5f) {
			float folding = fh * (1 - 2 * flap);
			drawFlap(x, y + eh - folding, folding, false);
			drawSeal(w / 2, y + eh - folding, 1);
		}
		paint.centred(paint.ui(CAPTION, NoticeBoard.CHALK), FOLD, w / 2, y - CAPTION_GAP);
	}

	private void drawFlap(float x, float y, float height, boolean folded) {
		Texture t = assets.envelopeFlap;
		batch.draw(t, x, y, OPEN_W, height, 0, 0, t.getWidth(), t.getHeight(), false, folded);
	}

	private void drawLetter(float x, float y, float width) {
		paint.frame(assets.note, x, y, width, LETTER_H);
		float top = y + LETTER_H, cx = x + width / 2;
		paint.centred(paint.serif(WRITER, NoticeBoard.INK_RED), writer, cx, top - 26);
		paint.centred(paint.serif(RULE, NoticeBoard.INK), rule, cx, top - 56);
		paint.ui(LINE, NoticeBoard.INK).draw(batch, line, x + LETTER_PAD, top - 84, width - 2 * LETTER_PAD, Align.center, true);
	}

	private float heightOf(float width) {
		return width * assets.envelopeBack.getHeight() / assets.envelopeBack.getWidth();
	}

	private float flapHeight(float width) {
		return width * assets.envelopeFlap.getHeight() / assets.envelopeFlap.getWidth();
	}
}
