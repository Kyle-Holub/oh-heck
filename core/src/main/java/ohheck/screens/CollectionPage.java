package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic.Part;
import ohheck.campaign.Cosmetic;
import ohheck.anim.Ease;
import ohheck.anim.Tween;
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
 * The Hall of Fame's collection: the card backs and the champions' card faces on two carousels side by side, the
 * one in the middle large and its neighbours stepping back, and the felts shown across the whole screen, cycled with
 * the arrows below, while cards in the chosen look fall behind them. The back in the middle glows and glitters; the
 * faces in the middle fan open into a run of the deck. A look not yet won stays hidden: a plain grey card under a
 * padlock, or a grey felt, with the seals that win it; landing on one you own chooses it with a burst of sparks.
 */
final class CollectionPage implements HallPage {

	private static final float CARD_H = 150, CARD_W = CARD_H * 73 / 98, STEP_X = 84, SIDE_SCALE = 0.62f, SLIDE = 9f,
			FADE = 5f, ARROW = 40, ARROW_X = 100, PLATE_W = 330, PLATE_H = 92, LOCK = 46;
	private static final Color PLATE = new Color(0.04f, 0.025f, 0.015f, 0.78f), HALO = new Color(1f, 0.82f, 0.45f, 0.9f);
	private static final Cosmetic[] ALL = Cosmetic.values();
	private static final Card[] FAN = { Card.parse("10D"), Card.parse("JC"), Card.parse("QH"), Card.parse("KS"), Card.parse("AH") };
	private static final Card GLINTED = Card.parse("AS");
	private static final Tween POP = Tween.over(0.4f, Ease.OUT), FAN_OPEN = Tween.over(0.5f, Ease.OUT).after(0.1f);
	private static final float FAN_ANGLE = 9, FAN_SCALE = 0.8f, POP_SIZE = 0.14f, BOB = 3, SPARKS = 40, SHINE_EVERY = 3.5f, SHINE_LEN = 0.9f;

	private final Painter paint;
	private final GameHost game;
	private final CardArt art;
	private final String[][] needs = new String[Part.values().length][ALL.length];
	private final Color lockedFelt = new Color();
	private final Carousel backs = new Carousel("Card back", Part.BACK), faces = new Carousel("Card faces", Part.FACES);
	private final Rectangle feltLeft = new Rectangle(), feltRight = new Rectangle();
	private final FallingCards rain;
	private final Sparks sparks = new Sparks();
	private int felt, feltFrom;
	private float feltFade = 1, time, viewW = 800, viewH = 480, plateX, plateY;

	CollectionPage(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		this.art = new CardArt(paint.batch, paint.assets);
		this.rain = new FallingCards(paint.assets, GameOptions.random(game.options().seed, 0xC011L));
	}

	private void celebrate(float x, float y) {
		paint.assets.dress(game.settings());
		sparks.burst(x, y, (int) SPARKS);
		game.audio().play(Audio.Effect.MEDAL, 0.6f);
	}

	private final class Carousel {
		final String title;
		final Part part;
		final boolean ofFaces;
		final Rectangle[] cards = new Rectangle[ALL.length];
		final Rectangle left = new Rectangle(), right = new Rectangle();
		int chosen;
		float shown, chosenAt = -10, cx, cy;

		Carousel(String title, Part part) {
			this.title = title;
			this.part = part;
			this.ofFaces = part == Part.FACES;
			for (int i = 0; i < ALL.length; i++) {
				cards[i] = new Rectangle();
			}
		}

		void show(Cosmetic c) {
			chosen = c.ordinal();
			shown = chosen;
		}

		void update(float dt) {
			shown += (chosen - shown) * Math.min(1, dt * SLIDE);
		}

		void draw(float cx, float top) {
			paint.centred(paint.serif(1.3f, Palette.GOLD_LIGHT), title, cx, top - 6);
			float cy = top - 34 - CARD_H / 2;
			this.cx = cx;
			this.cy = cy;
			for (int ring = ALL.length; ring >= 0; ring--) {
				for (int i = 0; i < ALL.length; i++) {
					if (Math.round(Math.abs(i - shown)) == ring) {
						drawCard(i, cx, cy);
					}
				}
			}
			Cosmetic c = ALL[chosen];
			float labelY = cy - CARD_H / 2 - 34;
			paint.button(left, "<", cx - ARROW_X, labelY - ARROW / 2, ARROW, ARROW, paint.assets.buttonAlt);
			paint.button(right, ">", cx + ARROW_X, labelY - ARROW / 2, ARROW, ARROW, paint.assets.buttonAlt);
			paint.centred(paint.serif(1.3f, Palette.CREAM), ofFaces ? c.facesLabel() : c.label, cx, labelY + 9);
			if (!c.owned(part, progress())) {
				paint.centred(paint.ui(0.9f, Palette.MUTED), needs[part.ordinal()][chosen], cx, labelY - 30);
			}
		}

		private void drawCard(int i, float cx, float cy) {
			float offset = i - shown, distance = Math.abs(offset), scale = MathUtils.lerp(1, SIDE_SCALE, Math.min(1, distance));
			float cw = CARD_W * scale, ch = CARD_H * scale, x = cx + offset * STEP_X - cw / 2, y = cy - ch / 2;
			float alpha = MathUtils.clamp(2 - distance, 0, 1);
			cards[i].set(x, y, cw, ch);
			if (alpha <= 0) {
				return;
			}
			boolean owned = ALL[i].owned(part, progress());
			if (owned && distance < 0.5f) {
				drawStar(i, cx, cy, 1 - distance * 2);
				return;
			}
			art.shadow(x, y, cw, ch, 6, alpha);
			paint.batch.setColor(1, 1, 1, alpha);
			paint.batch.draw(!owned ? paint.assets.lockedCard : ofFaces ? paint.assets.kingOf(ALL[i]) : paint.assets.backOf(ALL[i]),
					x, y, cw, ch);
			if (!owned) {
				float lock = LOCK * scale;
				paint.batch.draw(paint.assets.padlock, x + cw / 2 - lock / 2, y + ch / 2 - lock / 2, lock, lock);
			}
			paint.batch.setColor(Color.WHITE);
		}

		private void drawStar(int i, float cx, float cy, float near) {
			float since = time - chosenAt, size = 1 + POP_SIZE * (1 - POP.progress(since));
			float cw = CARD_W * size, ch = CARD_H * size, y = cy - ch / 2 + MathUtils.sin(time * 2f) * BOB;
			float halo = (0.75f + 0.25f * MathUtils.sin(time * 3f)) * near;
			paint.glow(cx - cw * 1.5f, y - ch * 0.3f, cw * 3f, ch * 1.55f, HALO, HALO.a * halo);
			if (!ofFaces) {
				art.shadow(cx - cw / 2, y, cw, ch, 8);
				paint.batch.draw(paint.assets.backOf(ALL[i]), cx - cw / 2, y, cw, ch);
				Glints.draw(paint.batch, paint.assets.glow, GLINTED, cx - cw / 2, y, cw, ch, cw, 0, time, near);
				float shine = (time % SHINE_EVERY) / SHINE_LEN;
				if (shine < 1) {
					float sw = cw * 0.35f, sx = cx - cw / 2 + cw * shine - sw / 2;
					paint.glow(sx, y, sw, ch, Palette.LAMP, 0.6f * near * MathUtils.sin(shine * MathUtils.PI));
				}
				return;
			}
			float open = FAN_OPEN.progress(since) * near, fw = cw * FAN_SCALE, fh = ch * FAN_SCALE;
			art.shadow(cx - fw / 2, y, fw, fh, 8);
			for (int k = 0; k < FAN.length; k++) {
				float angle = (FAN.length / 2 - k) * FAN_ANGLE * open;
				paint.batch.draw(paint.assets.face(FAN[k]), cx - fw / 2, y, fw / 2, -fh * 0.3f, fw, fh, 1, 1, angle);
			}
		}

		boolean tap(float x, float y) {
			if (left.contains(x, y)) {
				view(chosen - 1);
				return true;
			}
			if (right.contains(x, y)) {
				view(chosen + 1);
				return true;
			}
			for (int i = 0; i < cards.length; i++) {
				if (i != chosen && Math.abs(i - chosen) == 1 && cards[i].contains(x, y)) {
					view(i);
					return true;
				}
			}
			return false;
		}

		private void view(int i) {
			if (i < 0 || i >= ALL.length) {
				game.audio().play(Audio.Effect.TANKARD);
				return;
			}
			chosen = i;
			chosenAt = time;
			if (ALL[chosen].owned(part, progress())) {
				if (ofFaces) {
					game.settings().setCardFaces(ALL[chosen]);
				} else {
					game.settings().setCardBack(ALL[chosen]);
				}
				celebrate(cx, cy);
			}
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
				needs[part.ordinal()][i] = c == null ? ""
						: part.seals + " seals in Chapter " + c.number();
			}
		}
		Settings s = game.settings();
		backs.show(s.cardBack());
		faces.show(s.cardFaces());
		felt = s.felt().ordinal();
		feltFrom = felt;
		feltFade = 1;
		paint.assets.dress(s);
	}

	@Override
	public void update(float dt) {
		backs.update(dt);
		faces.update(dt);
		feltFade = Math.min(1, feltFade + dt * FADE);
		time += dt;
		rain.update(dt, viewW, viewH);
		sparks.step(dt);
	}

	private Campaign progress() {
		return game.records().campaign();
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
		if (ALL[i].owned(Part.FELT, progress())) {
			paint.batch.setColor(1, 1, 1, alpha);
			paint.batch.draw(paint.assets.feltOf(ALL[i]), 0, 0, w, h);
			paint.batch.setColor(Color.WHITE);
		} else {
			paint.rect(0, 0, w, h, lockedFelt.set(0.2f, 0.2f, 0.2f, alpha));
		}
	}

	@Override
	public float height(Rectangle page) {
		return 0;
	}

	@Override
	public void draw(Rectangle page, float top, float time) {
		float pageTop = page.y + page.height, quarter = page.width / 4;
		backs.draw(page.x + quarter, pageTop);
		faces.draw(page.x + 3 * quarter, pageTop);
		drawFeltPlate(page.x + page.width / 2, page.y + PLATE_H / 2 + 4);
		sparks.draw(paint.batch, paint.assets.glow);
	}

	private void drawFeltPlate(float cx, float cy) {
		plateX = cx;
		plateY = cy;
		paint.rect(cx - PLATE_W / 2, cy - PLATE_H / 2, PLATE_W, PLATE_H, PLATE);
		Cosmetic shown = ALL[felt];
		boolean owned = shown.owned(Part.FELT, progress());
		paint.centred(paint.ui(0.9f, Palette.MUTED), "Table felt", cx, cy + PLATE_H / 2 - 10);
		paint.centred(paint.serif(1.3f, Palette.CREAM), shown.label, cx, owned ? cy : cy + 8);
		if (!owned) {
			paint.centred(paint.ui(0.9f, Palette.MUTED), needs[Part.FELT.ordinal()][felt], cx, cy - 22);
			paint.batch.draw(paint.assets.padlock, cx + PLATE_W / 2 - 44, cy - 16, 32, 32);
		}
		paint.button(feltLeft, "<", cx - PLATE_W / 2 - 40, cy - 52 / 2f, 52, 52, paint.assets.buttonAlt);
		paint.button(feltRight, ">", cx + PLATE_W / 2 + 40, cy - 52 / 2f, 52, 52, paint.assets.buttonAlt);
	}

	@Override
	public boolean tap(float x, float y) {
		if (feltLeft.contains(x, y)) {
			viewFelt(felt - 1);
		} else if (feltRight.contains(x, y)) {
			viewFelt(felt + 1);
		} else if (!backs.tap(x, y)) {
			faces.tap(x, y);
		}
		return false;
	}

	private void viewFelt(int i) {
		feltFrom = felt;
		felt = (i + ALL.length) % ALL.length;
		feltFade = 0;
		if (ALL[felt].owned(Part.FELT, progress())) {
			game.settings().setFelt(ALL[felt]);
			celebrate(plateX, plateY + PLATE_H / 2);
		}
	}
}
