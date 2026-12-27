package ohheck.table;

import java.util.List;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Suit;
import ohheck.table.TableCard.Layer;
import ohheck.ui.Assets;
import ohheck.ui.Painter;

/*
 * Every card on the table: sets each sprite's target from the game each frame, for CardDrawing to draw. Your hand
 * arrives in the order it was dealt and ripples into order once trump turns (or is picked); the card under your
 * finger rises and tilts; and a card you may not play shakes its head. When hands are built by keep or refuse, each card
 * flies from the panel it was chosen on.
 */
final class CardSprites {

	private static final Tween PLAYED = Tween.over(TrickView.PLAY_FLIGHT, Ease.OUT), SETTLE = Tween.over(0.15f, Ease.OUT);
	private static final float PLAY_ARC = 30;
	private static final Tween DEALT = Tween.over(DealAnimation.DEAL_FLIGHT, Ease.OUT),
			TURNING = Tween.over(DealAnimation.FLIP_TIME, Ease.LINEAR);
	private static final float DEAL_LIFT = 30, TRICK_LIFT = 5, COLLECT_ARC = 30, HAND_LIFT = 5, HELD_LIFT = 0;

	private static final Tween REFUSED = Tween.over(0.4f, Ease.LINEAR);
	private static final float HOVER_RISE = 16, HOVER_TILT = -4, REFUSE_SHAKE = 8, REFUSE_WAGGLE = 45;
	private static final float RAKE_STAGGER = 0.03f, RIPPLE_STAGGER = 0.04f, RIPPLE_ARC = 14, RIPPLE_WINDOW = 0.3f;
	private static final Tween COLLECT = Tween.over(TrickView.COLLECT_TIME - (Seating.SEATS - 1) * RAKE_STAGGER, Ease.IN);
	private static final Tween RIPPLE = Tween.over(0.3f, Ease.OUT);
	private static final float LONG_AGO = -99;

	private Suit shownPick;
	private boolean wasSorted;
	private float reorderedAt = LONG_AGO;

	private final TableCard[] tableCards = new TableCard[Card.COUNT];
	private final CardSprite.Pose pose = new CardSprite.Pose(), dealer = new CardSprite.Pose(), chosen = new CardSprite.Pose();
	private TableCard framed;
	private float now;
	private final CardDrawing drawing;

	CardSprites(Painter paint) {
		drawing = new CardDrawing(paint, tableCards);
		for (int i = 0; i < Card.COUNT; i++) {
			tableCards[i] = new TableCard(Card.ofIndex(i));
		}
	}

	private TableCard card(Card c) {
		return tableCards[c.index()];
	}

	void update(TableScene s, float time) {
		now = time;
		for (int i = 0; i < Card.COUNT; i++) {
			tableCards[i].seen = false;
		}
		framed = null;
		TableFlow flow = s.flow();
		Match m = s.match();
		TableLayout layout = s.layout();
		if (flow.state() != TableState.GAME_OVER) {
			if (flow.beforeCardsDealt()) {
				placeDealer(flow, layout);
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
		hideUnseen();
	}

	private void placeDealer(TableFlow flow, TableLayout layout) {
		Vector2 d = layout.dealSpot(flow.deal().dealer());
		float dw = Assets.CARD_W * DealAnimation.DECK_SCALE, dh = Assets.CARD_H * DealAnimation.DECK_SCALE;
		dealer.at(d.x - dw / 2, d.y - dh / 2, dw, dh).turn(0, 0, DEAL_LIFT);
	}

	private void hideUnseen() {
		for (int i = 0; i < Card.COUNT; i++) {
			if (!tableCards[i].seen && tableCards[i].sprite.visible()) {
				tableCards[i].sprite.show(false);
			}
		}
	}

	private void place(TableCard card, Layer layer, int order) {
		card.seen = true;
		card.layer = layer;
		card.order = order;
		card.dim = false;
		if (!card.sprite.visible()) {
			card.sprite.show(true);
		}
	}

	private float dealt(TableFlow flow, int seat, int j, TableCard card, CardSprite.Pose rest) {
		CardSprite sp = card.sprite;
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
		place(card, since < DealAnimation.DEAL_FLIGHT ? Layer.DEALING : restingLayer(seat), j);
		return since;
	}

	private void fan(TableFlow flow, Match m, TableLayout layout, int seat) {
		List<Card> hand = layout.openHands ? layout.fanOrders.get(seat) : m.hand(seat);
		int total = hand.size();
		float y = layout.fanOrigin(seat).y;
		for (int i = 0; i < total; i++) {
			TableCard card = card(hand.get(i));
			pose.at(layout.fanCardX(seat, i, total), y, layout.fanW(), layout.fanH()).turn(0, layout.openHands ? 1 : 0, 0);
			if (flow.beforeCardsDealt()) {
				dealt(flow, seat, i, card, pose);
			} else {
				arrive(card, m, layout, false);
				place(card, Layer.FAN, i);
				card.sprite.moveTo(pose, SETTLE, 0, now, 0);
			}
		}
	}

	private void hand(TableScene s, TableFlow flow, Match m, TableLayout layout) {
		List<Card> order = layout.handOrder;
		noticeReorder(m, flow.trumpFaceUp());
		boolean rippling = now - reorderedAt < RIPPLE_WINDOW;
		boolean myTurn = s.humanCanPlay();
		TableInput input = s.input();
		for (int i = 0; i < order.size(); i++) {
			Card c = order.get(i);
			TableCard card = card(c);
			if (input.dragging() && c == input.pressed()) {
				holdUnderFinger(card, input);
				continue;
			}
			boolean canPlay = myTurn && s.playable(c);
			restingPose(layout, i, c, canPlay, input);
			if (flow.beforeCardsDealt()) {
				pose.flip = 0;
				pose.lift = HAND_LIFT;
				if (dealt(flow, Seating.YOU, i, card, pose) < 0) {
					continue;
				}
			} else {
				arrive(card, m, layout, flow.yourChoiceShown() != null && flow.yourChoiceShown().keep());
				place(card, Layer.HAND, i);
				settle(card.sprite, i, refusing(c, input), rippling);
			}
			card.dim = myTurn && !canPlay;
			card.glintW = i == order.size() - 1 ? TableLayout.handCardW() : layout.handGap;
		}
	}

	private void arrive(TableCard card, Match m, TableLayout layout, boolean faceUp) {
		Rectangle from = faceUp ? layout.offered : layout.hidden;
		if (m.rules().keepOrRefuse && from.width > 0 && !card.sprite.visible()) {
			card.sprite.snap(chosen.at(from.x, from.y, from.width, from.height).turn(0, faceUp ? 1 : 0, HAND_LIFT));
			card.sprite.moveTo(pose, DEALT, 0, now, 0);
		}
	}

	private void noticeReorder(Match m, boolean sorted) {
		if (m.pickedTrump() != shownPick || sorted && !wasSorted) {
			shownPick = m.pickedTrump();
			reorderedAt = now;
		}
		wasSorted = sorted;
	}

	private void holdUnderFinger(TableCard card, TableInput input) {
		float cw = TableLayout.handCardW(), ch = TableLayout.handCardH();
		place(card, Layer.HELD, 0);
		card.sprite.snap(pose.at(input.dragX() - cw / 2, input.dragY() - ch / 2, cw, ch).turn(0, 1, HELD_LIFT));
		card.glintW = cw;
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
			TableCard card = card(c);
			Vector2 slot = layout.trickSlot(seat);
			place(card, Layer.TRICK, i);
			card.cuts = i > 0 && c.suit() == m.trump() && cards.get(0).suit() != m.trump();
			card.sprite.moveTo(pose.at(slot.x, slot.y, Assets.CARD_W, Assets.CARD_H).turn(TrickView.tilt(c, seat, m.handIndex()), 1, TRICK_LIFT), PLAYED, PLAY_ARC, now, 0);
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
					framed = card(cards.get(i));
				}
			}
			return;
		}
		Rectangle icon = layout.trickIcon(winner, m.tricksWon(winner) - 1, m);
		pose.at(icon.x, icon.y, icon.width, icon.height).turn(0, 1, TRICK_LIFT);
		for (int i = 0; i < cards.size(); i++) {
			TableCard card = card(cards.get(i));
			place(card, Layer.TRICK, i);
			card.sprite.moveTo(pose, COLLECT, COLLECT_ARC, now, elapsed - gatherFrom - i * RAKE_STAGGER);
		}
	}

	boolean moving(float time) {
		for (int i = 0; i < Card.COUNT; i++) {
			if (tableCards[i].seen && tableCards[i].sprite.moving(time)) {
				return true;
			}
		}
		return false;
	}

	private static Layer restingLayer(int seat) {
		return seat == Seating.YOU ? Layer.HAND : Layer.FAN;
	}

	void draw(Match m, boolean trumpFaceUp, float time) {
		drawing.draw(m, trumpFaceUp, framed, time);
	}
}
