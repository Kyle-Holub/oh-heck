package ohheck.table;

import java.util.Arrays;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import ohheck.fx.Glints;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.table.TableCard.Layer;
import ohheck.ui.CardArt;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* Draws the table's cards back to front. A trump cutting another suit's lead trails gold. */
final class CardDrawing {

	private static final float STREAK_STEP = 0.025f, STREAK_GLOW = 1.4f, STREAK_ALPHA = 0.5f;
	private static final int STREAK_GHOSTS = 5;
	private static final float SHADOW_FROM_LIFT = 0.5f, FRAME_PAD = 7, DIM_GLINT = 0.5f;

	private final Glints glints = new Glints();
	private final TableCard[] tableCards;
	private final TableCard[] drawOrder = new TableCard[Card.COUNT];
	private float now;
	private final Painter paint;

	CardDrawing(Painter paint, TableCard[] tableCards) {
		this.paint = paint;
		this.tableCards = tableCards;
	}

	void draw(Match m, boolean trumpFaceUp, TableCard framed, float time) {
		now = time;
		SpriteBatch batch = paint.batch;
		CardArt art = paint.art;
		float fade = paint.fade();
		int n = sortForDrawing();
		for (int k = 0; k < n; k++) {
			TableCard card = drawOrder[k];
			CardSprite sp = card.sprite;
			if (card.layer == Layer.TRICK && card.cuts && sp.moving(now)) {
				streak(sp);
			}
			CardSprite.Pose p = sp.pose(now);
			if (p.lift > SHADOW_FROM_LIFT && card.layer.castsShadow()) {
				art.sized(p.w, p.h).shadow(p.x, p.y, p.lift);
			}
			if (card == framed) {
				frame(p, fade);
			}
			batch.setColor(card.dim ? Palette.CARD_DIM : Color.WHITE);
			art.sized(p.w, p.h).flip(sp.card, p.x, p.y, p.flip, p.rot);
			batch.setColor(Color.WHITE);
			if (card.layer.glints(trumpFaceUp) && p.flip >= 1 && sp.card.suit() == m.trump()) {
				glints(card, p, fade);
			}
		}
	}

	private int sortForDrawing() {
		int n = 0;
		for (int i = 0; i < Card.COUNT; i++) {
			if (tableCards[i].seen) {
				drawOrder[n++] = tableCards[i];
			}
		}
		Arrays.sort(drawOrder, 0, n, (a, b) -> a.layer != b.layer ? a.layer.compareTo(b.layer) : a.order - b.order);
		return n;
	}

	private void streak(CardSprite sp) {
		paint.lighting(true);
		for (int g = STREAK_GHOSTS; g >= 1; g--) {
			CardSprite.Pose p = sp.pose(now - g * STREAK_STEP);
			float a = STREAK_ALPHA * (1 - g / (float) (STREAK_GHOSTS + 1)), gw = p.w * STREAK_GLOW, gh = p.h * STREAK_GLOW;
			paint.tint(Palette.SPARKLE, a);
			paint.centred(paint.assets.glow, p.x + p.w / 2, p.y + p.h / 2, gw, gh);
		}
		paint.lighting(false);
	}

	private void frame(CardSprite.Pose p, float fade) {
		SpriteBatch batch = paint.batch;
		batch.setColor(1f, 1f, 1f, fade);
		paint.assets.panelTurn.draw(batch, p.x - FRAME_PAD, p.y - FRAME_PAD, p.w / 2 + FRAME_PAD, p.h / 2 + FRAME_PAD, p.w + 2 * FRAME_PAD,
				p.h + 2 * FRAME_PAD, 1f, 1f, p.rot);
		batch.setColor(Color.WHITE);
	}

	private void glints(TableCard card, CardSprite.Pose p, float fade) {
		boolean inHand = card.layer == Layer.HAND;
		float visible = inHand ? card.glintW : p.w;
		glints.on(p.x, p.y, p.w, p.h).turned(p.rot).showing(visible).draw(paint, card.sprite.card, now, glintAlpha(card, fade));
	}

	private float glintAlpha(TableCard card, float fade) {
		if (card.dim) {
			return DIM_GLINT;
		}
		return card.layer == Layer.TRICK ? fade : 1f;
	}
}
