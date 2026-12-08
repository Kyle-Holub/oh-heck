package ohheck.table;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.fx.Glints;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Suit;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * Every card on the table: sets each sprite's target from the game each frame, then draws them
 * back to front. A trump cutting another suit's lead trails gold; your hand arrives in the order it was dealt
 * and ripples into order once trump turns (or is picked); the card under your finger rises and tilts; and a
 * card you may not play shakes its head.
 */
final class CardSprites {

	private static final Tween PLAYED = Tween.over(TrickView.PLAY_FLIGHT, Ease.OUT), SETTLE = Tween.over(0.15f, Ease.OUT);
	private static final float PLAY_ARC = 30;
	private static final Tween DEALT = Tween.over(DealAnimation.DEAL_FLIGHT, Ease.OUT),
			TURNING = Tween.over(DealAnimation.FLIP_TIME, Ease.LINEAR);
	private static final Tween COLLECT = Tween.over(TrickView.COLLECT_TIME, Ease.IN);
	private static final float DEAL_LIFT = 30, TRICK_LIFT = 5, COLLECT_LIFT = 23, HAND_LIFT = 5, HELD_LIFT = 0;

	private static final Tween REFUSED = Tween.over(0.4f, Ease.LINEAR);
	private static final float HOVER_RISE = 16, HOVER_TILT = -4, REFUSE_SHAKE = 8, REFUSE_WAGGLE = 45,
			STREAK_STEP = 0.025f, STREAK_GLOW = 1.4f;
	private static final int STREAK_GHOSTS = 5;
	private static final float SHADOW_FROM_LIFT = 0.5f, FRAME_PAD = 7, DIM_GLINT = 0.5f;
	private static final float RAKE_STAGGER = 0.03f, RIPPLE_STAGGER = 0.04f, RIPPLE_ARC = 14, RIPPLE_WINDOW = 0.3f;
	private static final Tween RIPPLE = Tween.over(0.3f, Ease.OUT);
	private final Glints glints = new Glints();
	private Suit shownPick;
	private boolean wasSorted;
	private float reorderedAt = -99;

	private final CardSprite[] sprites = new CardSprite[Card.COUNT];
	private final Layer[] layer = new Layer[Card.COUNT];
	private final int[] order = new int[Card.COUNT];
	private final float[] glintW = new float[Card.COUNT];
	private final boolean[] seen = new boolean[Card.COUNT], dim = new boolean[Card.COUNT], cuts = new boolean[Card.COUNT];
	private final CardSprite[] drawOrder = new CardSprite[Card.COUNT];
	private final CardSprite.Pose pose = new CardSprite.Pose(), dealer = new CardSprite.Pose();
	private int framed = -1;
	private float now;
	private final Painter paint;

	CardSprites(Painter paint) {
		this.paint = paint;
		for (int i = 0; i < Card.COUNT; i++) {
			sprites[i] = new CardSprite(Card.ofIndex(i));
		}
	}

	private CardSprite sprite(Card c) {
		return sprites[c.index()];
	}

	void update(TableScene s, float time) {
		now = time;
		Arrays.fill(seen, false);
		framed = -1;
		TableFlow flow = s.flow();
		Match m = s.match();
		TableLayout layout = s.layout();
		if (flow.state() != TableState.GAME_OVER) {
			if (flow.beforeCardsDealt()) {
				Vector2 d = layout.dealSpot(flow.deal().dealer());
				float dw = Assets.CARD_W * DealAnimation.DECK_SCALE, dh = Assets.CARD_H * DealAnimation.DECK_SCALE;
				dealer.at(d.x - dw / 2, d.y - dh / 2, dw, dh).turn(0, 0, DEAL_LIFT);
			}
			for (int seat = 1; seat < m.players(); seat++) {
				fan(flow, m, layout, seat);
			}
			hand(s, flow, m, layout);
			if (flow.state() == TableState.TRICK) {
				gathering(m, layout, flow.stateTime());
			} else {
				trick(m.currentTrick(), m.currentTrickSeats(), m, layout);
			}
		}
		for (int i = 0; i < Card.COUNT; i++) {
			if (!seen[i] && sprites[i].visible()) {
				sprites[i].show(false);
			}
		}
	}

	private void place(CardSprite sp, Layer layer, int order) {
		int i = sp.card.index();
		seen[i] = true;
		this.layer[i] = layer;
		this.order[i] = order;
		dim[i] = false;
		if (!sp.visible()) {
			sp.show(true);
		}
	}

	private float dealt(TableFlow flow, int seat, int j, CardSprite sp, CardSprite.Pose rest) {
		float since = flow.deal().dealTime() - flow.deal().startOf(seat, j);
		if (flow.deal().isShuffling() || since < 0) {
			return -1;
		}
		if (!sp.visible()) {
			sp.snap(dealer);
		}
		if (seat == Seating.YOU && since >= DealAnimation.DEAL_FLIGHT) {
			rest.flip = 1;
			sp.moveTo(rest, TURNING, 0, now, since - DealAnimation.DEAL_FLIGHT);
		} else {
			sp.moveTo(rest, DEALT, 0, now, since);
		}
		place(sp, since < DealAnimation.DEAL_FLIGHT ? Layer.DEALING : restingLayer(seat), j);
		return since;
	}

	private void fan(TableFlow flow, Match m, TableLayout layout, int seat) {
		List<Card> hand = layout.openHands ? layout.fanOrders.get(seat) : m.hand(seat);
		int total = hand.size();
		float y = layout.fanOrigin(seat).y;
		for (int i = 0; i < total; i++) {
			CardSprite sp = sprite(hand.get(i));
			pose.at(layout.fanCardX(seat, i, total), y, layout.fanW(), layout.fanH()).turn(0, layout.openHands ? 1 : 0, 0);
			if (flow.beforeCardsDealt()) {
				dealt(flow, seat, i, sp, pose);
			} else {
				place(sp, Layer.FAN, i);
				sp.moveTo(pose, SETTLE, 0, now, 0);
			}
		}
	}

	private void hand(TableScene s, TableFlow flow, Match m, TableLayout layout) {
		List<Card> order = layout.handOrder;
		noticeReorder(m, flow.trumpFaceUp());
		boolean rippling = now - reorderedAt < RIPPLE_WINDOW;
		boolean myTurn = s.humanCanPlay();
		List<Card> legal = myTurn ? m.legalPlays(Seating.YOU) : Collections.<Card>emptyList();
		TableInput input = s.input();
		for (int i = 0; i < order.size(); i++) {
			Card c = order.get(i);
			CardSprite sp = sprite(c);
			if (input.dragging() && c == input.pressed()) {
				holdUnderFinger(sp, input);
				continue;
			}
			boolean canPlay = legal.contains(c) && s.playable(c);
			restingPose(layout, i, c, canPlay, input);
			if (flow.beforeCardsDealt()) {
				pose.flip = 0;
				pose.lift = HAND_LIFT;
				if (dealt(flow, Seating.YOU, i, sp, pose) < 0) {
					continue;
				}
			} else {
				place(sp, Layer.HAND, i);
				settle(sp, i, refusing(c, input), rippling);
			}
			dim[c.index()] = myTurn && !canPlay;
			glintW[c.index()] = i == order.size() - 1 ? TableLayout.handCardW() : layout.handGap;
		}
	}

	private void noticeReorder(Match m, boolean sorted) {
		if (m.pickedTrump() != shownPick || sorted && !wasSorted) {
			shownPick = m.pickedTrump();
			reorderedAt = now;
		}
		wasSorted = sorted;
	}

	private void holdUnderFinger(CardSprite sp, TableInput input) {
		float cw = TableLayout.handCardW(), ch = TableLayout.handCardH();
		place(sp, Layer.HELD, 0);
		sp.snap(pose.at(input.dragX() - cw / 2, input.dragY() - ch / 2, cw, ch).turn(0, 1, HELD_LIFT));
		glintW[sp.card.index()] = cw;
	}

	private void restingPose(TableLayout layout, int i, Card c, boolean canPlay, TableInput input) {
		boolean hovered = c == input.hovered();
		float x = layout.handStart + i * layout.handGap;
		float y = TableLayout.HAND_Y + (canPlay ? TableLayout.LIFT : 0) + (hovered ? HOVER_RISE : 0);
		x += refusalShake(c, input);
		pose.at(x, y, TableLayout.handCardW(), TableLayout.handCardH()).turn(hovered ? HOVER_TILT : 0, 1, y - TableLayout.HAND_Y + HAND_LIFT);
	}

	private static boolean refusing(Card c, TableInput input) {
		return c == input.refused() && REFUSED.progress(input.refusedFor()) < 1;
	}

	private static float refusalShake(Card c, TableInput input) {
		if (!refusing(c, input)) {
			return 0;
		}
		return (float) Math.sin(input.refusedFor() * REFUSE_WAGGLE) * REFUSE_SHAKE * (1 - REFUSED.progress(input.refusedFor()));
	}

	private void settle(CardSprite sp, int i, boolean refusing, boolean rippling) {
		if (refusing) {
			sp.snap(pose);
		} else if (rippling) {
			sp.moveTo(pose, RIPPLE, RIPPLE_ARC, now, -i * RIPPLE_STAGGER);
		} else {
			sp.moveTo(pose, SETTLE, 0, now, 0);
		}
	}

	private void trick(List<Card> cards, List<Integer> seats, Match m, TableLayout layout) {
		for (int i = 0; i < cards.size(); i++) {
			Card c = cards.get(i);
			int seat = seats.get(i);
			CardSprite sp = sprite(c);
			Vector2 slot = layout.trickSlot(seat);
			place(sp, Layer.TRICK, i);
			cuts[c.index()] = i > 0 && c.suit() == m.trump() && cards.get(0).suit() != m.trump();
			sp.moveTo(pose.at(slot.x, slot.y, Assets.CARD_W, Assets.CARD_H).turn(TrickView.tilt(c, seat, m.handIndex()), 1, TRICK_LIFT), PLAYED, PLAY_ARC, now, 0);
		}
	}

	private void gathering(Match m, TableLayout layout, float elapsed) {
		if (elapsed >= TrickView.TRICK_PAUSE) {
			return;
		}
		float gatherFrom = TrickView.TRICK_PAUSE - TrickView.COLLECT_TIME;
		List<Card> cards = m.lastTrick();
		int winner = m.lastTrickWinner();
		if (elapsed < gatherFrom) {
			trick(cards, m.lastTrickSeats(), m, layout);
			for (int i = 0; i < cards.size(); i++) {
				if (m.lastTrickSeats().get(i) == winner) {
					framed = cards.get(i).index();
				}
			}
			return;
		}
		Vector2 sink = layout.seatAnchor(winner);
		float cw = Assets.CARD_W, ch = Assets.CARD_H;
		pose.at(sink.x - cw / 4, sink.y - ch / 4, cw / 2, ch / 2).turn(0, 1, COLLECT_LIFT);
		for (int i = 0; i < cards.size(); i++) {
			CardSprite sp = sprite(cards.get(i));
			place(sp, Layer.TRICK, i);
			sp.moveTo(pose, COLLECT, 0, now, elapsed - gatherFrom - i * RAKE_STAGGER);
		}
	}

	private void streak(CardSprite sp) {
		SpriteBatch batch = paint.batch;
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		for (int g = STREAK_GHOSTS; g >= 1; g--) {
			CardSprite.Pose p = sp.pose(now - g * STREAK_STEP);
			float a = 0.5f * (1 - g / (float) (STREAK_GHOSTS + 1)), gw = p.w * STREAK_GLOW, gh = p.h * STREAK_GLOW;
			batch.setColor(Palette.SPARKLE.r, Palette.SPARKLE.g, Palette.SPARKLE.b, a);
			batch.draw(paint.assets.glow, p.x + p.w / 2 - gw / 2, p.y + p.h / 2 - gh / 2, gw, gh);
		}
		batch.setColor(Color.WHITE);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	boolean moving(float time) {
		for (int i = 0; i < Card.COUNT; i++) {
			if (seen[i] && sprites[i].moving(time)) {
				return true;
			}
		}
		return false;
	}

	private static Layer restingLayer(int seat) {
		return seat == Seating.YOU ? Layer.HAND : Layer.FAN;
	}

	void draw(Match m, boolean trumpFaceUp, float time) {
		now = time;
		SpriteBatch batch = paint.batch;
		CardArt art = paint.art;
		float fade = paint.fade();
		int n = sortForDrawing();
		for (int k = 0; k < n; k++) {
			CardSprite sp = drawOrder[k];
			int i = sp.card.index();
			if (layer[i] == Layer.TRICK && cuts[i] && sp.moving(now)) {
				streak(sp);
			}
			CardSprite.Pose p = sp.pose(now);
			if (p.lift > SHADOW_FROM_LIFT && layer[i].castsShadow()) {
				art.sized(p.w, p.h).shadow(p.x, p.y, p.lift);
			}
			if (i == framed) {
				frame(p, fade);
			}
			batch.setColor(dim[i] ? Palette.CARD_DIM : Color.WHITE);
			art.sized(p.w, p.h).flip(sp.card, p.x, p.y, p.flip, p.rot);
			batch.setColor(Color.WHITE);
			if (layer[i].glints(trumpFaceUp) && p.flip >= 1 && sp.card.suit() == m.trump()) {
				glints(sp, p, fade);
			}
		}
	}

	private int sortForDrawing() {
		int n = 0;
		for (int i = 0; i < Card.COUNT; i++) {
			if (seen[i]) {
				drawOrder[n++] = sprites[i];
			}
		}
		Arrays.sort(drawOrder, 0, n, (a, b) -> {
			int ia = a.card.index(), ib = b.card.index();
			return layer[ia] != layer[ib] ? layer[ia].compareTo(layer[ib]) : order[ia] - order[ib];
		});
		return n;
	}

	private void frame(CardSprite.Pose p, float fade) {
		SpriteBatch batch = paint.batch;
		batch.setColor(1f, 1f, 1f, fade);
		paint.assets.panelTurn.draw(batch, p.x - FRAME_PAD, p.y - FRAME_PAD, p.w / 2 + FRAME_PAD, p.h / 2 + FRAME_PAD, p.w + 2 * FRAME_PAD,
				p.h + 2 * FRAME_PAD, 1f, 1f, p.rot);
		batch.setColor(Color.WHITE);
	}

	private void glints(CardSprite sp, CardSprite.Pose p, float fade) {
		int i = sp.card.index();
		boolean inHand = layer[i] == Layer.HAND;
		float visible = inHand ? glintW[i] : p.w;
		glints.on(p.x, p.y, p.w, p.h).turned(p.rot).showing(visible).draw(paint, sp.card, now, glintAlpha(i, fade));
	}

	private float glintAlpha(int i, float fade) {
		if (dim[i]) {
			return DIM_GLINT;
		}
		return layer[i] == Layer.TRICK ? fade : 1f;
	}

	private enum Layer {
		FAN, HAND, TRICK, DEALING, HELD;

		boolean castsShadow() {
			return this != FAN;
		}

		boolean glints(boolean trumpFaceUp) {
			return this == HAND ? trumpFaceUp : this == TRICK || this == HELD;
		}
	}
}
