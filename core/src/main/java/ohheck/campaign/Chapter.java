package ohheck.campaign;

import java.util.List;

import ohheck.players.Player;
import ohheck.players.Seating;
import ohheck.rules.GameMode;
import ohheck.rules.RuleSet;
import ohheck.rules.Suit;

/*
 * A chapter of the campaign: its game mode (with, at Mortimer's tables, trumps that must be broken), the suit on its card, the three rivals at its table,
 * the champion who must be beaten in a duel to move on, and the champion's twist. At the final table the champion
 * takes the top seat and the house rules gain the twist; the duel plays the short deck with the house hand order
 * and scoring, and the twist (so only chapter 1's duel has momentum). The first two chapters are played in rundown
 * taverns, the last two in upscale ones. Only the first chapter's hall shows tips; the rest are left to Chapter info.
 * Chapter 1 is played with Open Hands: its rivals play a second table under the champion's rule, its final table goes
 * on three-handed once last place leaves, and its doors are locked by Open Hands instead of a trick shot door.
 */
public enum Chapter {
	ONE(GameMode.CLASSIC, false, Suit.SPADES, Seating.of(0, 1, 3), 2, Twist.MOMENTUM),
	TWO(GameMode.HIGH_STAKES, false, Suit.DIAMONDS, Seating.of(4, 6, 7), 5, Twist.PICK_TRUMP),
	THREE(GameMode.POKER_FACE, true, Suit.HEARTS, Seating.of(9, 11, 5), 10, Twist.HANDS_WON),
	FOUR(GameMode.MARATHON, false, Suit.CLUBS, Seating.of(9, 10, 11), 8, Twist.WIDOW);

	public static final int CHAMPION_SEAT = 2;

	public final GameMode mode;
	public final boolean brokenTrumps;
	public final Suit emblem;
	public final Seating rivals;
	public final int championId;
	public final Twist twist;

	Chapter(GameMode mode, boolean brokenTrumps, Suit emblem, Seating rivals, int championId, Twist twist) {
		this.mode = mode;
		this.brokenTrumps = brokenTrumps;
		this.emblem = emblem;
		this.rivals = rivals;
		this.championId = championId;
		this.twist = twist;
	}

	private static final List<Door> SHOT_DOORS = List.of(Door.TABLE, Door.SHOTS, Door.FINAL, Door.DUEL),
			OPEN_HAND_DOORS = List.of(Door.FIRST, Door.SECOND, Door.SITTING, Door.DUEL);

	public boolean openHands() {
		return this == ONE;
	}

	public List<Door> doors() {
		return openHands() ? OPEN_HAND_DOORS : SHOT_DOORS;
	}

	public int number() {
		return ordinal() + 1;
	}

	public boolean upscale() {
		return ordinal() >= 2;
	}

	public boolean tipsInHall() {
		return this == ONE;
	}

	public RuleSet rules() {
		return mode.rules(RuleSet.STANDARD).withBrokenTrumps(brokenTrumps);
	}

	public RuleSet rules(Stage s) {
		if (s == Stage.DUEL) {
			RuleSet house = rules();
			return twist.apply(RuleSet.DUEL.withMomentum(false).withOrder(house.order).withBigBids(house.bigBids).withBlindBids(house.blindBids)
					.withBrokenTrumps(house.brokenTrumps));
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
		return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
	}
}
