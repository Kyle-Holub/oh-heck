package ohheck.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Badge;
import ohheck.campaign.Chapter;
import ohheck.rules.Suit;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The Hall of Fame's badges, in a glass case lined with velvet: the champions' badges along the top, the feats' below,
 * each named under it. An earned badge glows, a glint crossing it now and then and sparkles twinkling about it; one not
 * yet earned is a dark imprint in the velvet. Tapping a badge shows it up close, with how it is earned.
 */
final class BadgesPage implements HallPage {

	private static final float WOOD = 34, LABEL_H = 36, NAME_H = 30, CHAMPION = 0.29f, FEAT = 0.22f, IMPRINT = 0.6f, HALO = 0.16f,
			RAIL = 2;
	private static final float GLINT_EVERY = 4.5f, GLINT_SPREAD = 1.37f, GLINT_WIDTH = 0.22f, GLINT_ALPHA = 0.55f;
	private static final float SPARKLE_RATE = 0.7f, SPARKLE_SIZE = 20, SPARKLE_REACH = 0.42f, SPARKLE_HUE = 0.12f;
	private static final int SPARKLES = 2;
	private static final float CLOSE_W = 660, CLOSE_H = 330, CLOSE_BADGE = 240, CLOSE_PAD = 26, CLOSE_TITLE_H = 56, CLOSE_GAP = 28;
	private static final Tween GLINT = Tween.over(0.9f, Ease.SMOOTH);
	private static final String CHAMPIONS = "Champions", FEATS = "Feats", EARNED = "Earned", NOT_YET = "Not earned yet",
			TAP = "Tap to close";

	private record Slot(String title, String how, Texture art, BooleanSupplier earned, float phase, Rectangle area) {
	}

	private final Painter paint;
	private final List<Slot> champions = new ArrayList<Slot>(), feats = new ArrayList<Slot>();
	private final Rectangle shelf = new Rectangle(), drawn = new Rectangle(), strip = new Rectangle(), box = new Rectangle();
	private Slot closeUp;
	private float clock;

	BadgesPage(Painter paint, GameHost game) {
		this.paint = paint;
		for (Chapter c : Chapter.values()) {
			champions.add(new Slot(suitWord(c.emblem) + " Badge", "Beat " + c.champion().name + " in chapter " + c.number() + "'s duel.",
					paint.assets.championBadge(c), () -> game.records().campaign().cleared(c), phase(c.ordinal()), new Rectangle()));
		}
		for (Badge b : Badge.values()) {
			feats.add(new Slot(b.title, b.how + ".", paint.assets.featBadge(b), () -> game.records().campaign().has(b),
					phase(champions.size() + b.ordinal()), new Rectangle()));
		}
	}

	private static String suitWord(Suit s) {
		String name = s.name();
		return name.charAt(0) + name.substring(1, name.length() - 1).toLowerCase();
	}

	private static float phase(int index) {
		return index * GLINT_SPREAD % GLINT_EVERY;
	}

	void showBadge(int index) {
		closeUp = index < champions.size() ? champions.get(index) : feats.get(index - champions.size());
	}

	@Override
	public String name() {
		return "Badges";
	}

	@Override
	public String tag() {
		return closeUp != null ? "badges:badge" : "badges";
	}

	@Override
	public void show() {
		closeUp = null;
	}

	@Override
	public void update(float dt) {
		clock += dt;
	}

	@Override
	public boolean framed() {
		return false;
	}

	@Override
	public float height(Rectangle page) {
		return 0;
	}

	@Override
	public void draw(Rectangle page, float top, float time) {
		paint.batch.draw(paint.assets.badgeCase, page.x, page.y, page.width, page.height);
		float inner = page.height - 2 * WOOD, big = LABEL_H + inner * CHAMPION + NAME_H, small = LABEL_H + inner * FEAT + NAME_H;
		float gap = (inner - big - small) / 3, x = page.x + WOOD, w = page.width - 2 * WOOD, y = page.y + page.height - WOOD - gap;
		shelf.set(x, y - big, w, big);
		row(champions, CHAMPIONS, shelf);
		paint.rect(x + w * 0.1f, shelf.y - gap / 2, w * 0.8f, RAIL, paint.faded(Palette.GOLD, 0.35f));
		shelf.set(x, shelf.y - gap - small, w, small);
		row(feats, FEATS, shelf);
		paint.batch.draw(paint.assets.badgeGlass, page.x, page.y, page.width, page.height);
	}

	private void row(List<Slot> slots, String label, Rectangle at) {
		float top = at.y + at.height, size = at.height - LABEL_H - NAME_H, step = at.width / slots.size();
		paint.centred(paint.serif(1.15f, Palette.GOLD), label, at.x + at.width / 2, top - 6);
		for (int i = 0; i < slots.size(); i++) {
			Slot s = slots.get(i);
			float cx = at.x + step * (i + 0.5f);
			s.area().set(cx - step / 2, at.y, step, at.height - LABEL_H);
			drawn.set(cx - size / 2, top - LABEL_H - size, size, size);
			boolean earned = s.earned().getAsBoolean();
			badge(s, drawn, earned);
			paint.centred(paint.ui(0.95f, earned ? Palette.CREAM : Palette.MUTED), s.title(), cx, at.y + NAME_H - 6);
		}
	}

	private void badge(Slot s, Rectangle at, boolean earned) {
		if (!earned) {
			paint.batch.setColor(0, 0, 0, IMPRINT);
			paint.batch.draw(s.art(), at.x, at.y, at.width, at.height);
			paint.batch.setColor(Color.WHITE);
			return;
		}
		float t = clock + s.phase();
		paint.glow(at.x - at.width / 2, at.y - at.height / 2, at.width * 2, at.height * 2, paint.faded(Palette.EMBER, HALO));
		paint.batch.draw(s.art(), at.x, at.y, at.width, at.height);
		glint(s.art(), at, t);
		sparkles(at, t);
	}

	private void glint(Texture art, Rectangle at, float t) {
		float into = t % GLINT_EVERY;
		if (!GLINT.active(into)) {
			return;
		}
		float band = at.width * GLINT_WIDTH;
		strip.set(GLINT.value(into, at.x - band, at.x + at.width), at.y, band, at.height);
		if (!paint.clipTo(strip)) {
			return;
		}
		paint.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		paint.batch.setColor(1, 1, 1, GLINT_ALPHA);
		paint.batch.draw(art, at.x, at.y, at.width, at.height);
		paint.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		paint.batch.setColor(Color.WHITE);
		paint.unclip();
	}

	private void sparkles(Rectangle at, float t) {
		float cx = at.x + at.width / 2, cy = at.y + at.height / 2;
		for (int k = 0; k < SPARKLES; k++) {
			float life = t * SPARKLE_RATE + k * 0.5f;
			int n = (int) life;
			float twinkle = MathUtils.sin((life - n) * MathUtils.PI), angle = n * 2.4f + k * 3.1f;
			float reach = at.width * (SPARKLE_REACH + 0.06f * MathUtils.sin(n * 1.7f));
			paint.sparkle(cx + MathUtils.cos(angle) * reach, cy + MathUtils.sin(angle) * reach, SPARKLE_SIZE * twinkle, SPARKLE_HUE, twinkle);
		}
		paint.batch.setColor(Color.WHITE);
	}

	@Override
	public void drawOver(float w, float h) {
		if (closeUp == null) {
			return;
		}
		boolean earned = closeUp.earned().getAsBoolean();
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		box.set(w / 2 - CLOSE_W / 2, h / 2 - CLOSE_H / 2, CLOSE_W, CLOSE_H);
		paint.frame(paint.assets.panelTurn, box.x, box.y, box.width, box.height);
		drawn.set(box.x + CLOSE_PAD, box.y + (CLOSE_H - CLOSE_BADGE) / 2, CLOSE_BADGE, CLOSE_BADGE);
		badge(closeUp, drawn, earned);
		float tx = drawn.x + CLOSE_BADGE + CLOSE_PAD, tw = box.x + box.width - CLOSE_PAD - tx, top = box.y + box.height - CLOSE_PAD - 10;
		paint.serif(1.6f, Palette.GOLD).draw(paint.batch, closeUp.title(), tx, top);
		BitmapFont f = paint.ui(1.1f, Palette.CREAM);
		paint.glyphs.setText(f, closeUp.how(), Palette.CREAM, tw, Align.left, true);
		float below = top - CLOSE_TITLE_H - paint.glyphs.height - CLOSE_GAP;
		f.draw(paint.batch, closeUp.how(), tx, top - CLOSE_TITLE_H, tw, Align.left, true);
		paint.ui(1.05f, earned ? Palette.GOLD_LIGHT : Palette.MUTED).draw(paint.batch, earned ? EARNED : NOT_YET, tx, below);
		paint.text(paint.ui(0.9f, Palette.GOLD), TAP, box.x + box.width - CLOSE_PAD, box.y + CLOSE_PAD + 8, false);
	}

	@Override
	public boolean dismiss() {
		if (closeUp == null) {
			return false;
		}
		closeUp = null;
		return true;
	}

	@Override
	public boolean tap(float x, float y) {
		closeUp = slotAt(champions, x, y);
		if (closeUp == null) {
			closeUp = slotAt(feats, x, y);
		}
		return false;
	}

	private static Slot slotAt(List<Slot> slots, float x, float y) {
		for (Slot s : slots) {
			if (s.area().contains(x, y)) {
				return s;
			}
		}
		return null;
	}
}
