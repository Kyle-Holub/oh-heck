package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic.Part;
import ohheck.campaign.Cosmetic;
import ohheck.platform.Settings;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The Hall of Fame's collection: the card backs and the champions' card faces on two carousels side by side, the
 * one in the middle large and its neighbours stepping back, and the felts shown across the whole screen, cycled with
 * the arrows below. A look not yet won is shown greyed under a padlock, with the seals that win it and how many of
 * them are earned; landing on one you own chooses it, and the Hall of Fame puts it on when it closes.
 */
final class CollectionPage implements HallPage {

	private static final float CARD_H = 150, CARD_W = CARD_H * 73 / 98, STEP_X = 84, SIDE_SCALE = 0.62f, SLIDE = 9f,
			FADE = 5f, ARROW = 40, ARROW_X = 100, PLATE_W = 330, PLATE_H = 92, LOCK = 46;
	private static final Color SHEER = new Color(0.1f, 0.1f, 0.1f, 0.62f), PLATE = new Color(0.04f, 0.025f, 0.015f, 0.78f),
			FELT_SHEER = new Color(0.12f, 0.12f, 0.12f, 0.55f);
	private static final Cosmetic[] ALL = Cosmetic.values();

	private final Painter paint;
	private final GameHost game;
	private final CardArt art;
	private final String[][] needs = new String[Part.values().length][ALL.length];
	private final Color sheer = new Color();
	private final Carousel backs = new Carousel("Card back", Part.BACK), faces = new Carousel("Card faces", Part.FACES);
	private final Rectangle feltLeft = new Rectangle(), feltRight = new Rectangle();
	private int felt, feltFrom;
	private float feltFade = 1;

	CollectionPage(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		this.art = new CardArt(paint.batch, paint.assets);
	}

	private final class Carousel {
		final String title;
		final Part part;
		final boolean ofFaces;
		final Rectangle[] cards = new Rectangle[ALL.length];
		final Rectangle left = new Rectangle(), right = new Rectangle();
		int chosen;
		float shown;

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
			art.shadow(x, y, cw, ch, 6, alpha);
			paint.batch.setColor(1, 1, 1, alpha);
			paint.batch.draw(ofFaces ? paint.assets.kingOf(ALL[i]) : paint.assets.backOf(ALL[i]), x, y, cw, ch);
			if (!ALL[i].owned(part, progress())) {
				paint.rect(x, y, cw, ch, sheer.set(SHEER).mul(1, 1, 1, alpha));
				float lock = LOCK * scale;
				paint.batch.setColor(1, 1, 1, alpha);
				paint.batch.draw(paint.assets.padlock, x + cw / 2 - lock / 2, y + ch / 2 - lock / 2, lock, lock);
			}
			paint.batch.setColor(Color.WHITE);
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
			chosen = MathUtils.clamp(i, 0, ALL.length - 1);
			if (ALL[chosen].owned(part, progress())) {
				if (ofFaces) {
					game.settings().setCardFaces(ALL[chosen]);
				} else {
					game.settings().setCardBack(ALL[chosen]);
				}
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
						: part.seals + " seals in Chapter " + c.number() + ", " + progress().seals(c) + " so far";
			}
		}
		Settings s = game.settings();
		backs.show(s.cardBack());
		faces.show(s.cardFaces());
		felt = s.felt().ordinal();
		feltFrom = felt;
		feltFade = 1;
	}

	@Override
	public void update(float dt) {
		backs.update(dt);
		faces.update(dt);
		feltFade = Math.min(1, feltFade + dt * FADE);
	}

	private Campaign progress() {
		return game.records().campaign();
	}

	@Override
	public boolean drawBackdrop(float w, float h) {
		Texture from = paint.assets.feltOf(ALL[feltFrom]), to = paint.assets.feltOf(ALL[felt]);
		paint.batch.draw(from, 0, 0, w, h);
		paint.batch.setColor(1, 1, 1, feltFade);
		paint.batch.draw(to, 0, 0, w, h);
		paint.batch.setColor(Color.WHITE);
		if (!ALL[felt].owned(Part.FELT, progress())) {
			paint.rect(0, 0, w, h, FELT_SHEER);
		}
		return true;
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
	}

	private void drawFeltPlate(float cx, float cy) {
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
		}
	}
}
