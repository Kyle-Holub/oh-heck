package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.fx.Glints;
import ohheck.fx.Motes;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Suit;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.PostProcessor;

/* The trump's place on the table: the trump card or the picked suit, and the widow under it. */
final class TrumpSpot {

	private static final float TRUMP_LIFT = 4, TRUMP_GLOW_IN = 0.6f, TRUMP_GLOW_W = 1.9f, TRUMP_GLOW_H = 1.6f, TRUMP_LIGHT_RADIUS = 0.3f;
	private static final Color TRUMP_GLOW = new Color(1f, 0.78f, 0.4f, 0.22f);
	private static final Tween TRUMP_TURNING = Tween.over(TableFlow.TRUMP_FLIP_TIME, Ease.LINEAR),
			TRUMP_LIGHTING = Tween.over(TRUMP_GLOW_IN, Ease.LINEAR).after(TableFlow.TRUMP_FLIP_TIME);
	private static final String[] SUIT_SIGNS = { "\u2663", "\u2660", "\u2665", "\u2666" };
	private static final Color RED_TINT = new Color(0.95f, 0.25f, 0.2f, 1);
	static final float PUFF_LEN = 0.8f;
	private static final float PUFF_REACH = 80, PUFF_FROM = 18, PUFF_TEXT = 1.2f, PUFF_GROWS = 0.6f, PUFF_TURN = 0.3f, PUFF_RAISED = 10;
	private static final int PUFFS = 8;
	private static final Tween PICK_DROP = Tween.over(0.35f, Ease.IN);
	private static final float PICK_SWELL = 1.4f, PICK_RISE = -90, PICK_FADES_IN = 3, PICKED_EMBLEM = 0.72f;
	private static final Tween WIDOW_SLIDE = Tween.over(0.35f, Ease.OUT).after(TableFlow.TRUMP_FLIP_TIME);
	private static final float WIDOW_SCALE = 0.6f, WIDOW_GAP = 8, WIDOW_LIFT = 3;

	private final Glints glints = new Glints();
	private final Rectangle trumpArea = new Rectangle();
	private final Motes motes = new Motes();
	private final TableScene scene;
	private final PostProcessor post;
	private final SpriteBatch batch;
	private final Painter paint;
	private final Assets assets;
	private final TableLayout layout;
	private final CardArt art;
	private Suit shownPick;
	private float pickedAt;

	TrumpSpot(TableScene scene, Painter paint, CardArt art, PostProcessor post) {
		this.scene = scene;
		this.post = post;
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.layout = scene.layout();
		this.art = art;
	}

	void updateMotes(float dt, boolean trumpShowing) {
		trumpArea.set(layout.trumpX(), layout.trumpY(), layout.trumpW(), layout.trumpH());
		motes.update(dt, trumpShowing && scene.match().trumpCard() != null, trumpArea);
	}

	void draw(boolean gone) {
		TableFlow flow = scene.flow();
		if (gone) {
			motes.draw(batch, assets.glow);
			return;
		}
		if (flow.state().hidesTrump()) {
			return;
		}
		float x = layout.trumpX(), y = layout.trumpY(), cw = layout.trumpW(), ch = layout.trumpH();
		Match m = scene.match();
		if (m.trumpCard() == null || m.pickingTrump() || m.pickedTrump() != null) {
			if (!flow.beforeCardsDealt()) {
				batch.draw(assets.cardSlot, x, y, cw, ch);
				pickedTrump(x, y, cw, ch);
			}
			return;
		}
		art.sized(cw, ch).shadow(x, y, TRUMP_LIFT);
		float turned = flow.beforeCardsDealt() ? 0 : TRUMP_TURNING.progress(flow.trumpTime());
		float lit = TRUMP_LIGHTING.progress(flow.trumpTime());
		if (turned >= 1 && lit > 0) {
			float gw = cw * TRUMP_GLOW_W, gh = ch * TRUMP_GLOW_H;
			paint.glowAt(x + cw / 2, y + ch / 2, gw, gh, paint.faded(TRUMP_GLOW, lit));
		}
		Card trump = m.trumpCard();
		art.sized(cw, ch).flip(trump, x, y, turned);
		if (turned >= 1) {
			faceUpTrump(trump, trumpArea.set(x, y, cw, ch), lit);
		}
		motes.draw(batch, assets.glow);
	}

	private void faceUpTrump(Card trump, Rectangle area, float lit) {
		float cx = area.x + area.width / 2, cy = area.y + area.height / 2;
		suitPuff(trump.suit(), cx, cy, (scene.flow().trumpTime() - TableFlow.TRUMP_FLIP_TIME) / PUFF_LEN);
		glints.on(area.x, area.y, area.width, area.height).draw(paint, trump, scene.time(), lit);
		if (lit > 0) {
			post.light(cx / layout.w, cy / layout.h, TRUMP_LIGHT_RADIUS, lit);
		}
	}

	private void pickedTrump(float x, float y, float cw, float ch) {
		Suit s = scene.match().pickedTrump();
		if (s != shownPick) {
			shownPick = s;
			pickedAt = scene.time();
		}
		if (s == null) {
			return;
		}
		float since = scene.time() - pickedAt, drop = PICK_DROP.progress(since);
		float e = cw * PICKED_EMBLEM * (1 + PICK_SWELL * (1 - drop)), rise = PICK_RISE * (1 - drop);
		batch.setColor(1, 1, 1, Math.min(1, drop * PICK_FADES_IN));
		batch.draw(assets.emblem(s), x + (cw - e) / 2, y + (ch - e) / 2 - rise, e, e);
		batch.setColor(Color.WHITE);
		suitPuff(s, x + cw / 2, y + ch / 2, (since - PICK_DROP.end()) / PUFF_LEN);
	}

	private void suitPuff(Suit s, float cx, float cy, float p) {
		if (p < 0 || p >= 1) {
			return;
		}
		float e = Ease.OUT.apply(p);
		Color c = red(s) ? RED_TINT : Palette.CREAM;
		BitmapFont f = paint.serif(PUFF_TEXT + PUFF_GROWS * e, c, 1 - p);
		for (int k = 0; k < PUFFS; k++) {
			float a = k * MathUtils.PI2 / PUFFS + PUFF_TURN, r = PUFF_FROM + PUFF_REACH * e;
			paint.centred(f, SUIT_SIGNS[s.ordinal()], cx + MathUtils.cos(a) * r, cy + MathUtils.sin(a) * r + PUFF_RAISED);
		}
	}

	private static boolean red(Suit s) {
		return s == Suit.HEARTS || s == Suit.DIAMONDS;
	}

	void drawWidow() {
		Match m = scene.match();
		TableFlow flow = scene.flow();
		if (m.widow().isEmpty() || flow.beforeCardsDealt() || m.phase() == Match.Phase.HAND_OVER) {
			return;
		}
		float slide = WIDOW_SLIDE.progress(flow.trumpTime());
		float cw = layout.trumpW() * WIDOW_SCALE, ch = layout.trumpH() * WIDOW_SCALE, y = layout.trumpY() - ch - WIDOW_GAP;
		for (int k = 0; k < 2; k++) {
			float restX = layout.trumpX() + layout.trumpW() - (k + 1) * cw - k * WIDOW_GAP;
			float x = Ease.lerp(layout.trumpX() + layout.trumpW() / 2 - cw / 2, restX, slide);
			art.sized(cw, ch).shadow(x, y, WIDOW_LIFT);
			batch.setColor(1, 1, 1, slide);
			batch.draw(assets.back(), x, y, cw, ch);
		}
		batch.setColor(Color.WHITE);
	}
}
