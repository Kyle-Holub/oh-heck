package ohheck.campaign;

import java.util.List;
import java.util.stream.Collectors;

import ohheck.players.Player;
import ohheck.players.Seating;
import ohheck.rules.GameMode;
import ohheck.rules.RuleSet;
import ohheck.rules.Suit;

/*
 * A chapter of the campaign: its game mode (with, at Mortimer's tables, trumps that must be broken), the suit on its card, the three rivals at its table,
 * the champion who must be beaten in a duel to move on, and the champion's twist. At the final table the champion
 * takes the second rival's place and the house rules gain the twist; who sits where around you is shuffled each game; the duel plays the short deck with the house hand order
 * and scoring, and the twist (so only chapter 1's duel has momentum); chapter 1's instead plays the full deck, with hands built by keep or refuse. The first two chapters are played in rundown
 * taverns, the last two in upscale ones. Only the first chapter's hall shows tips. Every chapter has the same doors, but for
 * the parley that only the first has yet: its rivals' table, a second table under the champion's rule, the final table and the showdown, which opens at a number of
 * seals of the chapter's own and, in the first, stands apart from the rest.
 */
public enum Chapter {
	ONE(GameMode.CLASSIC, false, Suit.SPADES, Seating.of(0, 1, 3), 2, Twist.MOMENTUM, 12),
	TWO(GameMode.HIGH_STAKES, false, Suit.DIAMONDS, Seating.of(4, 6, 7), 5, Twist.PICK_TRUMP, 10),
	THREE(GameMode.POKER_FACE, true, Suit.HEARTS, Seating.of(9, 11, 5), 10, Twist.BID_PLUS_ONE, 10),
	FOUR(GameMode.MARATHON, false, Suit.CLUBS, Seating.of(9, 10, 11), 8, Twist.WIDOW, 10);

	private static final String[] NUMERALS = { "I", "II", "III", "IV" };

	public static final int CHAMPION_SEAT = 2;

	public final GameMode mode;
	public final boolean brokenTrumps;
	public final Suit emblem;
	public final Seating rivals;
	public final int championId;
	public final Twist twist;
	public final int showdownSeals;

	Chapter(GameMode mode, boolean brokenTrumps, Suit emblem, Seating rivals, int championId, Twist twist, int showdownSeals) {
		this.mode = mode;
		this.brokenTrumps = brokenTrumps;
		this.emblem = emblem;
		this.rivals = rivals;
		this.championId = championId;
		this.twist = twist;
		this.showdownSeals = showdownSeals;
	}

	private static final List<Door> WITH_PARLEY = List.of(Door.values()), DOORS = WITH_PARLEY.stream().filter(d -> d != Door.PARLEY).collect(Collectors.toList());
	private static final List<Chapter> IN_ORDER = List.of(values());

	public static Chapter at(int place) {
		return IN_ORDER.get(place);
	}

	public List<Door> doors() {
		return hasParley() ? WITH_PARLEY : DOORS;
	}

	public boolean hasParley() {
		return this == ONE;
	}

	public int number() {
		return ordinal() + 1;
	}

	public String numeral() {
		return NUMERALS[ordinal()];
	}

	public boolean upscale() {
		return ordinal() >= 2;
	}

	public boolean showdownApart() {
		return this == ONE;
	}

	public boolean tipsInHall() {
		return this == ONE;
	}

	public RuleSet rules() {
		return mode.rules(RuleSet.STANDARD).with(RuleSet.Flag.BROKEN, brokenTrumps);
	}

	public RuleSet rules(Stage s) {
		if (s == Stage.DUEL) {
			RuleSet house = rules();
			boolean builtHands = this == ONE;
			return twist.apply(RuleSet.DUEL.with(RuleSet.Flag.MOMENTUM, false).with(RuleSet.Flag.SHORT, !builtHands).with(RuleSet.Flag.KEEP, builtHands).withOrder(house.order)
					.with(RuleSet.Flag.BIG, house.bigBids).with(RuleSet.Flag.BLIND, house.blindBids).with(RuleSet.Flag.BROKEN, house.brokenTrumps));
		}
		return s == Stage.TABLE ? rules() : twist.apply(rules());
	}

	public Seating seating(Stage s) {
		return switch (s) {
		case DUEL -> Seating.of(championId);
		case FINAL -> Seating.of(rivals.idAt(1), championId, rivals.idAt(3));
		case TABLE, SECOND -> rivals;
		case TRIO -> throw new IllegalArgumentException("The final three are whoever stays at the final table");
		};
	}

	public Player leaving() {
		return rivals.at(2);
	}

	public Player champion() {
		return Player.byId(championId);
	}

	public static Chapter championedBy(Player p) {
		for (Chapter c : values()) {
			if (c.championId == p.id) {
				return c;
			}
		}
		return null;
	}

	public Chapter next() {
		return ordinal() + 1 < IN_ORDER.size() ? at(ordinal() + 1) : null;
	}
}
