package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Campaign;
import ohheck.campaign.Cosmetic;
import ohheck.platform.Settings;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The Hall of Fame's collection: the card backs on a carousel, the one in the middle large and its neighbours
 * stepping back, and the felts shown across the whole screen, cycled with the arrows below. A back or felt not yet
 * won is shown greyed under a padlock, with the chapter that wins it; landing on one you own puts it on.
 */
final class CollectionPage implements HallPage {

	private static final float CARD_H = 168, CARD_W = CARD_H * 73 / 98, STEP_X = 132, SIDE_SCALE = 0.72f, FAR_SCALE = 0.52f,
			SLIDE = 9f, FADE = 5f, ARROW = 52, PLATE_W = 330, PLATE_H = 92, LOCK = 54;
	private static final Color SHEER = new Color(0.1f, 0.1f, 0.1f, 0.62f), PLATE = new Color(0.04f, 0.025f, 0.015f, 0.78f),
			FELT_SHEER = new Color(0.12f, 0.12f, 0.12f, 0.55f);
	private static final Cosmetic[] ALL = Cosmetic.values();

	private final Painter paint;
	private final GameHost game;
	private final CardArt art;
	private final String[] won = new String[ALL.length];
	private final Rectangle[] cards = new Rectangle[ALL.length];
	private final Rectangle backLeft = new Rectangle(), backRight = new Rectangle(), feltLeft = new Rectangle(),
			feltRight = new Rectangle();
	private int back, felt, feltFrom;
	private float backShown, feltFade = 1;

	CollectionPage(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		this.art = new CardArt(paint.batch, paint.assets);
		for (int i = 0; i < ALL.length; i++) {
			won[i] = ALL[i].wonBy == null ? "" : "Won by clearing Chapter " + ALL[i].wonBy.number();
			cards[i] = new Rectangle();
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
		back = game.settings().cardBack().ordinal();
		felt = game.settings().felt().ordinal();
		feltFrom = felt;
		backShown = back;
		feltFade = 1;
	}

	@Override
	public void update(float dt) {
		backShown += (back - backShown) * Math.min(1, dt * SLIDE);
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
		if (!ALL[felt].owned(progress())) {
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
		float cx = page.x + page.width / 2, pageTop = page.y + page.height, cy = pageTop - 46 - CARD_H / 2;
		paint.centred(paint.serif(1.4f, Palette.GOLD_LIGHT), "Card back", cx, pageTop - 6);
		for (int ring = ALL.length; ring >= 0; ring--) {
			for (int i = 0; i < ALL.length; i++) {
				if (Math.round(Math.abs(i - backShown)) == ring) {
					drawCard(i, cx, cy);
				}
			}
		}
		Cosmetic shown = ALL[back];
		boolean owned = shown.owned(progress());
		float captionY = cy - CARD_H / 2 - 18;
		paint.centred(paint.serif(1.3f, Palette.CREAM), shown.label, cx, captionY);
		paint.centred(paint.ui(0.95f, owned ? Palette.GOLD : Palette.MUTED), owned ? "In use" : won[back], cx, captionY - 28);
		arrows(backLeft, backRight, cx, cy, STEP_X * 1.7f + CARD_W * FAR_SCALE / 2 + 38);
		drawFeltPlate(cx, page.y + PLATE_H / 2 + 4);
	}

	private void drawCard(int i, float cx, float cy) {
		float offset = i - backShown, distance = Math.min(2, Math.abs(offset));
		float scale = distance <= 1 ? MathUtils.lerp(1, SIDE_SCALE, distance) : MathUtils.lerp(SIDE_SCALE, FAR_SCALE, distance - 1);
		float cw = CARD_W * scale, ch = CARD_H * scale, x = cx + Math.signum(offset) * STEP_X * (distance <= 1 ? distance : 1 + (distance - 1) * 0.7f)
				- cw / 2, y = cy - ch / 2, alpha = MathUtils.clamp(1.6f - distance * 0.55f, 0, 1);
		cards[i].set(x, y, cw, ch);
		if (alpha <= 0) {
			return;
		}
		art.shadow(x, y, cw, ch, 6, alpha);
		paint.batch.setColor(1, 1, 1, alpha);
		paint.batch.draw(paint.assets.backOf(ALL[i]), x, y, cw, ch);
		paint.batch.setColor(Color.WHITE);
		if (!ALL[i].owned(progress())) {
			paint.rect(x, y, cw, ch, SHEER);
			float lock = LOCK * scale;
			paint.batch.setColor(1, 1, 1, alpha);
			paint.batch.draw(paint.assets.padlock, x + cw / 2 - lock / 2, y + ch / 2 - lock / 2, lock, lock);
			paint.batch.setColor(Color.WHITE);
		}
	}

	private void arrows(Rectangle left, Rectangle right, float cx, float cy, float apart) {
		paint.button(left, "<", cx - apart, cy - ARROW / 2, ARROW, ARROW, paint.assets.buttonAlt);
		paint.button(right, ">", cx + apart, cy - ARROW / 2, ARROW, ARROW, paint.assets.buttonAlt);
	}

	private void drawFeltPlate(float cx, float cy) {
		paint.rect(cx - PLATE_W / 2, cy - PLATE_H / 2, PLATE_W, PLATE_H, PLATE);
		Cosmetic shown = ALL[felt];
		boolean owned = shown.owned(progress());
		paint.centred(paint.ui(0.9f, Palette.MUTED), "Table felt", cx, cy + PLATE_H / 2 - 10);
		paint.centred(paint.serif(1.3f, Palette.CREAM), shown.label, cx, cy + 8);
		paint.centred(paint.ui(0.9f, owned ? Palette.GOLD : Palette.MUTED), owned ? "In use" : won[felt], cx, cy - 22);
		if (!owned) {
			paint.batch.draw(paint.assets.padlock, cx + PLATE_W / 2 - 44, cy - 16, 32, 32);
		}
		arrows(feltLeft, feltRight, cx, cy, PLATE_W / 2 + 40);
	}

	@Override
	public boolean tap(float x, float y) {
		if (backLeft.contains(x, y)) {
			viewBack(back - 1);
		} else if (backRight.contains(x, y)) {
			viewBack(back + 1);
		} else if (feltLeft.contains(x, y)) {
			viewFelt(felt - 1);
		} else if (feltRight.contains(x, y)) {
			viewFelt(felt + 1);
		} else {
			for (int i = 0; i < cards.length; i++) {
				if (i != back && cards[i].contains(x, y)) {
					viewBack(i);
					return false;
				}
			}
		}
		return false;
	}

	private void viewBack(int i) {
		back = MathUtils.clamp(i, 0, ALL.length - 1);
		if (ALL[back].owned(progress())) {
			Settings s = game.settings();
			s.setCardBack(ALL[back]);
			game.assets().dress(s.cardBack(), s.felt());
		}
	}

	private void viewFelt(int i) {
		feltFrom = felt;
		felt = (i + ALL.length) % ALL.length;
		feltFade = 0;
		if (ALL[felt].owned(progress())) {
			Settings s = game.settings();
			s.setFelt(ALL[felt]);
			game.assets().dress(s.cardBack(), s.felt());
		}
	}
}
