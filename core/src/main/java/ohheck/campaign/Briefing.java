package ohheck.campaign;

import java.util.ArrayList;
import java.util.List;

import ohheck.players.Player;
import ohheck.rules.RuleSet;

/*
 * What a chapter, or a step of it, is about to ask of you, in words drawn from its rules and its players. A chapter's
 * briefings come in its intro, one at a time: the welcome, how seals are won and the notice board (from chapter 2 on,
 * the rows it marks in red) on a first visit, and after chapter 1's first table the players' quirks and Flourishes. They are pages in the tutorial's style, a picture and a
 * caption each, tapped through. A stage's briefing (a Flourish, Table 2 and the final table with their challenges,
 * the duel) shows its pages' pictures side by side above their lines run together, with Play.
 */
public record Briefing(String tag, Chapter chapter, String go, List<Briefing.Page> pages) {

	public enum Picture {
		CHAPTER, WIN, SHOTS, CHAMPION, SHORT_DECK, TWIST, INFO, CHALLENGE
	}

	public record Page(Picture picture, String heading, String line, String figure) {
	}

	public boolean isStage() {
		return go != null;
	}

	public static String tavern(Chapter c) {
		String suit = c.emblem.name();
		return "The Tavern of " + suit.charAt(0) + suit.substring(1).toLowerCase();
	}

	public static Briefing chapter(Chapter c) {
		String tavern = tavern(c);
		Page welcome = new Page(Picture.CHAPTER, tavern, "Welcome to t" + tavern.substring(1) + ", where " + c.mode.label + " Oh Heck is played.",
				c.mode.label);
		Page seals = new Page(Picture.WIN, "Seals", "Each table earns 'seals' for your place: 3 for 1st, 2 for 2nd, 1 for 3rd, and 1 more for its"
				+ " challenge. Play the final table and collect " + Campaign.SHOWDOWN_SEALS + " seals to open the showdown.", "3");
		Page board = new Page(Picture.INFO, "The notice board", boardLine(c) + " Tap the arrow or swipe to face the doors.", "");
		return new Briefing("brief:chapter", c, null, List.of(welcome, seals, board));
	}

	private static String boardLine(Chapter c) {
		if (c == Chapter.ONE) {
			return "This is the notice board, with the house rules and the players you'll face.";
		}
		List<String> quirks = House.posted(c).stream().filter(r -> r.mark() == House.Mark.QUIRK).map(House.Rule::label).toList();
		return "The notice board marks in red what this tavern plays otherwise: " + String.join(" and ", quirks) + ".";
	}

	public static Briefing tableWon(Chapter c) {
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.WIN, "Habits", "First table done. Every player has a 'habit', a way they like to play. Win two games"
				+ " against someone and the roster notes theirs.", "1st"));
		p.add(new Page(Picture.SHOTS, "Flourishes", "Two 'Flourishes' are now open on the notice board: hands dealt in advance and played"
				+ " face up, each teaching one move and worth a seal. Two more open after Table 2.", ""));
		return new Briefing("brief:won", c, null, p);
	}

	public static Briefing openHand(TrickShot shot) {
		Page hand = new Page(Picture.SHOTS, "Flourish: " + shot.title, shot.lesson(), shot.title);
		Page seal = new Page(Picture.WIN, "A seal", "Solve it for a seal toward the showdown.", "+1");
		return new Briefing("brief:puzzle", shot.chapter, "Play", List.of(hand, seal));
	}

	public static Briefing secondTable(Chapter c) {
		Page rule = new Page(Picture.TWIST, "Table 2", c.champion().name + "'s rule here is " + c.twist.label + ": " + c.twist.line, c.twist.figure);
		List<Page> p = new ArrayList<Page>(List.of(rule));
		addChallenge(p, c, Stage.SECOND);
		return new Briefing("brief:second", c, "Play", p);
	}

	private static void addChallenge(List<Page> pages, Chapter c, Stage s) {
		TableChallenge t = TableChallenge.at(c, s);
		if (t != null) {
			String goal = t.goal(c);
			pages.add(new Page(Picture.CHALLENGE, "Challenge", "Challenge: " + Character.toLowerCase(goal.charAt(0)) + goal.substring(1)
					+ " here for an extra seal.", goal));
		}
	}

	public static Briefing finalTable(Chapter c) {
		Player champion = c.champion();
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.CHAMPION, "The final table",
				champion.name + " takes " + c.leaving().name + "'s seat for a full game with " + c.rivals.at(1).name + " and "
						+ c.rivals.at(3).name + ".",
				champion.name));
		p.add(new Page(Picture.TWIST, c.twist.label, champion.name + "'s rule: " + c.twist.line, c.twist.figure));
		if (FinalThree.PLAYED) {
			p.add(new Page(Picture.WIN, "Last place leaves", "Last place leaves, " + champion.name
					+ " too, and three play on. Finish last yourself and you start again.", "4th"));
			addChallenge(p, c, Stage.FINAL);
		} else {
			p.add(new Page(Picture.WIN, "The way on", "Once you've played this game and have " + Campaign.SHOWDOWN_SEALS
					+ " seals, the showdown with " + champion.name + " opens.", "1st"));
			addChallenge(p, c, Stage.FINAL);
		}
		return new Briefing("brief:final", c, "Play", p);
	}

	public static Briefing duel(Chapter c) {
		Player champion = c.champion();
		RuleSet r = c.rules(Stage.DUEL);
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.CHAMPION, "Showdown: " + champion.name, champion.trait, champion.name));
		p.add(new Page(Picture.SHORT_DECK, "A short deck", "The deck runs only from 9 up to ace, over " + r.numberOfHands() + " hands of 1 to " + r.mostCards
				+ " cards" + (r.bigBids ? ", big bids" : "") + (r.blindBids ? ", blind bids" : "")
				+ (r.brokenTrumps ? ", trumps must be broken" : "") + ".", "9-A"));
		p.add(new Page(Picture.TWIST, c.twist.label, capital(c.twist.line), c.twist.figure));
		p.add(new Page(Picture.WIN, "To win", "Win to clear the chapter.", "1st"));
		return new Briefing("brief:duel", c, "Play", p);
	}

	private static String capital(String s) {
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

}
