package ohheck.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/*
 * One game from the first deal to the final scores. Seats run clockwise from 0; the deal moves
 * one seat each hand; the player after the dealer leads, and the dealer bids last. Each hand is dealt
 * from a shuffled deck, or from a fixed list of deals for a scripted game such as the practice round.
 * When the dealer picks trump, every hand opens with PICKING_TRUMP: the dealer names the trump suit, which
 * overrides the turned card. When hands won are counted, a tie for first after the last hand plays on in one-card
 * sudden-death hands until it breaks. With the widow, whoever made the highest bid last hand (or the dealer, when
 * the dealer also picks trump) sees two face-down cards set aside and may swap one of theirs for one of them (SWAPPING); the widow is
 * dealt only when the deck has two cards to spare. With momentum a seat's streak counts its bids made in a row, 1, 2,
 * then PAID for the third, which scores double; the bid after that starts the count again from 1. Its clock counts
 * the seconds played, until the game is over.
 */
public final class Match {

	public enum Phase {
		PICKING_TRUMP,
		SWAPPING,
		BIDDING,
		PLAYING,
		HAND_OVER,
		GAME_OVER
	}

	final int players;
	public static final int NO_BID = -1, NO_SEAT = -1, PAID = 3;

	private final List<Move> moves = new ArrayList<Move>();

	private final Random rng;
	private final RuleSet rules;

	Phase phase;
	int handIndex;
	int dealer;
	int current;
	Card trumpCard;
	Suit pickedTrump;
	final List<Card> widow = new ArrayList<Card>();

	final List<List<Card>> hands = new ArrayList<List<Card>>();
	final int[] bids;
	final int[] tricks;
	final int[] scores;
	final int[] lastHandPoints;
	final int[] streaks;
	final int[] bags, bagPenalties;
	final List<int[]> pastBids = new ArrayList<int[]>(), pastTricks = new ArrayList<int[]>(), pastPoints = new ArrayList<int[]>();

	final Trick trick;
	final List<Card> history = new ArrayList<Card>();
	final List<Integer> historySeats = new ArrayList<Integer>();
	List<Card> lastTrick = Collections.emptyList();
	List<Integer> lastTrickSeats = Collections.emptyList();
	int lastTrickWinner = NO_SEAT;
	float clock;
	private List<Deal> script;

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
		if (players < 2 || players * rules.mostCards > rules.deckSize()) {
			throw new IllegalArgumentException("Unsupported number of players: " + players);
		}
		this.players = players;
		this.rng = rng;
		this.rules = rules;
		this.trick = new Trick(players, rules);
		this.bids = new int[players];
		Arrays.fill(bids, NO_BID);
		this.tricks = new int[players];
		this.scores = new int[players];
		this.lastHandPoints = new int[players];
		this.streaks = new int[players];
		this.bags = new int[players];
		this.bagPenalties = new int[players];
		for (int i = 0; i < players; i++) {
			hands.add(new ArrayList<Card>());
		}
	}

	public void placeBid(int seat, int bid) {
		requirePhase(Phase.BIDDING);
		requireTurn(seat);
		if (!isLegalBid(bid)) {
			throw new IllegalArgumentException("Seat " + seat + " may not bid " + bid);
		}
		moves.add(new Move.Bid(seat, bid));
		bids[seat] = bid;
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
			startBidding();
		} else {
			phase = Phase.SWAPPING;
		}
	}

	public void swapWidow(int seat, Card give, Card take) {
		requirePhase(Phase.SWAPPING);
		requireTurn(seat);
		if (give != null && (!hands.get(seat).contains(give) || !widow.contains(take))) {
			throw new IllegalArgumentException("Seat " + seat + " may not swap " + give + " for " + take);
		}
		moves.add(new Move.SwapWidow(seat, give, take));
		if (give != null) {
			hands.get(seat).remove(give);
			hands.get(seat).add(take);
			widow.set(widow.indexOf(take), give);
		}
		startBidding();
	}

	public boolean swapping() {
		return phase == Phase.SWAPPING;
	}

	public List<Card> widow() {
		return Collections.unmodifiableList(widow);
	}

	private void startBidding() {
		phase = Phase.BIDDING;
		current = next(dealer);
	}

	public boolean pickingTrump() {
		return phase == Phase.PICKING_TRUMP;
	}

	public Suit pickedTrump() {
		return pickedTrump;
	}

	public int apply(Move move) {
		return move.applyTo(this);
	}

	public List<Move> moves() {
		return Collections.unmodifiableList(moves);
	}

	public int playCard(int seat, Card card) {
		requirePhase(Phase.PLAYING);
		requireTurn(seat);
		List<Card> hand = hands.get(seat);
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

		tricks[winner]++;
		lastTrick = Collections.unmodifiableList(new ArrayList<Card>(trick.cards()));
		lastTrickSeats = Collections.unmodifiableList(new ArrayList<Integer>(trick.seats()));
		lastTrickWinner = winner;
		trick.clear();
		current = winner;

		if (hand.isEmpty()) {
			scoreHand();
			phase = Phase.HAND_OVER;
		}
		return winner;
	}

	private void scoreHand() {
		for (int i = 0; i < players; i++) {
			boolean made = bids[i] == tricks[i];
			int doubling = made && onMomentum(i) ? 2 : 1;
			bags[i] += rules.bagsFor(bids[i], tricks[i]);
			bagPenalties[i] = bags[i] / RuleSet.BAG_LIMIT;
			bags[i] %= RuleSet.BAG_LIMIT;
			lastHandPoints[i] = rules.score(bids[i], tricks[i]) * doubling - bagPenalties[i] * rules.bagPenalty();
			scores[i] += lastHandPoints[i];
			streaks[i] = made ? streaks[i] % PAID + 1 : 0;
		}
		pastBids.add(bids.clone());
		pastTricks.add(tricks.clone());
		pastPoints.add(lastHandPoints.clone());
	}

	public int handsScored() {
		return pastBids.size();
	}

	public int bidInHand(int seat, int hand) {
		return pastBids.get(hand)[seat];
	}

	public int tricksInHand(int seat, int hand) {
		return pastTricks.get(hand)[seat];
	}

	public int pointsInHand(int seat, int hand) {
		return pastPoints.get(hand)[seat];
	}

	public int widowTakenAfter(int hand) {
		int nextDealer = Math.floorMod(dealer - handIndex + hand + 1, players);
		return topMadeBid(pastBids.get(hand), pastTricks.get(hand), nextDealer);
	}

	public boolean finalHand() {
		return handIndex + 1 >= rules.numberOfHands();
	}

	public boolean secondHalf() {
		return handIndex >= (rules.numberOfHands() + 1) / 2;
	}

	public void nextHand() {
		requirePhase(Phase.HAND_OVER);
		if (finalHand() && !(rules.handsWon && leaders().size() > 1)) {
			phase = Phase.GAME_OVER;
			return;
		}
		handIndex++;
		dealer = next(dealer);
		startHand();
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

	public void timePasses(float seconds) {
		if (phase != Phase.GAME_OVER) {
			clock += seconds;
		}
	}

	public int handSize() {
		return rules.handSize(handIndex);
	}

	public boolean suddenDeath() {
		return handIndex >= rules.numberOfHands();
	}

	public Card trumpCard() {
		return trumpCard;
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
		return Collections.unmodifiableList(hands.get(seat));
	}

	public int bid(int seat) {
		return bids[seat];
	}

	public boolean hasBid(int seat) {
		return bids[seat] != NO_BID;
	}

	public int bidsSoFar() {
		return total(bids);
	}

	public int bidSeenBy(int seat, int viewer) {
		return rules.blindBids && phase == Phase.BIDDING && seat != viewer ? NO_BID : bids[seat];
	}

	public int bidsSeenBy(int viewer) {
		int total = 0;
		for (int s = 0; s < players; s++) {
			total += Math.max(0, bidSeenBy(s, viewer));
		}
		return total;
	}

	static int total(int[] bids) {
		int total = 0;
		for (int b : bids) {
			if (b != NO_BID) {
				total += b;
			}
		}
		return total;
	}

	public boolean isLegalBid(int bid) {
		return phase == Phase.BIDDING && rules.isLegalBid(bid, handSize(), bidsSoFar(), current == dealer);
	}

	public int forbiddenBid() {
		if (phase != Phase.BIDDING || current != dealer) {
			return -1;
		}
		int f = rules.forbiddenDealerBid(handSize(), bidsSoFar());
		return f >= 0 && f <= handSize() ? f : -1;
	}

	public int tricksWon(int seat) {
		return tricks[seat];
	}

	public int score(int seat) {
		return scores[seat];
	}

	public int streak(int seat) {
		return streaks[seat];
	}

	public boolean onMomentum(int seat) {
		return rules.momentum && streaks[seat] == PAID - 1;
	}

	public int bags(int seat) {
		return bags[seat];
	}

	public boolean paidForBagsLastHand(int seat) {
		return bagPenalties[seat] > 0;
	}

	public int lastHandPoints(int seat) {
		return lastHandPoints[seat];
	}

	public boolean doubledLastHand(int seat) {
		return rules.momentum && madeBid(seat) && streaks[seat] == PAID;
	}

	public boolean madeBid(int seat) {
		return hasBid(seat) && bids[seat] == tricks[seat];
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
		return rules.isLegalPlay(hands.get(seat), c, seat == current ? leadSuit() : null, trump(), trumpsBroken());
	}

	public List<Card> legalPlays(int seat) {
		return rules.legalPlays(hands.get(seat), seat == current ? leadSuit() : null, trump(), trumpsBroken());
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
			if (scores[s] > scores[seat] && firstWithScore(s)) {
				p++;
			}
		}
		return p;
	}

	private boolean firstWithScore(int seat) {
		for (int s = 0; s < seat; s++) {
			if (scores[s] == scores[seat]) {
				return false;
			}
		}
		return true;
	}

	public List<Integer> leaders() {
		int best = Integer.MIN_VALUE;
		for (int s : scores) {
			best = Math.max(best, s);
		}
		List<Integer> seats = new ArrayList<Integer>();
		for (int i = 0; i < players; i++) {
			if (scores[i] == best) {
				seats.add(i);
			}
		}
		return seats;
	}

	public TableView view(int seat) {
		TableView.Builder v = new TableView.Builder(players).seat(seat)
				.rules(rules).hand(handIndex, rules.numberOfHands(), handSize(), dealer).trumpCard(trumpCard)
				.pickedTrump(pickedTrump, pickingTrump()).widow(swapping() && seat == current ? widow : Collections.<Card>emptyList(), swapping())
				.cards(hands.get(seat))
				.trick(trick.cards(), trick.seats()).history(history, historySeats).trumpsBroken(trumpsBroken());
		for (int s = 0; s < players; s++) {
			v.seatState(s, bidSeenBy(s, seat), tricks[s], scores[s], hands.get(s).size());
		}
		return v.view();
	}

	public String save() {
		return MatchCodec.encode(this);
	}

	public static Match load(String saved, Random rng) {
		return MatchCodec.decode(saved, rng);
	}

	private int trumpPicker() {
		if (rules.pickTrump) {
			return dealer;
		}
		if (handIndex == 0) {
			return NO_SEAT;
		}
		return rules.widow ? topMadeBid(bids, tricks, dealer) : NO_SEAT;
	}

	private int topMadeBid(int[] bid, int[] took, int handDealer) {
		int picker = NO_SEAT;
		for (int i = 1; i <= players; i++) {
			int seat = (handDealer + i) % players;
			if (bid[seat] != NO_BID && bid[seat] == took[seat] && (picker == NO_SEAT || bid[seat] > bid[picker])) {
				picker = seat;
			}
		}
		return picker;
	}

	private void startHand() {
		int picker = trumpPicker();
		if (script == null) {
			dealFrom(Deck.shuffled(rng, rules), picker);
		} else {
			dealFrom(script.get(handIndex));
		}
		Arrays.fill(bids, NO_BID);
		Arrays.fill(tricks, 0);
		pickedTrump = null;
		trick.clear();
		history.clear();
		historySeats.clear();
		current = picker;
		if (rules.pickTrump && picker != NO_SEAT) {
			phase = Phase.PICKING_TRUMP;
		} else if (!widow.isEmpty()) {
			phase = Phase.SWAPPING;
		} else {
			startBidding();
		}
	}

	private void dealFrom(Deck deck, int picker) {
		for (int i = 1; i <= players; i++) {
			int seat = afterDealer(i);
			hands.set(seat, deck.deal(handSize()));
		}
		trumpCard = deck.size() > 0 ? deck.deal() : null;
		widow.clear();
		if (rules.widow && picker != NO_SEAT && deck.size() >= 2) {
			widow.add(deck.deal());
			widow.add(deck.deal());
		}
	}

	private void dealFrom(Deal deal) {
		for (int seat = 0; seat < players; seat++) {
			hands.set(seat, new ArrayList<Card>(deal.hands().get(seat)));
		}
		trumpCard = deal.trump();
		widow.clear();
	}

	private int afterDealer(int places) {
		return (dealer + places) % players;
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
}
