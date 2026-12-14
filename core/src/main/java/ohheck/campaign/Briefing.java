package ohheck.campaign;

import java.util.ArrayList;
import java.util.List;

import ohheck.players.Player;
import ohheck.rules.RuleSet;

/*
 * What a chapter, or a step of it, is about to ask of you, in words drawn from its rules and its players. A chapter's
 * briefings come in its intro, one at a time: the welcome and a pointer to Chapter info on a first visit (in chapter 1
 * the notice board and how seals are won), the players' quirks and Open Hands after the first table, the champion's rule at the trick shot door. They
 * are pages in the tutorial's style, a picture and a caption each, tapped through. A stage's briefing (an Open Hand,
 * Table 2 and the final table with their challenges, the duel) shows its pages' pictures side by side above their lines run together,
 * with Play; the trick shot picker shows one card per shot.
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

	public boolean picks() {
		return tag.startsWith("pick:");
	}

	public static String tavern(Chapter c) {
		String suit = c.emblem.name();
		return "The Tavern of " + suit.charAt(0) + suit.substring(1).toLowerCase();
	}

	public static Briefing chapter(Chapter c) {
		String tavern = tavern(c);
		Page welcome = new Page(Picture.CHAPTER, tavern, "Welcome to t" + tavern.substring(1) + ". Here " + c.mode.label + " Oh Heck is played.",
				c.mode.label);
		Page seals = new Page(Picture.WIN, "Seals", "Each table earns seals by your place, 3 for 1st, 2 for 2nd, 1 for 3rd, and one for its challenge. "
				+ Campaign.SHOWDOWN_SEALS + " seals open the showdown.", "3");
		Page info = new Page(Picture.INFO, "Chapter info", "Check the info panel for game details and brush up on the tavern's playstyles.",
				"");
		Page board = new Page(Picture.INFO, "The notice board", "This is the notice board: the house rules, the regulars and the puzzles."
				+ " Tap the arrow, or swipe, to face the doors.", "");
		return new Briefing("brief:chapter", c, null, c.openHands() ? List.of(welcome, seals, board) : List.of(welcome, info));
	}

	public static Briefing tableWon(Chapter c) {
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.WIN, "Well played",
				"First table done. Each player has their own quirks: read them on the notice board, and use them against them.", "1st"));
		p.add(new Page(Picture.SHOTS, "Open Hands", "The notice board's Open Hands are open now: set hands, played face up, each"
				+ " teaching a move and worth a seal.", ""));
		return new Briefing("brief:won", c, null, p);
	}

	public static Briefing openHand(TrickShot shot) {
		Page hand = new Page(Picture.SHOTS, "Open Hand: " + shot.title, shot.lesson(), shot.title);
		Page seal = new Page(Picture.WIN, "A seal", "Solve it for a seal toward the showdown.", "+1");
		return new Briefing("brief:puzzle", shot.chapter, "Play", List.of(hand, seal));
	}

	public static Briefing secondTable(Chapter c) {
		Page rule = new Page(Picture.TWIST, "Table 2", "The regulars play " + c.champion().name + "'s rule: " + c.twist.line, c.twist.figure);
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

	public static Briefing championsRule(Chapter c) {
		Player champion = c.champion();
		Page rule = new Page(Picture.TWIST, champion.name + "'s rule: " + c.twist.label,
				"At the final table and in the showdown, " + champion.name + " brings his own rule: " + c.twist.line, c.twist.figure);
		return new Briefing("brief:rule", c, null, List.of(rule));
	}

	public static Briefing shots(Chapter c, Campaign progress) {
		List<Page> p = new ArrayList<Page>();
		for (TrickShot s : TrickShots.of(c)) {
			p.add(new Page(progress.solved(s.id) ? Picture.WIN : Picture.SHOTS, "Trick shots", "Tap a shot to play it.", s.title));
		}
		return new Briefing("pick:shots", c, null, p);
	}

	public static Briefing finalTable(Chapter c) {
		Player champion = c.champion();
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.CHAMPION, "The final table",
				champion.name + " takes " + c.leaving().name + "'s seat for a full game with " + c.rivals.at(1).name + " and "
						+ c.rivals.at(3).name + ".",
				champion.name));
		p.add(new Page(Picture.TWIST, c.twist.label, champion.name + "'s rule: " + c.twist.line, c.twist.figure));
		if (c.openHands() && FinalThree.PLAYED) {
			p.add(new Page(Picture.WIN, "Last place leaves", "Last place leaves, " + champion.name
					+ " too, and three play on. Finish last yourself and you start again.", "4th"));
			addChallenge(p, c, Stage.FINAL);
		} else if (c.openHands()) {
			p.add(new Page(Picture.WIN, "The way on", "Play it through, and with " + Campaign.SHOWDOWN_SEALS + " seals the showdown with "
					+ champion.name + " opens.", "1st"));
			addChallenge(p, c, Stage.FINAL);
		} else {
			p.add(new Page(Picture.WIN, "To win", "Finish first to earn your showdown with " + champion.name + ".", "1st"));
		}
		return new Briefing("brief:final", c, "Play", p);
	}

	public static Briefing duel(Chapter c) {
		Player champion = c.champion();
		RuleSet r = c.rules(Stage.DUEL);
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.CHAMPION, "Showdown: " + champion.name, champion.trait, champion.name));
		p.add(new Page(Picture.SHORT_DECK, "A short deck", "Nine to ace, " + r.numberOfHands() + " hands of 1 to " + r.mostCards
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
