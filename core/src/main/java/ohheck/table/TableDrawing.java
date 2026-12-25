package ohheck.table;

import java.util.Collections;
import java.util.List;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.platform.Settings;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.ui.Painter;
import ohheck.ui.Pulse;
import ohheck.ui.TapAreas;

/*
 * Draws the counters and the placards, and lays out your hand.
 */
final class TableDrawing {

	private static final float TALLY_X = 22, TALLY_DROP = 12, TRACKER_CLEAR = 14;
	private static final Pulse ALARM = new Pulse(0.5f, 0.5f, 9);
	private static final Tween TURN_PULSE = Tween.over(0.8f, Ease.LINEAR), BID_GILT = Tween.over(0.9f, Ease.OUT),
			BID_STAMP = Tween.over(0.22f, Ease.OUT), BID_FLIP = Tween.over(0.25f, Ease.OUT);
	private static final float STAMP_SIZE = 0.8f, REVEAL_STAGGER = 0.09f;
	private static final float LONG_AGO = -99;

	private final TableScene scene;
	private final TableLayout layout;
	private final PlayerPanel panel;
	private final SeatState state = new SeatState();
	private final Counters counters;
	private final Settings settings;
	private final TricksShown tricks;
	private final ShownBid[] shownBids = { new ShownBid(), new ShownBid(), new ShownBid(), new ShownBid() };

	TableDrawing(TableScene scene, Painter paint, Settings settings, TricksShown tricks) {
		this.tricks = tricks;
		this.settings = settings;
		this.scene = scene;
		this.layout = scene.layout();
		this.panel = new PlayerPanel(paint);
		this.counters = new Counters(paint);
	}

	void tally() {
		Match m = scene.match();
		int done = m.phase() == Match.Phase.GAME_OVER ? m.rules().numberOfHands() : Math.min(m.handIndex(), m.rules().numberOfHands());
		float alarm = m.suddenDeath() ? ALARM.at(scene.time()) : 0;
		counters.at(TALLY_X, layout.h - TALLY_DROP).tally(m.rules().numberOfHands(), done, Counters.pulse(scene.time()), alarm, layout.tally);
	}

	void bidTracker() {
		Match m = scene.match();
		float x0 = TALLY_X - Counters.TALLY_W / 2;
		float avail = layout.panelX(2) - TRACKER_CLEAR - x0;
		counters.at(x0, layout.h - TALLY_DROP - Counters.TALLY_H - Counters.TRACKER_BELOW_TALLY).tracker(avail, m.handSize(),
				m.bidsSeenBy(Seating.YOU), layout.tracker);
	}

	void seat(int seat) {
		TableFlow flow = scene.flow();
		Match m = scene.match();
		boolean turn = litForTurn(flow, m, seat);
		state.reset().named(scene.cast().placardName(seat)).score(scoreShown(flow, m, seat)).turn(turn).dealer(showsDealer(flow, m, seat))
				.bid(m.bidSeenBy(seat, Seating.YOU)).won(tricks.by(seat)).cards(m.handSize()).plain(flow.beforeCardsDealt());
		if (m.rules().countsBags()) {
			state.bags(m.bags(seat));
		}
		appear(seat);
		if (seat == Seating.YOU) {
			yourAccents(flow, m, turn);
			yourTricks(flow, m);
		} else {
			theirTricks(flow, m, seat);
		}
		panel.draw(state, layout.panelX(seat), layout.panelTop(seat), scene.time());
	}

	private static boolean litForTurn(TableFlow flow, Match m, int seat) {
		if (flow.state() == TableState.PICK_DEALER) {
			return flow.pick().litSeat(flow.stateTime()) == seat;
		}
		return flow.state() == TableState.TURN && m.currentSeat() == seat;
	}

	private static boolean showsDealer(TableFlow flow, Match m, int seat) {
		boolean picking = flow.state() == TableState.PICK_DEALER;
		return m.dealer() == seat && (!picking || flow.pick().settled(flow.stateTime()));
	}

	private void yourAccents(TableFlow flow, Match m, boolean turn) {
		boolean scored = m.phase() == Match.Phase.HAND_OVER && flow.state().showsHandResult();
		boolean made = scored && m.madeBid(Seating.YOU);
		float pulse = turn && flow.state() == TableState.TURN ? TURN_PULSE.progress(flow.stateTime()) : 1;
		float gilt = made && flow.state() == TableState.HAND_END ? 1 - BID_GILT.progress(flow.stateTime()) : 0;
		state.accents(pulse < 1 ? (float) Math.sin(Math.PI * pulse) : 0, gilt, scored && !made);
	}

	private void yourTricks(TableFlow flow, Match m) {
		int over = tricks.by(Seating.YOU) - m.bid(Seating.YOU);
		boolean playing = m.phase() == Match.Phase.PLAYING || flow.state() == TableState.TRICK;
		float since = tricks.since(Seating.YOU, scene.time());
		state.landed(since, playing && over == 0, over == 1);
		if (over == 1) {
			state.struck(since - TrickIcons.SLAM.end());
		}
	}

	private void theirTricks(TableFlow flow, Match m, int seat) {
		state.landed(tricks.since(seat, scene.time()), false, false);
		if (flow.state() != TableState.HAND_END) {
			return;
		}
		float since = flow.stateTime() - HandResults.reactsAt(seat);
		if (m.madeBid(seat)) {
			state.shone(since);
		} else {
			state.struck(since);
		}
	}

	void noticeBids() {
		Match m = scene.match();
		for (int seat = 0; seat < m.players(); seat++) {
			notice(m, seat);
		}
	}

	private void notice(Match m, int seat) {
		ShownBid shown = shownBids[seat];
		int bid = m.bidSeenBy(seat, Seating.YOU);
		if (bid != shown.bid) {
			boolean reveal = shown.bid == Match.NO_BID && bid != Match.NO_BID && m.rules().blindBids && seat != Seating.YOU;
			int order = Math.floorMod(seat - m.dealer() - 1, m.players());
			float delay = reveal ? order * REVEAL_STAGGER : 0;
			shown.at = bid == Match.NO_BID ? LONG_AGO : scene.time() + delay;
			shown.revealed = reveal;
			shown.bid = bid;
		}
	}

	private void appear(int seat) {
		ShownBid shown = shownBids[seat];
		float since = scene.time() - shown.at;
		float stamp = shown.revealed ? 0 : STAMP_SIZE * (1 - BID_STAMP.progress(since));
		float flip = shown.revealed ? BID_FLIP.progress(since) : 1;
		state.appear(stamp, flip);
	}

	private void sortLikeYours(List<Card> hand, List<Card> into) {
		into.clear();
		into.addAll(hand);
		if (scene.flow().trumpFaceUp()) {
			Collections.sort(into, settings.handSort().order(scene.match().trump()));
			if (settings.highOnRight()) {
				Collections.reverse(into);
			}
		}
	}

	static boolean scorePending(TableFlow flow) {
		return flow.match().phase() == Match.Phase.HAND_OVER && (flow.state() == TableState.TRICK || flow.state() == TableState.HAND_END);
	}

	static int scoreShown(TableFlow flow, Match m, int seat) {
		if (flow.state() == TableState.RESULTS) {
			return PointsFlight.shown(m.score(seat), m.lastHandPoints(seat), seat, flow.stateTime());
		}
		return m.score(seat) - (scorePending(flow) ? m.lastHandPoints(seat) : 0);
	}

	void layoutHand() {
		Match m = scene.match();
		List<Card> order = scene.layout().handOrder;
		sortLikeYours(m.hand(Seating.YOU), order);
		if (scene.layout().openHands) {
			for (int seat = 1; seat < m.players(); seat++) {
				sortLikeYours(m.hand(seat), scene.layout().fanOrders.get(seat));
			}
		}
		int n = order.size();
		TapAreas.sizeTo(scene.layout().handRects, n);
		if (n == 0) {
			return;
		}
		float cw = TableLayout.handCardW(), ch = TableLayout.handCardH();
		layout.layoutHand(n);
		boolean yourTurn = scene.humanCanPlay();
		for (int i = 0; i < n; i++) {
			float x = layout.handStart + i * layout.handGap;
			boolean lifted = yourTurn && m.isLegalPlay(Seating.YOU, order.get(i));
			float y = TableLayout.HAND_Y + (lifted ? TableLayout.LIFT : 0);
			scene.layout().handRects.get(i).set(x, y, i == n - 1 ? cw : layout.handGap, ch);
		}
	}

	private static final class ShownBid {
		int bid = Match.NO_BID;
		float at = LONG_AGO;
		boolean revealed;
	}
}
