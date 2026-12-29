package ohheck.campaign;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import ohheck.players.Player;
import ohheck.rules.HandOrder;
import ohheck.rules.RuleSet;

/*
 * What a chapter, or a step of it, is about to ask of you, in words drawn from its rules and its players. Chapter 1
 * explains everything; later chapters brief only what's new: the tavern with its red rows, the champion's rule at
 * Table 2, the champion at the showdown and each Flourish's lesson. A chapter's intro pages come one at a time, tapped
 * through, a picture and a caption each. A stage's briefing shows its pages' pictures side by side above their lines
 * run together, with Play; a stage with nothing new has no pages and opens straight away.
 */
public record Briefing(String tag, Chapter chapter, String go, List<Briefing.Page> pages) {

	public enum Picture {
		CHAPTER, WIN, SHOTS, CHAMPION, KEEP, TWIST, INFO, CHALLENGE, RULE, HABIT, ENVELOPE
	}

	public record Page(Picture picture, String heading, String line, String figure) {
	}

	public boolean isStage() {
		return go != null;
	}

	public static String tavern(Chapter c) {
		String suit = c.emblem.name();
		return "The Tavern of " + suit.charAt(0) + suit.substring(1).toLowerCase(Locale.US);
	}

	public static Briefing chapter(Chapter c) {
		String tavern = tavern(c);
		String welcome = "Welcome to t" + tavern.substring(1) + ", where " + c.mode.label + " Oh Heck is played.";
		if (c != Chapter.ONE) {
			Page red = new Page(Picture.INFO, "In red on the board", redLine(c.rules()), "");
			return new Briefing("brief:chapter", c, null, List.of(new Page(Picture.CHAPTER, tavern, welcome, c.mode.label), red));
		}
		Page seals = new Page(Picture.WIN, "Seals", "Each table earns 'seals' for your place: 3 for 1st, 2 for 2nd, 1 for 3rd, and 1 more for its"
				+ " 'dare', an extra goal. Play the final table and collect " + Campaign.SHOWDOWN_SEALS + " seals to open the showdown.", "3");
		Page board = new Page(Picture.INFO, "The notice board", "This is the notice board, with the house rules and the players you'll face."
				+ " Tap the arrow or swipe to face the doors.", "");
		return new Briefing("brief:chapter", c, null, List.of(new Page(Picture.CHAPTER, tavern, welcome, c.mode.label), seals, board));
	}

	private static String redLine(RuleSet r) {
		List<String> s = new ArrayList<String>();
		if (r.bigBids) {
			s.add("A made bid scores " + r.made() + " plus a bonus that doubles with each trick you bid, so a bid of 1 scores " + r.score(1, 1)
					+ ", 2 scores " + r.score(2, 2) + " and 3 scores " + r.score(3, 3) + ".");
		}
		if (r.blindBids) {
			s.add("Everyone bids at once, with no one seeing another's bid, and the dealer may bid anything.");
		}
		if (r.brokenTrumps) {
			s.add("No one can lead a trump until one is played on another suit.");
		}
		if (r.order == HandOrder.UP_AND_DOWN) {
			s.add("A game runs " + r.numberOfHands() + " hands, from 1 card up to " + r.mostCards + " and back down.");
		}
		if (r.countsBags()) {
			s.add("Taking more tricks than you bid scores nothing, and each extra trick is a 'bag'. Every " + RuleSet.BAG_LIMIT + "th bag costs "
					+ r.bagPenalty() + ".");
		}
		return String.join(" ", s);
	}

	public static Briefing tableWon(Chapter c) {
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.WIN, "Habits", "First table done. Every player has a 'habit', a way they like to play. Win two games"
				+ " against someone and the roster notes theirs.", "1st"));
		p.add(new Page(Picture.SHOTS, "Flourishes", "Two 'Flourishes' are now open on the notice board: hands dealt in advance and played"
				+ " face up, each teaching one move and worth a seal. Two more open after Table 2.", ""));
		return new Briefing("brief:won", c, null, p);
	}

	public static Briefing boardNews(Chapter c, boolean rule, List<Player> habits, boolean envelope) {
		String champion = c.champion().name;
		List<Page> p = new ArrayList<Page>();
		if (rule) {
			p.add(new Page(Picture.RULE, "Champion's rule", champion + " has pinned up his rule, " + c.twist.label
					+ ". From Table 2 on, every game here plays it.", ""));
		}
		if (habits.size() == 1) {
			p.add(new Page(Picture.HABIT, "Habit", "You've beaten " + habits.get(0).name
					+ " twice, so his habit is circled on the roster. Tap his name to read it in full.", ""));
		} else if (!habits.isEmpty()) {
			p.add(new Page(Picture.HABIT, "Habits", "You've beaten " + names(habits)
					+ " twice each, so their habits are circled on the roster. Tap a name to read one in full.", ""));
		}
		if (envelope) {
			p.add(new Page(Picture.ENVELOPE, "Champion's habit", "An envelope from an unknown sender has been delivered to you prior to the showdown,"
					+ " containing the champion's habit.", ""));
		}
		return new Briefing("brief:news", c, null, p);
	}

	private static String names(List<Player> players) {
		List<String> names = players.stream().map(pl -> pl.name).collect(Collectors.toList());
		return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.get(names.size() - 1);
	}

	public static Briefing openHand(TrickShot shot) {
		Page hand = new Page(Picture.SHOTS, "Flourish: " + shot.title, shot.lesson(), shot.title);
		if (shot.chapter != Chapter.ONE) {
			return new Briefing("brief:puzzle", shot.chapter, "Play", List.of(hand));
		}
		Page seal = new Page(Picture.WIN, "A seal", "Solve it for a seal toward the showdown.", "+1");
		return new Briefing("brief:puzzle", shot.chapter, "Play", List.of(hand, seal));
	}

	public static Briefing secondTable(Chapter c) {
		Page rule = new Page(Picture.TWIST, "Table 2", c.champion().name + "'s rule here is " + c.twist.label + ": " + c.twist.line, c.twist.figure);
		List<Page> p = new ArrayList<Page>(List.of(rule));
		if (c == Chapter.ONE) {
			addChallenge(p, c, Stage.SECOND);
		}
		return new Briefing("brief:second", c, "Play", p);
	}

	private static void addChallenge(List<Page> pages, Chapter c, Stage s) {
		TableChallenge t = TableChallenge.at(c, s);
		if (t != null) {
			String goal = t.goal();
			pages.add(new Page(Picture.CHALLENGE, "Dare", "Dare: " + Character.toLowerCase(goal.charAt(0)) + goal.substring(1)
					+ " here for an extra seal.", goal));
		}
	}

	public static Briefing finalTable(Chapter c) {
		Player champion = c.champion();
		List<Page> p = new ArrayList<Page>();
		if (c != Chapter.ONE) {
			return new Briefing("brief:final", c, "Play", p);
		}
		p.add(new Page(Picture.CHAMPION, "The final table",
				champion.name + " takes " + c.leaving().name + "'s place for a full game with " + c.rivals.at(1).name + " and "
						+ c.rivals.at(3).name + ".",
				champion.name));
		p.add(new Page(Picture.TWIST, c.twist.label, champion.name + "'s rule: " + c.twist.line, c.twist.figure));
		if (FinalThree.PLAYED) {
			p.add(new Page(Picture.WIN, "Last place leaves", "Last place leaves, " + champion.name
					+ " too, and three play on. Finish last yourself and you start again.", "4th"));
		} else {
			p.add(new Page(Picture.WIN, "The way on", "Once you've played this game and have " + Campaign.SHOWDOWN_SEALS
					+ " seals, the showdown with " + champion.name + " opens.", "1st"));
		}
		addChallenge(p, c, Stage.FINAL);
		return new Briefing("brief:final", c, "Play", p);
	}

	public static Briefing duel(Chapter c) {
		Player champion = c.champion();
		RuleSet r = c.rules(Stage.DUEL);
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.CHAMPION, "Showdown: " + champion.name, champion.trait, champion.name));
		if (c != Chapter.ONE) {
			return new Briefing("brief:duel", c, "Play", p);
		}
		p.add(new Page(Picture.KEEP, "Keep or refuse", "You build each hand a card at a time. Keep the card you're shown, or refuse it and take the next one unseen. There are "
				+ r.numberOfHands() + " hands, of 1 to " + r.mostCards + " cards.", "?"));
		p.add(new Page(Picture.TWIST, c.twist.label, capital(c.twist.line), c.twist.figure));
		p.add(new Page(Picture.WIN, "To win", "Win to clear the chapter.", "1st"));
		return new Briefing("brief:duel", c, "Play", p);
	}

	private static String capital(String s) {
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

}
