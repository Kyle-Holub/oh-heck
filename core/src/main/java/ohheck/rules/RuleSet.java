package ohheck.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/*
 * The rules a game is played by: which way the hand sizes run, the biggest hand, how a made bid
 * scores (with big bids: 8, plus 4 for the first trick bid, doubling with each trick after),
 * whether bids are blind (made unseen and revealed together; the dealer's limit still holds, so the dealer alone
 * learns what the others' bids add up to), whether the
 * deck is short (nine to ace, for duels), momentum (a bid made after two made running scores
 * double), whether the leader picks trump (from the second hand, whoever leads the scores chooses the trump
 * suit before bidding, ties to the first to play), hands won (a made bid scores one, and a tie for first plays on in one-card hands until
 * it breaks), and the widow (two cards face down; whoever made the highest bid last hand may swap one of
 * theirs for one before bidding), and whether trumps must be broken (no trump may be led until one has been played on a
 * trick of another suit, unless the leader holds nothing else). Its code is written into saves and high scores, so a code never changes meaning.
 */
public final class RuleSet {

	public static final int MOST_CARDS = 13, USUAL_CARDS = 8;
	public static final int DUEL_HANDS = 5;
	public static final RuleSet STANDARD = new RuleSet(HandOrder.UP, USUAL_CARDS, false, false);
	public static final RuleSet DUEL = new RuleSet(HandOrder.UP, DUEL_HANDS, false, false).withShortDeck(true).withMomentum(true);

	private static final String BIG = "big", BLIND = "blind", SHORT = "short", MOMENTUM = "momentum", PICK = "pick",
			WON = "won", WIDOW = "widow", BROKEN = "broken";
	private static final Rank SHORT_DECK_LOWEST = Rank.NINE;
	private static final int BIG_MADE = 8, BIG_FIRST_TRICK = 4;

	public final HandOrder order;
	public final int mostCards;
	public final boolean bigBids, blindBids, shortDeck, momentum, pickTrump, handsWon, widow, brokenTrumps;

	public RuleSet(HandOrder order, int mostCards, boolean bigBids, boolean blindBids) {
		this(order, mostCards, bigBids, blindBids, false, false, false, false, false, false);
	}

	private RuleSet(HandOrder order, int mostCards, boolean bigBids, boolean blindBids, boolean shortDeck, boolean momentum,
			boolean pickTrump, boolean handsWon, boolean widow, boolean brokenTrumps) {
		if (mostCards < 1 || mostCards > MOST_CARDS) {
			throw new IllegalArgumentException("No hand of " + mostCards);
		}
		this.order = order;
		this.mostCards = mostCards;
		this.bigBids = bigBids;
		this.blindBids = blindBids;
		this.shortDeck = shortDeck;
		this.momentum = momentum;
		this.pickTrump = pickTrump;
		this.handsWon = handsWon;
		this.widow = widow;
		this.brokenTrumps = brokenTrumps;
	}

	public RuleSet withOrder(HandOrder o) {
		return new RuleSet(o, mostCards, bigBids, blindBids, shortDeck, momentum, pickTrump, handsWon, widow, brokenTrumps);
	}

	public RuleSet withMostCards(int n) {
		return new RuleSet(order, n, bigBids, blindBids, shortDeck, momentum, pickTrump, handsWon, widow, brokenTrumps);
	}

	public RuleSet withBigBids(boolean on) {
		return new RuleSet(order, mostCards, on, blindBids, shortDeck, momentum, pickTrump, handsWon, widow, brokenTrumps);
	}

	public RuleSet withBlindBids(boolean on) {
		return new RuleSet(order, mostCards, bigBids, on, shortDeck, momentum, pickTrump, handsWon, widow, brokenTrumps);
	}

	public RuleSet withShortDeck(boolean on) {
		return new RuleSet(order, mostCards, bigBids, blindBids, on, momentum, pickTrump, handsWon, widow, brokenTrumps);
	}

	public RuleSet withMomentum(boolean on) {
		return new RuleSet(order, mostCards, bigBids, blindBids, shortDeck, on, pickTrump, handsWon, widow, brokenTrumps);
	}

	public RuleSet withPickTrump(boolean on) {
		return new RuleSet(order, mostCards, bigBids, blindBids, shortDeck, momentum, on, handsWon, widow, brokenTrumps);
	}

	public RuleSet withHandsWon(boolean on) {
		return new RuleSet(order, mostCards, bigBids, blindBids, shortDeck, momentum, pickTrump, on, widow, brokenTrumps);
	}

	public RuleSet withWidow(boolean on) {
		return new RuleSet(order, mostCards, bigBids, blindBids, shortDeck, momentum, pickTrump, handsWon, on, brokenTrumps);
	}

	public RuleSet withBrokenTrumps(boolean on) {
		return new RuleSet(order, mostCards, bigBids, blindBids, shortDeck, momentum, pickTrump, handsWon, widow, on);
	}

	public String code() {
		return order.name() + "/" + mostCards + (bigBids ? "/" + BIG : "") + (blindBids ? "/" + BLIND : "")
				+ (shortDeck ? "/" + SHORT : "") + (momentum ? "/" + MOMENTUM : "") + (pickTrump ? "/" + PICK : "")
				+ (handsWon ? "/" + WON : "") + (widow ? "/" + WIDOW : "") + (brokenTrumps ? "/" + BROKEN : "");
	}

	public static RuleSet parse(String code) {
		String[] p = code.split("/");
		List<String> flags = Arrays.asList(p).subList(Math.min(2, p.length), p.length);
		RuleSet r = p.length < 2 ? null
				: new RuleSet(HandOrder.valueOf(p[0]), Integer.parseInt(p[1]), flags.contains(BIG), flags.contains(BLIND),
						flags.contains(SHORT), flags.contains(MOMENTUM), flags.contains(PICK), flags.contains(WON), flags.contains(WIDOW),
						flags.contains(BROKEN));
		if (r == null || !r.code().equals(code)) {
			throw new IllegalArgumentException("Unknown rules: " + code);
		}
		return r;
	}

	public String describe() {
		return order.label(mostCards) + (bigBids ? ", big bids" : "") + (blindBids ? ", blind bids" : "")
				+ (shortDeck ? ", short deck" : "") + (momentum ? ", momentum" : "") + (pickTrump ? ", leader picks trump" : "")
				+ (handsWon ? ", hands won" : "") + (widow ? ", the widow" : "") + (brokenTrumps ? ", trumps must be broken" : "");
	}

	public boolean inDeck(Card c) {
		return !shortDeck || !SHORT_DECK_LOWEST.outranks(c.rank());
	}

	public int deckSize() {
		return shortDeck ? Suit.values().length * (Rank.ACE.strength() - SHORT_DECK_LOWEST.strength() + 1) : Card.COUNT;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof RuleSet r && r.code().equals(code());
	}

	@Override
	public int hashCode() {
		return code().hashCode();
	}

	public int numberOfHands() {
		return order.hands(mostCards);
	}

	public int handSize(int handIndex) {
		return handIndex >= numberOfHands() ? 1 : order.handSize(handIndex, mostCards);
	}

	public int nextSeat(int seat, int players) {
		return (seat + 1) % players;
	}

	public boolean beats(Card challenger, Card currentlyWinning, Suit trump) {
		if (challenger.suit() == currentlyWinning.suit()) {
			return challenger.rank().outranks(currentlyWinning.rank());
		}
		return challenger.suit() == trump;
	}

	public int trickWinner(List<Card> plays, Suit trump) {
		if (plays.isEmpty()) {
			throw new IllegalArgumentException("No cards played");
		}
		int winner = 0;
		for (int i = 1; i < plays.size(); i++) {
			if (beats(plays.get(i), plays.get(winner), trump)) {
				winner = i;
			}
		}
		return winner;
	}

	public boolean isLegalPlay(List<Card> hand, Card card, Suit leadSuit, Suit trump, boolean trumpsBroken) {
		if (!hand.contains(card)) {
			return false;
		}
		if (leadSuit == null) {
			return !brokenTrumps || trumpsBroken || card.suit() != trump || onlyTrumps(hand, trump);
		}
		return card.suit() == leadSuit || !hasSuit(hand, leadSuit);
	}

	public List<Card> legalPlays(List<Card> hand, Suit leadSuit, Suit trump, boolean trumpsBroken) {
		List<Card> legal = new ArrayList<Card>();
		for (Card c : hand) {
			if (isLegalPlay(hand, c, leadSuit, trump, trumpsBroken)) {
				legal.add(c);
			}
		}
		return legal;
	}

	public static boolean breaksTrumps(Card played, Suit leadSuit, Suit trump) {
		return trump != null && leadSuit != null && played.suit() == trump && leadSuit != trump;
	}

	private static boolean onlyTrumps(List<Card> hand, Suit trump) {
		for (Card c : hand) {
			if (c.suit() != trump) {
				return false;
			}
		}
		return true;
	}

	public static boolean hasSuit(List<Card> hand, Suit suit) {
		for (Card c : hand) {
			if (c.suit() == suit) {
				return true;
			}
		}
		return false;
	}

	public int forbiddenDealerBid(int handSize, int bidsSoFar) {
		return handSize - bidsSoFar;
	}

	public boolean isLegalBid(int bid, int handSize, int bidsSoFar, boolean isDealer) {
		if (bid < 0 || bid > handSize) {
			return false;
		}
		return !(isDealer && bid == forbiddenDealerBid(handSize, bidsSoFar));
	}

	public int made() {
		return bigBids ? BIG_MADE : 10;
	}

	public int madeBonus(int bid) {
		if (bigBids) {
			return bid == 0 ? 0 : BIG_FIRST_TRICK << (bid - 1);
		}
		return perTrickBid() * bid;
	}

	public int perTrickBid() {
		return 2;
	}

	public int perTrickOff() {
		return 5;
	}

	public int score(int bid, int tricksTaken) {
		if (handsWon) {
			return bid == tricksTaken ? 1 : 0;
		}
		if (bid == tricksTaken) {
			return made() + madeBonus(bid);
		}
		return -perTrickOff() * Math.abs(bid - tricksTaken);
	}
}
