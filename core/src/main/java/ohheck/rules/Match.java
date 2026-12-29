package ohheck.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;

/*
 * One game from the first deal to the final scores. Seats run clockwise from 0; the deal moves
 * one seat each hand; the player after the dealer leads, and the dealer bids last. Each hand is dealt
 * from a shuffled deck, or from a fixed list of deals for a scripted game such as the practice round.
 * A hand may give one seat, its chooser, something to do before the bidding: when the dealer picks trump, the dealer
 * names the trump suit (PICKING_TRUMP), which overrides the turned card; with the widow, whoever made the highest bid
 * last hand (or the dealer, when the dealer also picks trump) sees two face-down cards set aside and may swap one of
 * theirs for one of them (SWAPPING). The widow is dealt only when the deck has two cards to spare. With keep or refuse, hands
 * start empty and the seats take turns from the one after the dealer (CHOOSING): each keeps the first card of the stock or
 * takes the one under it, and sees the one passed up. When a bid scores
 * itself plus one, a tie for first after the last hand plays on in one-card sudden-death hands until it breaks. The clock
 * counts the seconds played, until the game is over.
 */
public final class Match {

	public enum Phase {
		PICKING_TRUMP,
		SWAPPING,
		CHOOSING,
		BIDDING,
		PLAYING,
		HAND_OVER,
		GAME_OVER
	}

	public static final int NO_BID = -1, NO_SEAT = -1, PAID = 3;
	private static final int WIDOW_CARDS = 2;

	private final RuleSet rules;
	private final Random rng;
	private List<Deal> script;

	final int players;
	final Seat[] seats;
	final List<ScoredHand> scoredHands = new ArrayList<ScoredHand>();
	private final List<Move> moves = new ArrayList<Move>();
	float clock;

	Phase phase;
	int handIndex, dealer, current;
	Card trumpCard;
	Suit pickedTrump;
	final List<Card> widow = new ArrayList<Card>(), stock = new ArrayList<Card>();

	final Trick trick;
	List<Card> lastTrick = Collections.emptyList();
	List<Integer> lastTrickSeats = Collections.emptyList();
	int lastTrickWinner = NO_SEAT;
	final List<Card> history = new ArrayList<Card>();
	final List<Integer> historySeats = new ArrayList<Integer>();

	public static Match random(int players, Random rng, RuleSet rules) {
		return new Match(players, rng, rng.nextInt(players), rules);
	}

	public Match(int players, Random rng, int firstDealer, RuleSet rules) {
		this(players, rng, rules);
		this.dealer = firstDealer;
		startHand();
	}

	public static Match scripted(RuleSet rules, int firstDealer, List<Deal> deals) {
		if (deals.size() != rules.numberOfHands()) {
			throw new IllegalArgumentException("A deal is needed for each of the " + rules.numberOfHands() + " hands");
		}
		Match m = new Match(deals.get(0).hands().size(), new Random(0), rules);
		m.script = deals;
		m.dealer = firstDealer;
		m.startHand();
		return m;
	}

	Match(int players, Random rng, RuleSet rules) {
		if (players < 2 || rules.cardsNeeded(players) > rules.deckSize()) {
			throw new IllegalArgumentException("Unsupported number of players: " + players);
		}
		this.players = players;
		this.rng = rng;
		this.rules = rules;
		this.trick = new Trick(players, rules);
		this.seats = new Seat[players];
		for (int i = 0; i < players; i++) {
			seats[i] = new Seat();
		}
	}

	private void startHand() {
		int chooser = chooser();
		if (script == null) {
			dealFrom(Deck.shuffled(rng, rules), chooser);
		} else {
			dealFrom(script.get(handIndex));
		}
		pickedTrump = null;
		trick.clear();
		history.clear();
		historySeats.clear();
		current = chooser;
		if (rules.pickTrump) {
			phase = Phase.PICKING_TRUMP;
		} else if (!widow.isEmpty()) {
			phase = Phase.SWAPPING;
		} else {
			readyToBid();
		}
	}

	private int chooser() {
		if (rules.pickTrump) {
			return dealer;
		}
		if (!rules.widow || scoredHands.isEmpty()) {
			return NO_SEAT;
		}
		return scoredHands.get(scoredHands.size() - 1).highestMadeBid(dealer);
	}

	private void dealFrom(Deck deck, int chooser) {
		for (int place = 1; place <= players; place++) {
			seats[(dealer + place) % players].deal(deck.deal(rules.keepOrRefuse ? 0 : handSize()));
		}
		trumpCard = deck.size() > 0 ? deck.deal() : null;
		stock.clear();
		if (rules.keepOrRefuse) {
			stock.addAll(deck.deal(RuleSet.CHOICE_CARDS * players * handSize()));
		}
		widow.clear();
		if (rules.widow && chooser != NO_SEAT && deck.size() >= WIDOW_CARDS) {
			widow.addAll(deck.deal(WIDOW_CARDS));
		}
	}

	private void dealFrom(Deal deal) {
		for (int seat = 0; seat < players; seat++) {
			seats[seat].deal(new ArrayList<Card>(deal.hands().get(seat)));
		}
		trumpCard = deal.trump();
		widow.clear();
	}

	private void startBidding() {
		phase = Phase.BIDDING;
		current = next(dealer);
	}

	private void readyToBid() {
		startBidding();
		if (!stock.isEmpty()) {
			phase = Phase.CHOOSING;
		}
	}

	public int apply(Move move) {
		return move.applyTo(this);
	}

	public void placeBid(int seat, int bid) {
		requirePhase(Phase.BIDDING);
		requireTurn(seat);
		if (!isLegalBid(bid)) {
			throw new IllegalArgumentException("Seat " + seat + " may not bid " + bid);
		}
		moves.add(new Move.Bid(seat, bid));
		seats[seat].bid = bid;
		if (seat == dealer) {
			phase = Phase.PLAYING;
			current = next(dealer);
		} else {
			current = next(seat);
		}
	}

	public void pickTrump(int seat, Suit suit) {
		requirePhase(Phase.PICKING_TRUMP);
		requireTurn(seat);
		moves.add(new Move.PickTrump(seat, suit));
		pickedTrump = suit;
		if (widow.isEmpty()) {
			readyToBid();
		} else {
			phase = Phase.SWAPPING;
		}
	}

	public void swapWidow(int seat, Card give, Card take) {
		requirePhase(Phase.SWAPPING);
		requireTurn(seat);
		List<Card> hand = seats[seat].hand;
		if (give != null && (!hand.contains(give) || !widow.contains(take))) {
			throw new IllegalArgumentException("Seat " + seat + " may not swap " + give + " for " + take);
		}
		moves.add(new Move.SwapWidow(seat, give, take));
		if (give != null) {
			hand.remove(give);
			hand.add(take);
			widow.set(widow.indexOf(take), give);
		}
		readyToBid();
	}

	public void keepOrRefuse(int seat, boolean keep) {
		requirePhase(Phase.CHOOSING);
		requireTurn(seat);
		moves.add(new Move.Choose(seat, keep));
		Card offered = stock.remove(0), hidden = stock.remove(0);
		seats[seat].hand.add(keep ? offered : hidden);
		seats[seat].passed.add(keep ? hidden : offered);
		current = next(seat);
		if (stock.isEmpty()) {
			startBidding();
		}
	}

	public int playCard(int seat, Card card) {
		requirePhase(Phase.PLAYING);
		requireTurn(seat);
		List<Card> hand = seats[seat].hand;
		if (!rules.isLegalPlay(hand, card, leadSuit(), trump(), trumpsBroken())) {
			throw new IllegalArgumentException("Seat " + seat + " may not play " + card);
		}
		moves.add(new Move.Play(seat, card));
		hand.remove(card);
		history.add(card);
		historySeats.add(seat);
		int winner = trick.add(seat, card, trump());
		if (winner == NO_SEAT) {
			current = next(seat);
			return NO_SEAT;
		}
		finishTrick(winner);
		if (hand.isEmpty()) {
			scoreHand();
		}
		return winner;
	}

	private void finishTrick(int winner) {
		seats[winner].tricks++;
		lastTrick = Collections.unmodifiableList(new ArrayList<Card>(trick.cards()));
		lastTrickSeats = Collections.unmodifiableList(new ArrayList<Integer>(trick.seats()));
		lastTrickWinner = winner;
		trick.clear();
		current = winner;
	}

	private void scoreHand() {
		for (Seat s : seats) {
			s.scoreHand(rules);
		}
		scoredHands.add(new ScoredHand(perSeat(s -> s.bid), perSeat(s -> s.tricks), perSeat(s -> s.lastHandPoints)));
		phase = Phase.HAND_OVER;
	}

	int[] perSeat(ToIntFunction<Seat> value) {
		return Arrays.stream(seats).mapToInt(value).toArray();
	}

	public void nextHand() {
		requirePhase(Phase.HAND_OVER);
		if (finalHand() && !(rules.bidPlusOne && leaders().size() > 1)) {
			phase = Phase.GAME_OVER;
			return;
		}
		handIndex++;
		dealer = next(dealer);
		startHand();
	}

	public void timePasses(float seconds) {
		if (phase != Phase.GAME_OVER) {
			clock += seconds;
		}
	}

	int next(int seat) {
		return rules.nextSeat(seat, players);
	}

	private void requirePhase(Phase p) {
		if (phase != p) {
			throw new IllegalStateException("Not allowed during " + phase);
		}
	}

	private void requireTurn(int seat) {
		if (seat != current) {
			throw new IllegalStateException("Not seat " + seat + "'s turn (it is seat " + current + "'s)");
		}
	}

	public List<Move> moves() {
		return Collections.unmodifiableList(moves);
	}

	public Move lastMove() {
		return moves.isEmpty() ? null : moves.get(moves.size() - 1);
	}

	public int handsScored() {
		return scoredHands.size();
	}

	public int bidInHand(int seat, int hand) {
		return scoredHands.get(hand).bids()[seat];
	}

	public int tricksInHand(int seat, int hand) {
		return scoredHands.get(hand).tricks()[seat];
	}

	public int pointsInHand(int seat, int hand) {
		return scoredHands.get(hand).points()[seat];
	}

	public int widowTakenAfter(int hand) {
		int nextDealer = Math.floorMod(dealer - handIndex + hand + 1, players);
		return scoredHands.get(hand).highestMadeBid(nextDealer);
	}

	public boolean finalHand() {
		return handIndex + 1 >= rules.numberOfHands();
	}

	public boolean secondHalf() {
		return handIndex >= (rules.numberOfHands() + 1) / 2;
	}

	public Phase phase() {
		return phase;
	}

	public int players() {
		return players;
	}

	public int currentSeat() {
		return current;
	}

	public int dealer() {
		return dealer;
	}

	public int handIndex() {
		return handIndex;
	}

	public RuleSet rules() {
		return rules;
	}

	public float clock() {
		return clock;
	}

	public int handSize() {
		return rules.handSize(handIndex);
	}

	public boolean suddenDeath() {
		return handIndex >= rules.numberOfHands();
	}

	public boolean pickingTrump() {
		return phase == Phase.PICKING_TRUMP;
	}

	public boolean swapping() {
		return phase == Phase.SWAPPING;
	}

	public boolean choosing() {
		return phase == Phase.CHOOSING;
	}

	public Card offered() {
		return choosing() ? stock.get(0) : null;
	}

	public List<Card> passed(int seat) {
		return Collections.unmodifiableList(seats[seat].passed);
	}

	public List<Card> widow() {
		return Collections.unmodifiableList(widow);
	}

	public Card trumpCard() {
		return trumpCard;
	}

	public Suit pickedTrump() {
		return pickedTrump;
	}

	public Suit trump() {
		if (pickingTrump()) {
			return null;
		}
		if (pickedTrump != null) {
			return pickedTrump;
		}
		return trumpCard == null ? null : trumpCard.suit();
	}

	public List<Card> hand(int seat) {
		return Collections.unmodifiableList(seats[seat].hand);
	}

	public int bid(int seat) {
		return seats[seat].bid;
	}

	public boolean hasBid(int seat) {
		return seats[seat].hasBid();
	}

	public int bidsSoFar() {
		int total = 0;
		for (Seat s : seats) {
			total += Math.max(0, s.bid);
		}
		return total;
	}

	public int bidSeenBy(int seat, int viewer) {
		return rules.blindBids && phase == Phase.BIDDING && seat != viewer ? NO_BID : seats[seat].bid;
	}

	public int bidsSeenBy(int viewer) {
		int total = 0;
		for (int s = 0; s < players; s++) {
			total += Math.max(0, bidSeenBy(s, viewer));
		}
		return total;
	}

	public boolean isLegalBid(int bid) {
		return phase == Phase.BIDDING && rules.isLegalBid(bid, handSize(), bidsSoFar(), current == dealer);
	}

	public int forbiddenBid() {
		if (phase != Phase.BIDDING || current != dealer) {
			return NO_BID;
		}
		int bid = rules.forbiddenDealerBid(handSize(), bidsSoFar());
		return bid >= 0 && bid <= handSize() ? bid : NO_BID;
	}

	public int tricksWon(int seat) {
		return seats[seat].tricks;
	}

	public int score(int seat) {
		return seats[seat].score;
	}

	public int streak(int seat) {
		return seats[seat].streak;
	}

	public boolean onMomentum(int seat) {
		return seats[seat].onMomentum(rules);
	}

	public int bags(int seat) {
		return seats[seat].bags;
	}

	public boolean paidForBagsLastHand(int seat) {
		return seats[seat].bagPenalties > 0;
	}

	public int lastHandPoints(int seat) {
		return seats[seat].lastHandPoints;
	}

	public boolean doubledLastHand(int seat) {
		return rules.momentum && madeBid(seat) && streak(seat) == PAID;
	}

	public boolean madeBid(int seat) {
		return seats[seat].madeBid();
	}

	public List<Card> currentTrick() {
		return trick.cards();
	}

	public List<Integer> currentTrickSeats() {
		return trick.seats();
	}

	public Suit leadSuit() {
		return trick.leadSuit();
	}

	public boolean isLegalPlay(int seat, Card c) {
		return rules.isLegalPlay(seats[seat].hand, c, seat == current ? leadSuit() : null, trump(), trumpsBroken());
	}

	public List<Card> legalPlays(int seat) {
		return rules.legalPlays(seats[seat].hand, seat == current ? leadSuit() : null, trump(), trumpsBroken());
	}

	public boolean halfwayNext() {
		return rules.order == HandOrder.UP_AND_DOWN && phase == Phase.HAND_OVER && handIndex == rules.mostCards - 1 && !suddenDeath();
	}

	public boolean trumpsBroken() {
		for (int i = 0; i < history.size(); i++) {
			Card ledThatTrick = history.get(i - i % players);
			if (RuleSet.breaksTrumps(history.get(i), ledThatTrick.suit(), trump())) {
				return true;
			}
		}
		return false;
	}

	public List<Card> playedThisHand() {
		return Collections.unmodifiableList(history);
	}

	public List<Integer> playedThisHandSeats() {
		return Collections.unmodifiableList(historySeats);
	}

	public List<Card> lastTrick() {
		return lastTrick;
	}

	public List<Integer> lastTrickSeats() {
		return lastTrickSeats;
	}

	public int lastTrickWinner() {
		return lastTrickWinner;
	}

	public int placeOf(int seat) {
		int p = 1;
		for (int s = 0; s < players; s++) {
			if (score(s) > score(seat) && firstWithScore(s)) {
				p++;
			}
		}
		return p;
	}

	private boolean firstWithScore(int seat) {
		for (int s = 0; s < seat; s++) {
			if (score(s) == score(seat)) {
				return false;
			}
		}
		return true;
	}

	public List<Integer> leaders() {
		int best = Integer.MIN_VALUE;
		for (Seat s : seats) {
			best = Math.max(best, s.score);
		}
		List<Integer> leaders = new ArrayList<Integer>();
		for (int i = 0; i < players; i++) {
			if (score(i) == best) {
				leaders.add(i);
			}
		}
		return leaders;
	}

	public TableView view(int seat) {
		List<Card> widowSeen = swapping() && seat == current ? widow : Collections.<Card>emptyList();
		TableView.Builder v = new TableView.Builder(players).seat(seat).rules(rules)
				.hand(handIndex, rules.numberOfHands(), handSize(), dealer).cards(seats[seat].hand)
				.trumpCard(trumpCard).pickedTrump(pickedTrump, pickingTrump()).widow(widowSeen, swapping())
				.choosing(seat == current ? offered() : null, choosing()).passed(seats[seat].passed)
				.trick(trick.cards(), trick.seats()).history(history, historySeats).trumpsBroken(trumpsBroken());
		for (int s = 0; s < players; s++) {
			v.seatState(s, bidSeenBy(s, seat), tricksWon(s), score(s), seats[s].hand.size());
		}
		return v.view();
	}

	public String save() {
		return MatchCodec.encode(this);
	}

	public static Match load(String saved, Random rng) {
		return MatchCodec.decode(saved, rng);
	}
}
