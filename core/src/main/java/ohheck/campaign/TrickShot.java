package ohheck.campaign;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ohheck.players.Bot;
import ohheck.players.Player;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Opening;
import ohheck.rules.Move;
import ohheck.rules.RuleSet;
import ohheck.rules.TableView;

/*
 * A hand-built puzzle that teaches one thing about its chapter: every hand face up, a fixed deal under the chapter's
 * final-table rules (its house rules and its champion's twist), and a goal you can reach with the right line of play.
 * The chapter's champion and rivals sit in the final table's seats, named, and play their own habits at a Normal
 * player's strength, so the same moves always meet the same replies. A shot can open mid-game (an opening: streaks,
 * last hand's top bidder, the widow's two cards, sudden death). The others' bids are written; yours is written too
 * unless it's yours to choose (written as -1). Hands are written seat by seat from you, clockwise. The lesson is
 * shown before the shot, and again if it's missed. In chapter 1 each shot is an Open Hand: the lock on a door of
 * the hall, which opens once it is solved.
 */
public final class TrickShot {

	public enum Goal {
		MAKE_IT("Make your bid exactly"), SET_THEM("Make your bid and set %s"), CHOOSE_THE_BID("Choose a bid you can make"),
		NAME_THE_TRUMP("Name the trump, then make your bid"), MEND_THE_HAND("Swap with the widow, then make your bid"),
		SUDDEN_DEATH("Sudden death: choose a bid you can make");

		private final String text;

		Goal(String text) {
			this.text = text;
		}
	}

	public final String id, title;
	public final Chapter chapter;
	public final Goal goal;
	private int rival = -1;
	private String lesson = "";
	private String trump;
	private String[] hands;
	private int dealer;
	private int[] bids;
	private Opening opening;
	private Door opens;

	TrickShot(String id, String title, Chapter chapter, Goal goal) {
		this.id = id;
		this.title = title;
		this.chapter = chapter;
		this.goal = goal;
	}

	TrickShot against(int rivalSeat) {
		rival = rivalSeat;
		return this;
	}

	TrickShot dealt(String trumpCard, int dealerSeat, int[] writtenBids, Opening start, String... seatHands) {
		trump = trumpCard;
		dealer = dealerSeat;
		bids = writtenBids;
		opening = start;
		hands = seatHands;
		return this;
	}

	TrickShot teaching(String text) {
		lesson = text;
		return this;
	}

	TrickShot locking(Door door) {
		opens = door;
		return this;
	}

	public Door opens() {
		return opens;
	}

	public boolean openHand() {
		return opens != null;
	}

	public String lesson() {
		return lesson;
	}

	public String goalText() {
		return String.format(goal.text, rival >= 0 ? player(rival).name : "");
	}

	public RuleSet rules() {
		return chapter.rules(Stage.FINAL);
	}

	public Seating seating() {
		return chapter.seating(Stage.FINAL);
	}

	public Player player(int seat) {
		return seating().at(seat);
	}

	public int bid(int seat) {
		return bids[seat];
	}

	public Match deal() {
		List<List<Card>> dealt = new ArrayList<List<Card>>();
		for (String hand : hands) {
			dealt.add(Card.list(hand));
		}
		return opening.start(rules(), dealer, dealt, trump == null ? null : Card.parse(trump));
	}

	public Match replay(List<Move> yours) {
		Match m = deal();
		Bot[] bots = bots();
		int next = 0;
		while (!over(m)) {
			int seat = m.currentSeat();
			boolean written = m.phase() == Match.Phase.BIDDING && bid(seat) >= 0;
			if (seat == Seating.YOU && !written) {
				if (next == yours.size()) {
					return m;
				}
				m.apply(yours.get(next++));
			} else {
				m.apply(seat == Seating.YOU ? new Move.Bid(seat, bid(seat)) : bots[seat].chooseMove(m.view(seat)));
			}
		}
		return m;
	}

	public static boolean over(Match m) {
		return m.phase() == Match.Phase.HAND_OVER || m.phase() == Match.Phase.GAME_OVER;
	}

	public Bot[] bots() {
		Bot[] bots = new Bot[Seating.SEATS];
		for (int seat = 1; seat < Seating.SEATS; seat++) {
			bots[seat] = new Written(bids[seat], player(seat).habitBot(new Random(seat)));
		}
		return bots;
	}

	private record Written(int bid, Bot habit) implements Bot {
		@Override
		public Move chooseMove(TableView v) {
			return v.bidding() && bid >= 0 ? new Move.Bid(v.seat(), bid) : habit.chooseMove(v);
		}

		@Override
		public int chooseBid(TableView v) {
			return bid >= 0 ? bid : habit.chooseBid(v);
		}

		@Override
		public Card choosePlay(TableView v) {
			return habit.choosePlay(v);
		}
	}

	public boolean reached(Match m) {
		return m.madeBid(Seating.YOU) && (goal != Goal.SET_THEM || !m.madeBid(rival));
	}
}
