package ohheck.screens;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic.Part;
import ohheck.campaign.Cosmetic;
import ohheck.fx.FallingCards;
import ohheck.fx.Glints;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.platform.Settings;
import ohheck.rules.Card;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The Hall of Fame's collection, while cards in the chosen look fall behind it. Across the top, the chosen card faces
 * are dealt out as a run from ten to ace; below, the card backs on a carousel, the one in the middle glowing and
 * glittering, and a swatch of the felt, which is also shown across the whole screen. A look not yet won stays hidden:
 * grey cards or a grey felt under a padlock, with the seals that win it; landing on one you own chooses it with a burst
 * of sparks.
 */
final class CollectionPage implements HallPage {

	private static final float FACE_H = 100, FACE_W = FACE_H * 73 / 98, FACE_GAP = 14, FACE_TILT = 4, FACE_DIP = 4,
			DEAL_STAGGER = 0.07f, BACKS_TOP = 176, TITLE_GAP = 28, LABEL_GAP = 26;
	private static final float BACK_H = 96, BACK_W = BACK_H * 73 / 98, STEP_X = 70, SIDE_SCALE = 0.62f, SLIDE = 9f;
	private static final float SWATCH_W = 150, SWATCH_H = 96, FADE = 5f, ARROW = 40, ARROW_X = 96, LOCK = 40;
	private static final Color HALO = new Color(1f, 0.82f, 0.45f, 0.9f), RIM = new Color(0.86f, 0.7f, 0.4f, 1f);
	private static final Cosmetic[] ALL = Cosmetic.values();
	private static final List<Card> RUN = Card.list("10D JC QH KS AH");
	private static final Card GLINTED = Card.parse("AS");
	private static final Tween POP = Tween.over(0.4f, Ease.OUT), DEAL = Tween.over(0.45f, Ease.OUT);
	private static final float POP_SIZE = 0.12f, BOB = 3, SPARKS = 40, SHINE_EVERY = 3.5f, SHINE_LEN = 0.9f;

	private final Glints glints = new Glints();
	private final Painter paint;
	private final GameHost game;
	private final CardArt art;
	private final String[][] needs = new String[Part.values().length][ALL.length];
	private static final Color LOCKED_FELT = new Color(0.2f, 0.2f, 0.2f, 1f);
	private final Rectangle[] backCards = new Rectangle[ALL.length];
	private final Rectangle backLeft = new Rectangle(), backRight = new Rectangle(), facesLeft = new Rectangle(),
			facesRight = new Rectangle(), feltLeft = new Rectangle(), feltRight = new Rectangle();
	private final FallingCards rain;
	private final Sparks sparks = new Sparks();
	private int back, faces, felt, feltFrom;
	private float backShown, backAt = -10, facesAt = -10, feltAt = -10, feltFade = 1, time, viewW = 800, viewH = 480;
	private float backX, backY, facesX, facesY, feltX, feltY;

	CollectionPage(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		this.art = paint.art;
		this.rain = new FallingCards(paint.assets, GameOptions.random(game.options().seed, 0xC011L));
		for (int i = 0; i < ALL.length; i++) {
			backCards[i] = new Rectangle();
		}
	}

	@Override
	public String name() {
		return "Collection";
	}

	@Override
	public String tag() {
		return "collection";
	}

	@Override
	public boolean framed() {
		return false;
	}

	@Override
	public void show() {
		for (Part part : Part.values()) {
			for (int i = 0; i < ALL.length; i++) {
				Chapter c = ALL[i].wonBy;
				needs[part.ordinal()][i] = c == null ? "" : "Beat " + c.champion().name + ", win " + part.seals + " seals";
			}
		}
		Settings s = game.settings();
		back = s.cardBack().ordinal();
		backShown = back;
		faces = s.cardFaces().ordinal();
		felt = s.felt().ordinal();
		feltFrom = felt;
		feltFade = 1;
		paint.assets.dress(s);
	}

	@Override
	public void update(float dt) {
		backShown += (back - backShown) * Math.min(1, dt * SLIDE);
		feltFade = Math.min(1, feltFade + dt * FADE);
		time += dt;
		rain.update(dt, viewW, viewH);
		sparks.step(dt);
	}

	private Campaign progress() {
		return game.records().campaign();
	}

	private boolean owned(Part part, int i) {
		return ALL[i].owned(part, progress());
	}

	@Override
	public boolean drawBackdrop(float w, float h) {
		viewW = w;
		viewH = h;
		drawFelt(feltFrom, w, h, 1);
		drawFelt(felt, w, h, feltFade);
		rain.draw(paint.batch, w / 2, h / 2);
		return true;
	}

	private void drawFelt(int i, float w, float h, float alpha) {
		if (owned(Part.FELT, i)) {
			paint.batch.setColor(1, 1, 1, alpha);
			paint.batch.draw(paint.assets.feltOf(ALL[i]), 0, 0, w, h);
			paint.batch.setColor(Color.WHITE);
		} else {
			paint.shade(w, h, LOCKED_FELT, alpha);
		}
	}

	@Override
	public float height(Rectangle page) {
		return 0;
	}

	@Override
	public void draw(Rectangle page, float top, float time) {
		float pageTop = page.y + page.height;
		drawFaces(page.x + page.width / 2, pageTop);
		drawBacks(page.x + page.width * 0.28f, pageTop - BACKS_TOP);
		drawFeltSwatch(page.x + page.width * 0.72f, pageTop - BACKS_TOP);
		sparks.draw(paint.batch, paint.assets.glow);
	}

	private float pulse() {
		return 0.75f + 0.25f * MathUtils.sin(time * 3f);
	}

	private void arrows(Rectangle left, Rectangle right, float cx, float spread, float arrowY) {
		paint.button(Painter.centred(left, cx - spread, arrowY - ARROW / 2, ARROW, ARROW), "<", paint.assets.buttonAlt);
		paint.button(Painter.centred(right, cx + spread, arrowY - ARROW / 2, ARROW, ARROW), ">", paint.assets.buttonAlt);
	}

	private void caption(String label, String need, float cx, float labelY) {
		paint.centred(paint.serif(1.3f, Palette.CREAM), label, cx, labelY + 9);
		if (need != null) {
			paint.centred(paint.ui(0.9f, Palette.MUTED), need, cx, labelY - 26);
		}
	}

	private void drawFaces(float cx, float top) {
		paint.centred(paint.serif(1.3f, Palette.GOLD_LIGHT), "Card faces", cx, top - 6);
		float rowW = RUN.size() * FACE_W + (RUN.size() - 1) * FACE_GAP, cy = top - TITLE_GAP - FACE_H / 2;
		facesX = cx;
		facesY = cy;
		boolean has = owned(Part.FACES, faces);
		if (has) {
			paint.glow(cx - rowW * 0.7f, cy - FACE_H * 0.8f, rowW * 1.4f, FACE_H * 1.6f, paint.faded(HALO, 0.6f * pulse()));
		}
		float since = time - facesAt;
		for (int k = 0; k < RUN.size(); k++) {
			float from = k - (RUN.size() - 1) / 2f, dealt = DEAL.progress(since - k * DEAL_STAGGER);
			float x = cx + from * (FACE_W + FACE_GAP) * dealt - FACE_W / 2;
			float y = cy - FACE_H / 2 - from * from * FACE_DIP * dealt, angle = -from * FACE_TILT * dealt;
			art.sized(FACE_W, FACE_H).shadow(x, y, 6);
			if (has) {
				paint.batch.draw(paint.assets.face(RUN.get(k)), x, y, FACE_W / 2, FACE_H / 2, FACE_W, FACE_H, 1, 1, angle);
			} else {
				paint.batch.draw(paint.assets.lockedCard, x, y, FACE_W / 2, FACE_H / 2, FACE_W, FACE_H, 1, 1, angle, 0, 0,
						paint.assets.lockedCard.getWidth(), paint.assets.lockedCard.getHeight(), false, false);
			}
		}
		if (!has) {
			paint.batch.draw(paint.assets.padlock, cx - LOCK / 2, cy - LOCK / 2, LOCK, LOCK);
		}
		float labelY = cy - FACE_H / 2 - LABEL_GAP;
		arrows(facesLeft, facesRight, cx, rowW / 2 + ARROW, cy);
		caption(ALL[faces].facesLabel(), has ? null : needs[Part.FACES.ordinal()][faces], cx, labelY);
	}

	private void drawBacks(float cx, float top) {
		paint.centred(paint.serif(1.3f, Palette.GOLD_LIGHT), "Card back", cx, top - 6);
		float cy = top - TITLE_GAP - BACK_H / 2;
		backX = cx;
		backY = cy;
		for (int ring = ALL.length; ring >= 0; ring--) {
			for (int i = 0; i < ALL.length; i++) {
				if (Math.round(Math.abs(i - backShown)) == ring) {
					drawBack(i, cx, cy);
				}
			}
		}
		float labelY = cy - BACK_H / 2 - LABEL_GAP;
		arrows(backLeft, backRight, cx, ARROW_X, labelY);
		caption(ALL[back].label, owned(Part.BACK, back) ? null : needs[Part.BACK.ordinal()][back], cx, labelY);
	}

	private void drawBack(int i, float cx, float cy) {
		float offset = i - backShown, distance = Math.abs(offset), scale = MathUtils.lerp(1, SIDE_SCALE, Math.min(1, distance));
		float cw = BACK_W * scale, ch = BACK_H * scale, x = cx + offset * STEP_X - cw / 2, y = cy - ch / 2;
		float alpha = MathUtils.clamp(2 - distance, 0, 1);
		backCards[i].set(x, y, cw, ch);
		if (alpha <= 0) {
			return;
		}
		boolean has = owned(Part.BACK, i);
		if (has && distance < 0.5f) {
			drawChosenBack(i, cx, cy, 1 - distance * 2);
			return;
		}
		art.sized(cw, ch).shadow(x, y, 6, alpha);
		paint.batch.setColor(1, 1, 1, alpha);
		paint.batch.draw(has ? paint.assets.backOf(ALL[i]) : paint.assets.lockedCard, x, y, cw, ch);
		if (!has) {
			float lock = LOCK * scale;
			paint.batch.draw(paint.assets.padlock, x + cw / 2 - lock / 2, y + ch / 2 - lock / 2, lock, lock);
		}
		paint.batch.setColor(Color.WHITE);
	}

	private void drawChosenBack(int i, float cx, float cy, float near) {
		float size = 1 + POP_SIZE * (1 - POP.progress(time - backAt));
		float cw = BACK_W * size, ch = BACK_H * size, x = cx - cw / 2, y = cy - ch / 2 + MathUtils.sin(time * 2f) * BOB;
		paint.glow(cx - cw * 1.5f, y - ch * 0.3f, cw * 3f, ch * 1.55f, paint.faded(HALO, pulse() * near));
		art.sized(cw, ch).shadow(x, y, 8);
		paint.batch.draw(paint.assets.backOf(ALL[i]), x, y, cw, ch);
		glints.on(x, y, cw, ch).draw(paint, GLINTED, time, near);
		float shine = (time % SHINE_EVERY) / SHINE_LEN;
		if (shine < 1) {
			float sw = cw * 0.35f;
			paint.glow(x + cw * shine - sw / 2, y, sw, ch, paint.faded(Palette.LAMP, 0.6f * near * MathUtils.sin(shine * MathUtils.PI)));
		}
	}

	private void drawFeltSwatch(float cx, float top) {
		paint.centred(paint.serif(1.3f, Palette.GOLD_LIGHT), "Table felt", cx, top - 6);
		float size = 1 + POP_SIZE * (1 - POP.progress(time - feltAt));
		float sw = SWATCH_W * size, sh = SWATCH_H * size, cy = top - TITLE_GAP - BACK_H / 2, x = cx - sw / 2, y = cy - sh / 2;
		feltX = cx;
		feltY = cy;
		boolean has = owned(Part.FELT, felt);
		if (has) {
			paint.glow(cx - sw * 1.1f, y - sh * 0.3f, sw * 2.2f, sh * 1.6f, paint.faded(HALO, 0.8f * pulse()));
		}
		art.sized(sw, sh).shadow(x, y, 8);
		paint.rect(x - 3, y - 3, sw + 6, sh + 6, RIM);
		if (has) {
			Texture t = paint.assets.feltOf(ALL[felt]);
			int srcH = t.getHeight() / 2, srcW = (int) (srcH * SWATCH_W / SWATCH_H);
			paint.batch.draw(t, x, y, sw, sh, (t.getWidth() - srcW) / 2, (t.getHeight() - srcH) / 2, srcW, srcH, false, false);
		} else {
			paint.rect(x, y, sw, sh, LOCKED_FELT);
			paint.batch.draw(paint.assets.padlock, cx - LOCK / 2, cy - LOCK / 2, LOCK, LOCK);
		}
		float labelY = cy - BACK_H / 2 - LABEL_GAP;
		arrows(feltLeft, feltRight, cx, ARROW_X, labelY);
		caption(ALL[felt].label, has ? null : needs[Part.FELT.ordinal()][felt], cx, labelY);
	}

	@Override
	public boolean tap(float x, float y) {
		int backStep = arrowStep(backLeft, backRight, x, y), facesStep = arrowStep(facesLeft, facesRight, x, y),
				feltStep = arrowStep(feltLeft, feltRight, x, y);
		if (backStep != 0) {
			viewBack(back + backStep);
		} else if (facesStep != 0) {
			viewFaces(faces + facesStep);
		} else if (feltStep != 0) {
			viewFelt(felt + feltStep);
		} else {
			tapNeighbourBack(x, y);
		}
		return false;
	}

	private static int arrowStep(Rectangle left, Rectangle right, float x, float y) {
		if (left.contains(x, y)) {
			return -1;
		}
		return right.contains(x, y) ? 1 : 0;
	}

	private void tapNeighbourBack(float x, float y) {
		for (int i = 0; i < ALL.length; i++) {
			if (Math.abs(i - back) == 1 && backCards[i].contains(x, y)) {
				viewBack(i);
			}
		}
	}

	private boolean pastTheEnd(int i) {
		if (i >= 0 && i < ALL.length) {
			return false;
		}
		game.audio().play(Audio.Effect.TANKARD);
		return true;
	}

	private void celebrate(float x, float y) {
		paint.assets.dress(game.settings());
		sparks.burst(x, y, (int) SPARKS);
		game.audio().play(Audio.Effect.MEDAL, 0.6f);
	}

	private void viewBack(int i) {
		if (pastTheEnd(i)) {
			return;
		}
		back = i;
		backAt = time;
		if (owned(Part.BACK, i)) {
			game.settings().setCardBack(ALL[i]);
			celebrate(backX, backY);
		}
	}

	private void viewFaces(int i) {
		if (pastTheEnd(i)) {
			return;
		}
		faces = i;
		facesAt = time;
		if (owned(Part.FACES, i)) {
			game.settings().setCardFaces(ALL[i]);
			celebrate(facesX, facesY);
		}
	}

	private void viewFelt(int i) {
		if (pastTheEnd(i)) {
			return;
		}
		feltFrom = felt;
		felt = i;
		feltFade = 0;
		feltAt = time;
		if (owned(Part.FELT, i)) {
			game.settings().setFelt(ALL[i]);
			celebrate(feltX, feltY);
		}
	}
}
