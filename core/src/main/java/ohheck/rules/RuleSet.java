package ohheck.rules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/*
 * The rules a game is played by: which way the hand sizes run, the biggest hand, how a made bid
 * scores (with big bids: 8, plus 4 for the first trick bid, doubling with each trick after),
 * whether bids are blind (made unseen and revealed together, with no limit on the dealer), whether the
 * deck is short (nine to ace, for duels), momentum (a bid made after two made running scores
 * double), whether the leader picks trump (from the second hand, whoever leads the scores chooses the trump
 * suit before bidding, ties to the first to play), hands won (a made bid scores one, and a tie for first plays on in one-card hands until
 * it breaks), the widow (two cards face down; whoever made the highest bid last hand may swap one of
 * theirs for one before bidding), whether trumps must be broken (no trump may be led until one has been played on a
 * trick of another suit, unless the leader holds nothing else), and bags (a trick over your bid costs nothing that hand
 * but is a bag; every tenth bag costs what ten missed tricks would, and the rest carry on). Its code is written into
 * saves and high scores, so a code never changes meaning: each flag's word, in the order of Flag.
 */
public final class RuleSet {

	public enum Flag {
		BIG("big", "big bids"), BLIND("blind", "blind bids"), SHORT("short", "short deck"), MOMENTUM("momentum", "momentum"),
		PICK("pick", "leader picks trump"), WON("won", "hands won"), WIDOW("widow", "the widow"),
		BROKEN("broken", "trumps must be broken"), BAGS("bags", "bags");

		private final String word, label;

		Flag(String word, String label) {
			this.word = word;
			this.label = label;
		}
	}

	public static final int MOST_CARDS = 13, USUAL_CARDS = 8, BAG_LIMIT = 10;
	public static final int DUEL_HANDS = 5;
	public static final RuleSet STANDARD = new RuleSet(HandOrder.UP, USUAL_CARDS, false, false);
	public static final RuleSet DUEL = new RuleSet(HandOrder.UP, DUEL_HANDS, false, false).withShortDeck(true).withMomentum(true);

	private static final Rank SHORT_DECK_LOWEST = Rank.NINE;
	private static final int BIG_MADE = 8, BIG_FIRST_TRICK = 4;

	public final HandOrder order;
	public final int mostCards;
	public final boolean bigBids, blindBids, shortDeck, momentum, pickTrump, handsWon, widow, brokenTrumps, bags;
	private final Set<Flag> flags;

	public RuleSet(HandOrder order, int mostCards, boolean bigBids, boolean blindBids) {
		this(order, mostCards, flagsOf(bigBids, blindBids));
	}

	private RuleSet(HandOrder order, int mostCards, Set<Flag> flags) {
		if (mostCards < 1 || mostCards > MOST_CARDS) {
			throw new IllegalArgumentException("No hand of " + mostCards);
		}
		this.order = order;
		this.mostCards = mostCards;
		Set<Flag> copy = EnumSet.noneOf(Flag.class);
		copy.addAll(flags);
		this.flags = Collections.unmodifiableSet(copy);
		bigBids = flags.contains(Flag.BIG);
		blindBids = flags.contains(Flag.BLIND);
		shortDeck = flags.contains(Flag.SHORT);
		momentum = flags.contains(Flag.MOMENTUM);
		pickTrump = flags.contains(Flag.PICK);
		handsWon = flags.contains(Flag.WON);
		widow = flags.contains(Flag.WIDOW);
		brokenTrumps = flags.contains(Flag.BROKEN);
		bags = flags.contains(Flag.BAGS);
	}

	private static Set<Flag> flagsOf(boolean bigBids, boolean blindBids) {
		Set<Flag> f = EnumSet.noneOf(Flag.class);
		if (bigBids) {
			f.add(Flag.BIG);
		}
		if (blindBids) {
			f.add(Flag.BLIND);
		}
		return f;
	}

	public RuleSet with(Flag flag, boolean on) {
		Set<Flag> f = EnumSet.noneOf(Flag.class);
		f.addAll(flags);
		if (on) {
			f.add(flag);
		} else {
			f.remove(flag);
		}
		return new RuleSet(order, mostCards, f);
	}

	public RuleSet withOrder(HandOrder o) {
		return new RuleSet(o, mostCards, flags);
	}

	public RuleSet withMostCards(int n) {
		return new RuleSet(order, n, flags);
	}

	public RuleSet withBigBids(boolean on) {
		return with(Flag.BIG, on);
	}

	public RuleSet withBlindBids(boolean on) {
		return with(Flag.BLIND, on);
	}

	public RuleSet withShortDeck(boolean on) {
		return with(Flag.SHORT, on);
	}

	public RuleSet withMomentum(boolean on) {
		return with(Flag.MOMENTUM, on);
	}

	public RuleSet withPickTrump(boolean on) {
		return with(Flag.PICK, on);
	}

	public RuleSet withHandsWon(boolean on) {
		return with(Flag.WON, on);
	}

	public RuleSet withWidow(boolean on) {
		return with(Flag.WIDOW, on);
	}

	public RuleSet withBrokenTrumps(boolean on) {
		return with(Flag.BROKEN, on);
	}

	public RuleSet withBags(boolean on) {
		return with(Flag.BAGS, on);
	}

	public String code() {
		StringBuilder sb = new StringBuilder().append(order.name()).append('/').append(mostCards);
		for (Flag f : flags) {
			sb.append('/').append(f.word);
		}
		return sb.toString();
	}

	public static RuleSet parse(String code) {
		String[] p = code.split("/");
		if (p.length < 2) {
			throw new IllegalArgumentException("Unknown rules: " + code);
		}
		Set<Flag> f = EnumSet.noneOf(Flag.class);
		for (int i = 2; i < p.length; i++) {
			f.add(flagNamed(p[i], code));
		}
		RuleSet r = new RuleSet(HandOrder.valueOf(p[0]), Integer.parseInt(p[1]), f);
		if (!r.code().equals(code)) {
			throw new IllegalArgumentException("Unknown rules: " + code);
		}
		return r;
	}

	private static Flag flagNamed(String word, String code) {
		for (Flag f : Flag.values()) {
			if (f.word.equals(word)) {
				return f;
			}
		}
		throw new IllegalArgumentException("Unknown rules: " + code);
	}

	public String describe() {
		StringBuilder sb = new StringBuilder(order.label(mostCards));
		for (Flag f : flags) {
			sb.append(", ").append(f.label);
		}
		return sb.toString();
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
		return blindBids ? -1 : handSize - bidsSoFar;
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

	public int bagsFor(int bid, int tricksTaken) {
		return countsBags() ? Math.max(0, tricksTaken - bid) : 0;
	}

	public boolean countsBags() {
		return bags && !handsWon;
	}

	public int bagPenalty() {
		return BAG_LIMIT * perTrickOff();
	}

	public int worth(int bid, int tricksTaken) {
		return score(bid, tricksTaken) - bagsFor(bid, tricksTaken) * bagPenalty() / BAG_LIMIT;
	}

	public int score(int bid, int tricksTaken) {
		if (handsWon) {
			return bid == tricksTaken ? 1 : 0;
		}
		if (bid == tricksTaken) {
			return made() + madeBonus(bid);
		}
		if (bagsFor(bid, tricksTaken) > 0) {
			return 0;
		}
		return -perTrickOff() * Math.abs(bid - tricksTaken);
	}
}
