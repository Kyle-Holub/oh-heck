package ohheck.screens;

import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Cosmetic.Part;
import ohheck.campaign.Cosmetic;
import ohheck.fx.FallingCards;
import ohheck.fx.Glints;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.platform.Settings;
import ohheck.rules.Card;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Pulse;

/*
 * The Hall of Fame's collection, while cards in the chosen look fall behind it. Across the top, the chosen card faces
 * are dealt out as a run from ten to ace, which opens the whole deck to look through (DeckScreen); below, the card backs on a carousel, the one in the middle glowing and
 * glittering, and a swatch of the felt, which is also shown across the whole screen. A look not yet won stays hidden:
 * grey cards or a grey felt under a padlock, with the seals that win it; landing on one you own chooses it with a burst
 * of sparks.
 */
final class CollectionPage implements HallPage {

	private static final Cosmetic[] ALL = Cosmetic.values();
	private static final List<Card> RUN = Card.list("10D JC QH KS AH");
	private static final Card GLINTED = Card.parse("AS");
	private static final float BACKS_TOP = 176, BACKS_X = 0.28f, FELT_X = 0.72f;
	private static final float TITLE_TEXT = 1.3f, TITLE_DROP = 6, TITLE_GAP = 28, LABEL_GAP = 26, CAPTION_RISE = 9, NEEDS_DROP = 26;
	private static final float ARROW = 40, ARROW_X = 96, LOCK = 40, CARD_LIFT = 6, CHOSEN_LIFT = 8;
	private static final float FACE_H = 100, FACE_W = FACE_H * Assets.CARD_W / Assets.CARD_H, FACE_GAP = 14, FACE_TILT = 4, FACE_DIP = 4;
	private static final float BACK_H = 96, BACK_W = BACK_H * Assets.CARD_W / Assets.CARD_H, STEP_X = 70, SIDE_SCALE = 0.62f, SLIDE = 9f;
	private static final float VIEW_W = 76, VIEW_H = 30, VIEW_X = 112, VIEW_DROP = 17, SWATCH_W = 150, SWATCH_H = 96, RIM_W = 3, FADE = 5f;
	private static final Color RIM = new Color(0.86f, 0.7f, 0.4f, 1f), LOCKED_FELT = new Color(0.2f, 0.2f, 0.2f, 1f);
	private static final Tween POP = Tween.over(0.4f, Ease.OUT), DEAL = Tween.over(0.45f, Ease.OUT);
	private static final float DEAL_STAGGER = 0.07f, LONG_AGO = -10, POP_SIZE = 0.12f, BOB = 3;
	private static final int SPARKS = 40;
	private static final Color HALO = new Color(1f, 0.82f, 0.45f, 0.9f);
	private static final Pulse GLOWING = new Pulse(0.75f, 0.25f, 3f);
	private static final float RUN_GLOW = 0.6f, RUN_GLOW_W = 1.4f, RUN_GLOW_H = 1.6f;
	private static final float BACK_GLOW_BESIDE = 1.5f, BACK_GLOW_BELOW = 0.3f, BACK_GLOW_W = 3f, BACK_GLOW_H = 1.55f;
	private static final float CLOTH_GLOW = 0.8f, CLOTH_GLOW_BESIDE = 1.1f, CLOTH_GLOW_BELOW = 0.3f, CLOTH_GLOW_W = 2.2f,
			CLOTH_GLOW_H = 1.6f;
	private static final float SHINE_EVERY = 3.5f, SHINE_LEN = 0.9f, SHINE_W = 0.35f, SHINE_STRENGTH = 0.6f;

	private final Glints glints = new Glints();
	private final Painter paint;
	private final GameHost game;
	private final CardArt art;
	private final Rectangle[] backCards = new Rectangle[ALL.length];
	private final Rectangle run = new Rectangle(), viewButton = new Rectangle();
	private final Picker back, faces, felt;
	private final FallingCards rain;
	private final Sparks sparks = new Sparks();
	private int feltFrom;
	private float backShown, feltFade = 1, clock, viewW = 800, viewH = 480;

	CollectionPage(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		this.art = paint.art;
		this.rain = new FallingCards(paint.assets, GameOptions.random(game.options().seed, 0xC011L));
		Settings s = game.settings();
		back = new Picker(Part.BACK, s::setCardBack);
		faces = new Picker(Part.FACES, s::setCardFaces);
		felt = new Picker(Part.FELT, s::setFelt);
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
		Settings s = game.settings();
		back.chosen = s.cardBack().ordinal();
		backShown = back.chosen;
		faces.chosen = s.cardFaces().ordinal();
		felt.chosen = s.felt().ordinal();
		feltFrom = felt.chosen;
		feltFade = 1;
		paint.assets.dress(s);
	}

	@Override
	public void update(float dt) {
		backShown += (back.chosen - backShown) * Math.min(1, dt * SLIDE);
		feltFade = Math.min(1, feltFade + dt * FADE);
		clock += dt;
		rain.update(dt, viewW, viewH);
		sparks.step(dt);
	}

	void unlockAll(boolean on) {
		Settings s = game.settings();
		s.setAllLooks(on);
		if (!on) {
			s.setCardBack(Cosmetic.CLASSIC);
			s.setCardFaces(Cosmetic.CLASSIC);
			s.setFelt(Cosmetic.CLASSIC);
		}
		show();
	}

	private boolean owned(Part part, int i) {
		return game.settings().allLooks() || ALL[i].owned(part, game.records().campaign());
	}

	@Override
	public boolean drawBackdrop(float w, float h) {
		viewW = w;
		viewH = h;
		drawFelt(feltFrom, w, h, 1);
		drawFelt(felt.chosen, w, h, feltFade);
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
		drawBacks(page.x + page.width * BACKS_X, pageTop - BACKS_TOP);
		drawFeltSwatch(page.x + page.width * FELT_X, pageTop - BACKS_TOP);
		sparks.draw(paint.batch, paint.assets.glow);
	}

	private void shelfTitle(String title, float cx, float top) {
		paint.centred(paint.serif(TITLE_TEXT, Palette.GOLD_LIGHT), title, cx, top - TITLE_DROP);
	}

	private float popped(Picker p) {
		return 1 + POP_SIZE * (1 - POP.progress(clock - p.since));
	}

	private void drawFaces(float cx, float top) {
		shelfTitle("Card faces", cx, top);
		float rowW = RUN.size() * FACE_W + (RUN.size() - 1) * FACE_GAP, cy = top - TITLE_GAP - FACE_H / 2;
		faces.at.set(cx, cy);
		boolean has = faces.owned();
		if (has) {
			paint.glowAt(cx, cy, rowW * RUN_GLOW_W, FACE_H * RUN_GLOW_H, paint.faded(HALO, RUN_GLOW * GLOWING.at(clock)));
		}
		dealRun(cx, cy, has);
		if (!has) {
			paint.centred(paint.assets.padlock, cx, cy, LOCK);
		}
		float labelY = cy - FACE_H / 2 - LABEL_GAP;
		faces.arrows(cx, rowW / 2 + ARROW, cy);
		faces.caption(ALL[faces.chosen].facesLabel(), cx, labelY);
		viewButton.set(0, 0, 0, 0);
		if (has) {
			run.set(cx - rowW / 2, cy - FACE_H / 2, rowW, FACE_H);
			paint.button(Painter.centred(viewButton, cx + VIEW_X, labelY - VIEW_DROP, VIEW_W, VIEW_H), "View", paint.assets.buttonAlt);
		} else {
			run.set(0, 0, 0, 0);
		}
	}

	private void dealRun(float cx, float cy, boolean has) {
		float since = clock - faces.since;
		for (int k = 0; k < RUN.size(); k++) {
			float from = k - (RUN.size() - 1) / 2f, dealt = DEAL.progress(since - k * DEAL_STAGGER);
			float x = cx + from * (FACE_W + FACE_GAP) * dealt - FACE_W / 2;
			float y = cy - FACE_H / 2 - from * from * FACE_DIP * dealt, angle = -from * FACE_TILT * dealt;
			art.sized(FACE_W, FACE_H).shadow(x, y, CARD_LIFT);
			if (has) {
				paint.batch.draw(paint.assets.face(RUN.get(k)), x, y, FACE_W / 2, FACE_H / 2, FACE_W, FACE_H, 1, 1, angle);
			} else {
				paint.turned(paint.assets.lockedCard, paint.box(x, y, FACE_W, FACE_H), angle);
			}
		}
	}

	private void drawBacks(float cx, float top) {
		shelfTitle("Card back", cx, top);
		float cy = top - TITLE_GAP - BACK_H / 2;
		back.at.set(cx, cy);
		for (int ring = ALL.length; ring >= 0; ring--) {
			for (int i = 0; i < ALL.length; i++) {
				if (Math.round(Math.abs(i - backShown)) == ring) {
					drawBack(i, cx, cy);
				}
			}
		}
		float labelY = cy - BACK_H / 2 - LABEL_GAP;
		back.arrows(cx, ARROW_X, labelY);
		back.caption(ALL[back.chosen].label, cx, labelY);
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
		art.sized(cw, ch).shadow(x, y, CARD_LIFT, alpha);
		paint.batch.setColor(1, 1, 1, alpha);
		paint.batch.draw(has ? paint.assets.backOf(ALL[i]) : paint.assets.lockedCard, x, y, cw, ch);
		if (!has) {
			float lock = LOCK * scale;
			paint.centred(paint.assets.padlock, x + cw / 2, y + ch / 2, lock);
		}
		paint.batch.setColor(Color.WHITE);
	}

	private void drawChosenBack(int i, float cx, float cy, float near) {
		float size = popped(back);
		float cw = BACK_W * size, ch = BACK_H * size, x = cx - cw / 2, y = cy - ch / 2 + MathUtils.sin(clock * 2f) * BOB;
		paint.glow(cx - cw * BACK_GLOW_BESIDE, y - ch * BACK_GLOW_BELOW, cw * BACK_GLOW_W, ch * BACK_GLOW_H,
				paint.faded(HALO, GLOWING.at(clock) * near));
		art.sized(cw, ch).shadow(x, y, CHOSEN_LIFT);
		paint.batch.draw(paint.assets.backOf(ALL[i]), x, y, cw, ch);
		glints.on(x, y, cw, ch).draw(paint, GLINTED, clock, near);
		drawShine(x, y, cw, ch, near);
	}

	private void drawShine(float x, float y, float cw, float ch, float near) {
		float shine = (clock % SHINE_EVERY) / SHINE_LEN;
		if (shine < 1) {
			float sw = cw * SHINE_W;
			paint.glow(x + cw * shine - sw / 2, y, sw, ch, paint.faded(Palette.LAMP, SHINE_STRENGTH * near * MathUtils.sin(shine * MathUtils.PI)));
		}
	}

	private void drawFeltSwatch(float cx, float top) {
		shelfTitle("Table felt", cx, top);
		float size = popped(felt);
		float sw = SWATCH_W * size, sh = SWATCH_H * size, cy = top - TITLE_GAP - BACK_H / 2, x = cx - sw / 2, y = cy - sh / 2;
		felt.at.set(cx, cy);
		boolean has = felt.owned();
		if (has) {
			paint.glow(cx - sw * CLOTH_GLOW_BESIDE, y - sh * CLOTH_GLOW_BELOW, sw * CLOTH_GLOW_W, sh * CLOTH_GLOW_H,
					paint.faded(HALO, CLOTH_GLOW * GLOWING.at(clock)));
		}
		art.sized(sw, sh).shadow(x, y, CHOSEN_LIFT);
		paint.rect(x - RIM_W, y - RIM_W, sw + 2 * RIM_W, sh + 2 * RIM_W, RIM);
		if (has) {
			drawCloth(x, y, sw, sh);
		} else {
			paint.rect(x, y, sw, sh, LOCKED_FELT);
			paint.centred(paint.assets.padlock, cx, cy, LOCK);
		}
		float labelY = cy - BACK_H / 2 - LABEL_GAP;
		felt.arrows(cx, ARROW_X, labelY);
		felt.caption(ALL[felt.chosen].label, cx, labelY);
	}

	private void drawCloth(float x, float y, float sw, float sh) {
		Texture t = paint.assets.feltOf(ALL[felt.chosen]);
		int srcH = t.getHeight() / 2, srcW = (int) (srcH * SWATCH_W / SWATCH_H);
		paint.batch.draw(t, x, y, sw, sh, (t.getWidth() - srcW) / 2, (t.getHeight() - srcH) / 2, srcW, srcH, false, false);
	}

	@Override
	public boolean tap(float x, float y) {
		if (run.contains(x, y) || viewButton.contains(x, y)) {
			game.showDeck();
			return false;
		}
		int feltWas = felt.chosen;
		if (!back.tap(x, y) && !faces.tap(x, y) && !felt.tap(x, y)) {
			tapNeighbourBack(x, y);
		}
		if (felt.chosen != feltWas) {
			feltFrom = feltWas;
			feltFade = 0;
		}
		return false;
	}

	private void tapNeighbourBack(float x, float y) {
		for (int i = 0; i < ALL.length; i++) {
			if (Math.abs(i - back.chosen) == 1 && backCards[i].contains(x, y)) {
				back.view(i);
				return;
			}
		}
	}

	private final class Picker {
		private final Part part;
		private final Consumer<Cosmetic> wear;
		private final Rectangle left = new Rectangle(), right = new Rectangle();
		private final String[] needs = new String[ALL.length];
		final Vector2 at = new Vector2();
		int chosen;
		float since = LONG_AGO;

		Picker(Part part, Consumer<Cosmetic> wear) {
			this.part = part;
			this.wear = wear;
			for (int i = 0; i < ALL.length; i++) {
				needs[i] = ALL[i].needs(part);
			}
		}

		boolean owned() {
			return CollectionPage.this.owned(part, chosen);
		}

		void arrows(float cx, float spread, float y) {
			paint.button(Painter.centred(left, cx - spread, y - ARROW / 2, ARROW, ARROW), "<", paint.assets.buttonAlt);
			paint.button(Painter.centred(right, cx + spread, y - ARROW / 2, ARROW, ARROW), ">", paint.assets.buttonAlt);
		}

		void caption(String label, float cx, float y) {
			paint.centred(paint.serif(1.3f, Palette.CREAM), label, cx, y + CAPTION_RISE);
			if (!owned()) {
				paint.centred(paint.ui(0.9f, Palette.MUTED), needs[chosen], cx, y - NEEDS_DROP);
			}
		}

		boolean tap(float x, float y) {
			if (left.contains(x, y)) {
				view(chosen - 1);
			} else if (right.contains(x, y)) {
				view(chosen + 1);
			} else {
				return false;
			}
			return true;
		}

		void view(int i) {
			if (i < 0 || i >= ALL.length) {
				game.audio().play(Audio.Effect.TANKARD);
				return;
			}
			chosen = i;
			since = clock;
			if (owned()) {
				wear.accept(ALL[i]);
				paint.assets.dress(game.settings());
				sparks.burst(at.x, at.y, SPARKS);
				game.audio().play(Audio.Effect.MEDAL, 0.6f);
			}
		}
	}
}
