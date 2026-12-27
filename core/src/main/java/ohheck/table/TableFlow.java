package ohheck.table;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.function.Consumer;

import ohheck.players.Bot;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.rules.Rank;
import ohheck.rules.Suit;
import ohheck.rules.TableView;

/* The table's state machine and timing; asks the bots and tells its listeners what happens. */
final class TableFlow {

	interface Listener {
		default void beforeDeal(Match m) {
		}

		default void changed(Match m) {
		}

		default void shuffling() {
		}

		default void played(Match m, int seat, Card c) {
		}

		default void handEnded(Match m) {
		}

		default void gameEnded(Match m) {
		}
	}

	static final float AI_DELAY = 0.8f, HAND_END_SHOW = 2.4f, TRUMP_FLIP_TIME = 0.45f, SORT_TIME = 0.8f, CHOICE_SHOW = 1.7f, CHOICE_HOLD = 0.3f;

	private final DealAnimation deal = new DealAnimation();
	private final DealerPick pick = new DealerPick();
	private final List<Listener> listeners;
	private final Bot[] bots = new Bot[Seating.SEATS];

	private Match match;
	private TableState afterHand = TableState.RESULTS;
	private boolean skipsResults;
	private TableState state = TableState.TURN;
	private float stateTime;
	private float trumpTime;
	private float hitStopLeft;
	static final float HIT_AT = TrickView.PLAY_FLIGHT + 0.03f, HIT_STOP = 0.18f;

	private Thinker thinker = Thinker.AT_ONCE;
	private Future<Move> thinking;

	void thinkWith(Thinker t) {
		thinker = t;
	}

	TableFlow(Listener... listeners) {
		this.listeners = new ArrayList<Listener>(Arrays.asList(listeners));
	}

	private void tell(Consumer<Listener> event) {
		for (Listener l : listeners) {
			event.accept(l);
		}
	}

	void endHandsWith(TableState s) {
		afterHand = s;
	}

	void skipResults(boolean skip) {
		skipsResults = skip;
	}

	void leaveHand() {
		if (skipsResults && afterHand == TableState.RESULTS) {
			moveOn();
		} else {
			enter(afterHand);
		}
	}

	void useBots(Bot[] chosen) {
		System.arraycopy(chosen, 0, bots, 0, bots.length);
	}

	void seat(Seating players, int championId, Random rng) {
		for (int s = 0; s < players.players(); s++) {
			if (s != Seating.YOU) {
				Random seed = new Random(rng.nextLong());
				bots[s] = players.idAt(s) == championId ? players.at(s).championBot(seed) : players.at(s).bot(seed);
			}
		}
	}

	void start(Match m) {
		stopThinking();
		match = m;
		tell(l -> l.changed(m));
		deal.start(m.hand(Seating.YOU).size(), m.dealer(), m.players(), true);
		pick.start(m.dealer(), m.players());
		enter(TableState.PICK_DEALER);
	}

	void resume(Match m) {
		stopThinking();
		match = m;
		trumpTime = TRUMP_FLIP_TIME;
		enter(m.phase() == Match.Phase.HAND_OVER ? TableState.HAND_END : TableState.TURN);
	}

	Match match() {
		return match;
	}

	TableState state() {
		return state;
	}

	float stateTime() {
		return stateTime;
	}

	float trumpTime() {
		return trumpTime;
	}

	boolean beforeCardsDealt() {
		return state.beforeCardsDealt();
	}

	boolean trumpFaceUp() {
		return !beforeCardsDealt() && trumpTime >= TRUMP_FLIP_TIME;
	}

	DealerPick pick() {
		return pick;
	}

	DealAnimation deal() {
		return deal;
	}

	boolean yourTurnToBid() {
		return state == TableState.TURN && match.phase() == Match.Phase.BIDDING && match.currentSeat() == Seating.YOU;
	}

	boolean handSorted() {
		return !beforeCardsDealt() && trumpTime >= TRUMP_FLIP_TIME + SORT_TIME;
	}

	boolean yourTurnToPick() {
		return state == TableState.TURN && match.pickingTrump() && match.currentSeat() == Seating.YOU && trumpFaceUp();
	}

	boolean pickTrump(Suit s) {
		if (!yourTurnToPick()) {
			return false;
		}
		make(new Move.PickTrump(Seating.YOU, s));
		return true;
	}

	boolean lastTrickDecidesYourBid() {
		int stillNeeded = match.bid(Seating.YOU) - tricksBeforeThisTrick();
		return onLastTrick() && match.handSize() > 1 && match.secondHalf() && (stillNeeded == 0 || stillNeeded == 1);
	}

	private boolean onLastTrick() {
		if (state == TableState.TRICK) {
			return match.phase() == Match.Phase.HAND_OVER;
		}
		return state == TableState.TURN && match.phase() == Match.Phase.PLAYING && cardsYouHaveThisTrick() == 1;
	}

	private int cardsYouHaveThisTrick() {
		boolean played = match.currentTrickSeats().contains(Seating.YOU);
		return match.hand(Seating.YOU).size() + (played ? 1 : 0);
	}

	private int tricksBeforeThisTrick() {
		boolean justTaken = state == TableState.TRICK && match.lastTrickWinner() == Seating.YOU;
		return match.tricksWon(Seating.YOU) - (justTaken ? 1 : 0);
	}

	boolean yourTurnToSwap() {
		return state == TableState.TURN && match.swapping() && match.currentSeat() == Seating.YOU && trumpFaceUp();
	}

	boolean swapWidow(Card give, Card take) {
		if (!yourTurnToSwap()) {
			return false;
		}
		make(new Move.SwapWidow(Seating.YOU, give, take));
		return true;
	}

	boolean yourTurnToChoose() {
		return state == TableState.TURN && match.choosing() && match.currentSeat() == Seating.YOU && trumpFaceUp();
	}

	boolean keepOrRefuse(boolean keep) {
		if (!yourTurnToChoose()) {
			return false;
		}
		make(new Move.Choose(Seating.YOU, keep));
		return true;
	}

	Move.Choose yourChoiceShown() {
		List<Move> moves = match.moves();
		boolean shown = state == TableState.TURN && match.currentSeat() != Seating.YOU && !moves.isEmpty();
		return shown && moves.get(moves.size() - 1) instanceof Move.Choose c && c.seat() == Seating.YOU ? c : null;
	}

	boolean hurryChoice() {
		if (yourChoiceShown() == null || stateTime < CHOICE_HOLD) {
			return false;
		}
		stateTime = CHOICE_SHOW;
		return true;
	}

	boolean yourTurnToPlay() {
		return state == TableState.TURN && match.phase() == Match.Phase.PLAYING && match.currentSeat() == Seating.YOU;
	}

	void update(float dt) {
		if (inHitStop()) {
			hitStopLeft -= dt;
		} else {
			stateTime += dt;
		}
		if (!beforeCardsDealt()) {
			trumpTime += dt;
		}
		state.update(this, dt);
	}

	boolean skip() {
		return state.skip(this);
	}

	boolean bid(int b) {
		if (!yourTurnToBid() || !match.isLegalBid(b)) {
			return false;
		}
		make(new Move.Bid(Seating.YOU, b));
		return true;
	}

	boolean play(Card c) {
		if (!yourTurnToPlay() || !match.isLegalPlay(Seating.YOU, c)) {
			return false;
		}
		make(new Move.Play(Seating.YOU, c));
		return true;
	}

	boolean nextHand() {
		if (state != TableState.RESULTS && state != TableState.HALFWAY) {
			return false;
		}
		moveOn();
		return true;
	}

	private void moveOn() {
		if (state != TableState.HALFWAY && match.halfwayNext()) {
			enter(TableState.HALFWAY);
			return;
		}
		match.nextHand();
		tell(l -> l.changed(match));
		if (match.phase() == Match.Phase.GAME_OVER) {
			enter(TableState.GAME_OVER);
		} else {
			startHand();
		}
	}

	void startHand() {
		tell(l -> l.beforeDeal(match));
		if (match.phase() == Match.Phase.GAME_OVER) {
			enter(TableState.GAME_OVER);
			return;
		}
		trumpTime = 0;
		deal.start(match.hand(Seating.YOU).size(), match.dealer(), match.players(), match.handIndex() == 0);
		enter(TableState.SHUFFLE);
	}

	private void stopThinking() {
		if (thinking != null) {
			thinking.cancel(false);
			thinking = null;
		}
	}

	void enter(TableState s) {
		state = s;
		stateTime = 0;
		stopThinking();
		s.entered(this);
	}

	void tellHandEnded() {
		tell(l -> l.handEnded(match));
	}

	void tellGameEnded() {
		tell(l -> l.gameEnded(match));
	}

	void dealing(float dt) {
		if (deal.update(dt)) {
			tell(Listener::shuffling);
		}
		if (deal.isDone()) {
			enter(TableState.TURN);
		} else if (state == TableState.SHUFFLE && !deal.isShuffling()) {
			enter(TableState.DEAL);
		}
	}

	void computerTurn() {
		if (match.currentSeat() == Seating.YOU) {
			return;
		}
		if (thinking == null) {
			thinking = startThinking(match.currentSeat());
		}
		if (stateTime >= (yourChoiceShown() == null ? AI_DELAY : CHOICE_SHOW) && thinking.isDone()) {
			botMove();
		}
	}

	private Future<Move> startThinking(int seat) {
		Bot bot = bots[seat];
		TableView view = match.view(seat);
		return thinker.think(() -> bot.chooseMove(view));
	}

	private void botMove() {
		Move move;
		try {
			move = thinking.get();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return;
		} catch (ExecutionException e) {
			throw new IllegalStateException("A computer player failed to decide", e.getCause());
		}
		thinking = null;
		make(move);
	}

	private void make(Move move) {
		int winner = match.apply(move);
		tell(l -> l.changed(match));
		if (move instanceof Move.Play play) {
			tell(l -> l.played(match, play.seat(), play.card()));
		}
		hitStopLeft = winner != Match.NO_SEAT && trumpBeatAHighCard(match.lastTrick(), match.lastTrick().get(match.lastTrickSeats().indexOf(winner)),
				match.trump()) ? HIT_STOP : 0;
		enter(winner != Match.NO_SEAT ? TableState.TRICK : TableState.TURN);
	}

	boolean inHitStop() {
		return state == TableState.TRICK && hitStopLeft > 0 && stateTime >= HIT_AT;
	}

	static boolean trumpBeatAHighCard(List<Card> trick, Card winner, Suit trump) {
		Suit led = trick.get(0).suit();
		if (trump == null || winner.suit() != trump || led == trump) {
			return false;
		}
		for (Card c : trick) {
			if (c.suit() == led && c.rank().strength() >= Rank.KING.strength()) {
				return true;
			}
		}
		return false;
	}
}
