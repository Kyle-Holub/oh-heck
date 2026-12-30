package ohheck.table;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.parley.Parley;
import ohheck.parley.Trick;
import ohheck.rules.Card;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * Every card of a parley, each gliding to wherever it now belongs: the house's row, your hand in order of suit, his
 * face down, the three in a trick, and the one you are offered. A card fades back when it can't be used, and is
 * rimmed in gold when it is picked, could be played, or won.
 */
final class ParleyCards {

	static final float W = 112, H = 150, STEP = 124, SMALL_W = 88, SMALL_H = 118;
	static final float HOUSE_X = 240, HOUSE_Y = 288, HAND_MIDDLE = 482, HAND_Y = 8, TRICK_Y = 200, TRICK_X = 748, TRICK_STEP = 95;
	private static final float HIS_X = 12, HIS_Y = 250, HIS_W = 58, HIS_H = 78, HIS_STEP = 30, OFF_X = 1100, DECK_Y = 300;
	private static final Tween GLIDE = Tween.over(0.28f, Ease.OUT), GONE = Tween.over(ParleyTable.SWEEP, Ease.IN);
	private static final float RAISED = 7, DEAL_STAGGER = 0.07f, SWEPT = 0.25f;
	private static final int HIS_PLACE = 0, HOUSE_PLACE = 1, YOUR_PLACE = 2;

	private enum Look {
		PLAIN, DIM, CAN, LIT
	}

	private final class Placed {
		final CardSprite sprite;
		Look look = Look.PLAIN;
		boolean seen;

		Placed(Card c) {
			sprite = new CardSprite(c);
		}
	}

	private final Painter paint;
	private final SpriteBatch batch;
	private final ParleyTable table;
	private final Placed[] all = new Placed[Card.COUNT];
	private final List<Placed> order = new ArrayList<Placed>();
	private final CardSprite.Pose pose = new CardSprite.Pose(), start = new CardSprite.Pose();
	private final Rectangle edge = new Rectangle();
	private final List<Integer> hand = new ArrayList<Integer>();

	ParleyCards(Painter paint, ParleyTable table) {
		this.paint = paint;
		this.batch = paint.batch;
		this.table = table;
		for (int i = 0; i < all.length; i++) {
			all[i] = new Placed(Card.ofIndex(i));
		}
	}

	void arrange(Rectangle keep, Rectangle hidden) {
		order.clear();
		for (Placed p : all) {
			p.seen = false;
		}
		if (table.mode != ParleyTable.Mode.VERSUS) {
			if (table.drawn.isEmpty()) {
				house();
				his();
				yours(hidden);
				offer(keep);
				trick();
			} else {
				drawn();
			}
		}
		for (Placed p : all) {
			p.sprite.show(p.seen);
		}
	}

	private Placed place(Card c, CardSprite.Pose from, Tween how, float startedAgo, Look look) {
		Placed p = all[c.index()];
		if (!p.sprite.visible()) {
			p.sprite.show(true);
			p.sprite.snap(from);
		}
		p.sprite.moveTo(pose, how, 0, table.time, startedAgo);
		p.look = look;
		p.seen = true;
		order.add(p);
		return p;
	}

	private CardSprite.Pose deck() {
		return start.at(OFF_X, DECK_Y, W, H).turn(0, 0, 0);
	}

	private void house() {
		Parley p = table.parley;
		for (int j = 0; j < Parley.HAND; j++) {
			if (p.houseHas(j)) {
				boolean picked = table.pickedHouse == j;
				pose.at(HOUSE_X + j * STEP, HOUSE_Y + (picked ? RAISED : 0), W, H).turn(0, 1, picked ? RAISED : 0);
				place(p.houseCard(j), deck(), GLIDE, -j * DEAL_STAGGER, houseLook(j));
			}
		}
	}

	private Look houseLook(int j) {
		Parley p = table.parley;
		if (p.phase() == Parley.Phase.ROUND_OVER || table.pickedHouse == j) {
			return Look.LIT;
		}
		if (table.pickedCard < 0) {
			return Look.PLAIN;
		}
		return p.canPlay(Parley.YOU, table.pickedCard, j) ? Look.CAN : Look.DIM;
	}

	private void his() {
		Parley p = table.parley;
		int shown = 0;
		for (int i = 0; i < Parley.HAND; i++) {
			if (p.holding(Parley.HIM, i)) {
				pose.at(HIS_X + shown++ * HIS_STEP, HIS_Y, HIS_W, HIS_H).turn(0, 0, 0);
				place(p.inHand(Parley.HIM, i), deck(), GLIDE, 0, p.phase() == Parley.Phase.ROUND_OVER ? Look.LIT : Look.PLAIN);
			}
		}
	}

	List<Integer> hand() {
		hand.clear();
		for (int i = 0; i < Parley.HAND; i++) {
			if (table.parley.holding(Parley.YOU, i)) {
				hand.add(i);
			}
		}
		hand.sort((a, b) -> table.parley.inHand(Parley.YOU, a).index() - table.parley.inHand(Parley.YOU, b).index());
		return hand;
	}

	static float handX(int place, int cards) {
		return HAND_MIDDLE - (cards * STEP - (STEP - W)) / 2 + place * STEP;
	}

	private void yours(Rectangle hidden) {
		Parley p = table.parley;
		List<Integer> held = hand();
		int cards = p.phase() == Parley.Phase.BUILDING ? Parley.HAND : held.size();
		for (int q = 0; q < held.size(); q++) {
			int i = held.get(q);
			boolean picked = table.pickedCard == i;
			Card c = p.inHand(Parley.YOU, i);
			if (c == table.taken && table.tookHidden) {
				start.at(hidden.x, hidden.y, SMALL_W, SMALL_H).turn(0, 0, 0);
			} else {
				deck();
			}
			pose.at(handX(q, cards), HAND_Y + (picked ? RAISED : 0), W, H).turn(0, 1, picked ? RAISED : 0);
			place(c, start, GLIDE, 0, yourLook(i));
		}
	}

	private Look yourLook(int i) {
		Parley p = table.parley;
		if (p.phase() == Parley.Phase.ROUND_OVER || table.pickedCard == i) {
			return Look.LIT;
		}
		int houseCard = p.phase() == Parley.Phase.ANSWERING ? p.foughtOver() : table.pickedHouse;
		if (!table.yourPlay() || houseCard < 0) {
			return Look.PLAIN;
		}
		return p.canPlay(Parley.YOU, i, houseCard) ? Look.CAN : Look.DIM;
	}

	boolean offering() {
		Parley p = table.parley;
		return p.phase() == Parley.Phase.BUILDING && p.builder() == Parley.YOU && table.drawn.isEmpty();
	}

	private void offer(Rectangle keep) {
		if (offering()) {
			pose.at(keep.x, keep.y, SMALL_W, SMALL_H).turn(0, 1, 0);
			place(table.parley.offered(), start.set(pose).turn(0, 0, 0), GLIDE, 0, Look.PLAIN);
		}
	}

	private static int seatAt(int where) {
		return switch (where) {
		case HIS_PLACE -> Parley.HIM;
		case YOUR_PLACE -> Parley.YOU;
		default -> Parley.NOBODY;
		};
	}

	private static Look result(boolean won) {
		return won ? Look.LIT : Look.DIM;
	}

	private void inTrick(Card c, int where, int taker) {
		Look look = table.shown == null ? Look.PLAIN : result(taker == seatAt(where));
		if (table.shown != null && table.shownFor >= ParleyTable.SHOW) {
			sweptTo(taker);
			place(c, pose, GONE, table.shownFor - ParleyTable.SHOW, look);
		} else {
			pose.at(TRICK_X + where * TRICK_STEP, TRICK_Y, SMALL_W, SMALL_H).turn(0, 1, 0);
			place(c, deck(), GLIDE, 0, look);
		}
	}

	private void sweptTo(int taker) {
		boolean theHouse = taker == Parley.NOBODY;
		float y = taker == Parley.HIM ? 430 : 46;
		pose.at(theHouse ? HAND_MIDDLE : 90, theHouse ? HOUSE_Y + H / 2 : y, SMALL_W * SWEPT, SMALL_H * SWEPT).turn(0, 1, 0);
	}

	private void trick() {
		Parley p = table.parley;
		Trick t = table.shown;
		if (t != null) {
			inTrick(t.house(), HOUSE_PLACE, t.taker());
			inTrick(t.his(), HIS_PLACE, t.taker());
			inTrick(t.yours(), YOUR_PLACE, t.taker());
		} else if (p.phase() == Parley.Phase.ANSWERING) {
			int leader = 1 - p.turn();
			inTrick(p.houseCard(p.foughtOver()), HOUSE_PLACE, Parley.NOBODY);
			inTrick(p.inHand(leader, p.led()), leader == Parley.HIM ? HIS_PLACE : YOUR_PLACE, Parley.NOBODY);
		}
	}

	boolean drawSettled() {
		return table.drawnFor >= 3 * ParleyTable.DRAW_EACH + GLIDE.end() / 2;
	}

	private void drawn() {
		int[] places = { HOUSE_PLACE, YOUR_PLACE, HIS_PLACE };
		int[] winners = { Parley.NOBODY, Parley.YOU, Parley.HIM };
		int[] comes = { 0, 2, 1 };
		boolean decided = drawSettled() && table.parley.phase() == Parley.Phase.OVER;
		for (int i = 0; i < places.length; i++) {
			float since = table.drawnFor - comes[i] * ParleyTable.DRAW_EACH;
			if (since < 0) {
				continue;
			}
			Look look = Look.PLAIN;
			if (decided) {
				look = result(table.parley.winner() == winners[i]);
			}
			pose.at(TRICK_X + places[i] * TRICK_STEP, TRICK_Y, SMALL_W, SMALL_H).turn(0, 1, 0);
			place(table.drawn.get(i), deck(), GLIDE, 0, look);
		}
	}

	void draw() {
		for (Placed p : order) {
			CardSprite.Pose at = p.sprite.pose(table.time);
			paint.art.sized(at.w, at.h).shadow(at.x, at.y, 3 + at.lift);
			float shade = p.look == Look.DIM ? 0.45f : 1;
			batch.setColor(shade, shade, shade, 1);
			paint.art.sized(at.w, at.h).flip(p.sprite.card, at.x, at.y, at.flip);
			batch.setColor(Color.WHITE);
			if (p.look == Look.CAN || p.look == Look.LIT) {
				rim(at, p.look == Look.LIT);
			}
		}
	}

	private void rim(CardSprite.Pose at, boolean bright) {
		if (bright) {
			paint.glowAt(at.x + at.w / 2, at.y + at.h / 2, at.w * 1.7f, at.h * 1.5f, paint.faded(Palette.EMBER, 0.55f));
		}
		paint.highlight(edge.set(at.x, at.y, at.w, at.h), bright ? 1 : 0.6f);
	}
}
