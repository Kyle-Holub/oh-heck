package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.anim.Phases;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Pulse;

/*
 * A prize at a chapter's fanfare, on a card that lies face down until its turn: it shakes as the room dims, bursts
 * into light, flips to show what was won (a badge spins several times, and glints as it settles) and is named
 * beneath. A look still to win lies dimmed, with the seals it needs in place of its name. Times are counted from the
 * start of the card's turn, or from its flash.
 */
final class PrizeCard {

	enum Kind {
		LOOK, FELT, BADGE
	}

	record Prize(Kind kind, String heading, String name, Texture face) {
	}

	private static final float SHAKE_LEN = 0.9f, FLASH_LEN = 0.15f, FLIP_LEN = 0.35f, HOLD_LEN = 0.9f;
	private static final Phases TURN = new Phases(SHAKE_LEN, FLASH_LEN, FLIP_LEN, HOLD_LEN);
	private static final int WAITING = -1, SHAKE = 0, FLASH = 1, FLIP = 2;
	static final float LENGTH = TURN.length(), FLASHES_AT = SHAKE_LEN, FACE_SEEN_AT = SHAKE_LEN + FLASH_LEN + FLIP_LEN / 2,
			LANDS_AT = SHAKE_LEN + FLASH_LEN + FLIP_LEN;

	static final float CARD_W = 130, CARD_H = CARD_W * Assets.CARD_H / Assets.CARD_W, NAME_SIZE = 1.3f;
	private static final float HEADING_SIZE = 0.85f, HEADING_DOWN = CARD_H / 2 + 14, NAME_DOWN = CARD_H / 2 + 40, CARD_LIFT = 6, LOCKED_LIGHT = 0.6f;
	private static final float POP = 0.22f, POP_LANDED = POP / 2, POP_SETTLE = 0.3f;
	private static final float WOBBLE = 7f, WOBBLE_SPEED = 38f, WOBBLE_TILT = -0.6f, MIN_EDGE = 0.02f, BADGE_TURNS = 5;
	private static final float LIT_FROM = 0.4f, LIT_RISE = 0.6f, LIT_FADE = 0.6f, HALO_W = 2.2f, HALO_H = 1.8f;
	private static final float GLINT_LEN = 0.5f, GLINT_W = 0.35f, GLINT = 0.7f;
	private static final float FELT_INSET = 0.08f, BADGE_SIZE = 0.62f;
	private static final float DIM_PEAK = 0.5f, DIM_RELEASE = 0.3f;
	private static final float BURST_LEN = 0.55f, BLOOM_FROM = 0.9f, BLOOM_GROWS = 2.6f, BLOOM = 0.95f;
	private static final int RAYS = 7, FELT_ZOOM = 3;
	private static final float RAY = 0.9f, RAY_FROM = 1.4f, RAY_GROWS = 3f, RAY_W = 0.24f, RAY_FIRST = 12, RAY_SPIN = 28;
	private static final Pulse GLOWING = new Pulse(0.85f, 0.15f, 9f);
	private static final Color HALO = new Color(1f, 0.8f, 0.4f, 0.36f), LIGHT = new Color(1f, 0.95f, 0.84f, 1f);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Moment moment = new Moment();

	PrizeCard(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
	}

	void draw(Prize p, float x, float y, float sinceTurn, float time) {
		Moment m = moment.at(sinceTurn);
		float w = CARD_W * (1 + m.pop), h = CARD_H * (1 + m.pop);
		if (m.lit > 0) {
			float pulse = GLOWING.at(time);
			paint.glowAt(x, y, w * HALO_W, h * HALO_H, paint.faded(HALO, m.lit * pulse));
		}
		paint.art.sized(w, h).shadow(x - w / 2, y - h / 2, CARD_LIFT);
		float turns = p.kind == Kind.BADGE ? BADGE_TURNS : 1;
		float seenW = w * Math.max(MIN_EDGE, Math.abs(MathUtils.cos(m.flip * turns * MathUtils.PI)));
		if (m.flip < 0.5f / turns) {
			batch.draw(assets.back(), x - seenW / 2 + m.wobble, y - h / 2, seenW / 2, h / 2, seenW, h, 1, 1, m.wobble * WOBBLE_TILT);
		} else {
			drawFace(p, x, y, seenW, h);
		}
		if (p.kind == Kind.BADGE && m.landed() && m.into < GLINT_LEN) {
			drawGlint(x, y, w, h, m.into / GLINT_LEN);
		}
		if (m.flip >= 1) {
			paint.centred(paint.ui(HEADING_SIZE, Palette.GOLD), p.heading, x, y - HEADING_DOWN);
			paint.centred(paint.serif(NAME_SIZE, Palette.GOLD_LIGHT), p.name, x, y - NAME_DOWN);
		}
	}

	void drawLocked(Prize p, float x, float y, float alpha) {
		paint.art.sized(CARD_W, CARD_H).shadow(x - CARD_W / 2, y - CARD_H / 2, CARD_LIFT);
		batch.setColor(LOCKED_LIGHT, LOCKED_LIGHT, LOCKED_LIGHT, alpha);
		paint.centred(p.face, x, y, CARD_W, CARD_H);
		batch.setColor(Color.WHITE);
		paint.centred(paint.ui(HEADING_SIZE, Palette.MUTED, alpha), p.heading, x, y - HEADING_DOWN);
		paint.centred(paint.serif(NAME_SIZE, Palette.GOLD, alpha), p.name, x, y - NAME_DOWN);
	}

	private void drawFace(Prize p, float x, float y, float w, float h) {
		switch (p.kind) {
		case LOOK -> paint.centred(p.face, x, y, w, h);
		case BADGE -> {
			paint.centred(assets.campaignFace, x, y, w, h);
			paint.centred(p.face, x, y, Math.min(w, h) * BADGE_SIZE);
		}
		case FELT -> {
			paint.centred(assets.campaignFace, x, y, w, h);
			drawFelt(p.face, x, y, w - 2 * w * FELT_INSET, h - 2 * w * FELT_INSET);
		}
		}
	}

	private void drawFelt(Texture felt, float x, float y, float w, float h) {
		int shownW = felt.getWidth() / FELT_ZOOM, shownH = shownW * Assets.CARD_H / Assets.CARD_W;
		int left = (felt.getWidth() - shownW) / 2, top = (felt.getHeight() - shownH) / 2;
		batch.draw(felt, x - w / 2, y - h / 2, w, h, left, top, shownW, shownH, false, false);
	}

	private void drawGlint(float x, float y, float w, float h, float across) {
		paint.glowAt(x - w / 2 + w * across, y, w * GLINT_W, h, paint.faded(Palette.LAMP, GLINT * MathUtils.sin(across * MathUtils.PI)));
	}

	static float roomDim(float sinceFlash) {
		if (sinceFlash < -SHAKE_LEN || sinceFlash >= DIM_RELEASE) {
			return 0;
		}
		float dimmed = sinceFlash < 0 ? 1 + sinceFlash / SHAKE_LEN : 1 - sinceFlash / DIM_RELEASE;
		return DIM_PEAK * dimmed * dimmed;
	}

	void drawBurst(float x, float y, float sinceFlash) {
		if (sinceFlash < 0 || sinceFlash >= BURST_LEN) {
			return;
		}
		float spent = sinceFlash / BURST_LEN, left = 1 - spent, grown = Ease.OUT.apply(spent);
		paint.glowAt(x, y, CARD_H * (BLOOM_FROM + BLOOM_GROWS * grown), paint.faded(LIGHT, BLOOM * left * left));
		paint.lighting(true);
		paint.tint(LIGHT, RAY * left * left);
		float length = CARD_H * (RAY_FROM + RAY_GROWS * grown), width = CARD_W * RAY_W * (1 - 0.5f * spent);
		for (int ray = 0; ray < RAYS; ray++) {
			float angle = ray * 360f / RAYS + RAY_FIRST + spent * RAY_SPIN;
			paint.turnedAbout(assets.glow, paint.box(x - width / 2, y, width, length), width / 2, 0, angle);
		}
		paint.lighting(false);
	}

	private static final class Moment {
		private int phase;
		private float into, flip, pop, lit, wobble;

		Moment at(float sinceTurn) {
			phase = sinceTurn < 0 ? WAITING : TURN.at(sinceTurn);
			into = sinceTurn < 0 ? 0 : TURN.into(sinceTurn);
			flip = 0;
			pop = 0;
			lit = 0;
			wobble = 0;
			switch (phase) {
			case WAITING -> {
			}
			case SHAKE -> shaking();
			case FLASH -> {
				pop = POP;
				lit = 1;
			}
			case FLIP -> {
				flip = Ease.SMOOTH.apply(into / FLIP_LEN);
				pop = MathUtils.lerp(POP, POP_LANDED, flip);
				lit = LIT_FROM;
			}
			default -> {
				flip = 1;
				pop = POP_LANDED * (1 - Math.min(1, into / POP_SETTLE));
				lit = Math.max(0, 1 - into / LIT_FADE);
			}
			}
			return this;
		}

		private void shaking() {
			float shake = into / SHAKE_LEN;
			pop = shake * POP;
			lit = LIT_FROM + shake * LIT_RISE;
			wobble = MathUtils.sin(into * WOBBLE_SPEED) * WOBBLE * shake;
		}

		boolean landed() {
			return phase > FLIP;
		}
	}
}
