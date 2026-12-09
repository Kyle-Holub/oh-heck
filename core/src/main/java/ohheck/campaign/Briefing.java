package ohheck.campaign;

import java.util.ArrayList;
import java.util.List;

import ohheck.players.Player;
import ohheck.rules.RuleSet;

/*
 * What a chapter, or a step of it, is about to ask of you, in words drawn from its rules and its players. A chapter's
 * briefings come in its intro, one at a time: the welcome on a first visit, the players' quirks and trick shots after
 * the first table won, the champion's rule at the trick shot door. They are pages in the tutorial's style, a picture
 * and a caption each, tapped through. A stage's briefing (the final table, the duel) shows its pages' pictures side
 * by side above their lines run together, with Play; the trick shot picker shows one card per shot. Chapter info
 * lists what sets the chapter apart, a page each, beside its players (the champion's rule only once learned).
 */
public record Briefing(String tag, Chapter chapter, String go, List<Briefing.Page> pages) {

	public enum Picture {
		CHAPTER, WIN, SHOTS, CHAMPION, SHORT_DECK, TWIST
	}

	public record Page(Picture picture, String heading, String line, String figure) {
	}

	public boolean isStage() {
		return go != null;
	}

	public boolean isInfo() {
		return tag.startsWith("info:");
	}

	public boolean picks() {
		return tag.startsWith("pick:");
	}

	public static String tavern(Chapter c) {
		String suit = c.emblem.name();
		return "The Tavern of " + suit.charAt(0) + suit.substring(1).toLowerCase();
	}

	public static Briefing info(Chapter c, boolean ruleKnown) {
		RuleSet r = c.rules(), duel = c.rules(Stage.DUEL);
		Player champion = c.champion();
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.CHAPTER, c.mode.label + " Oh Heck", r.numberOfHands() + " hands of " + r.order.label(r.mostCards)
				+ " cards. A made bid scores " + scoring(r) + "; a missed one loses " + r.perTrickOff() + " a trick.", ""));
		if (r.blindBids) {
			p.add(new Page(Picture.CHAPTER, "Blind bids", "Bids are made unseen and shown together, and the dealer has no limit.", ""));
		}
		if (r.brokenTrumps) {
			p.add(new Page(Picture.CHAPTER, "Trumps must be broken", "No trump may be led until one has been played on another suit.", ""));
		}
		if (r.countsBags()) {
			p.add(new Page(Picture.CHAPTER, "Bags", "A trick over your bid scores nothing but is a bag. Every " + RuleSet.BAG_LIMIT
					+ "th bag costs " + r.bagPenalty() + ".", ""));
		}
		p.add(new Page(Picture.TWIST, ruleKnown ? champion.name + "'s rule: " + c.twist.label : champion.name + "'s rule",
				ruleKnown ? "At the final table and in the duel, " + c.twist.line : "Learned at the trick shot door.", ""));
		p.add(new Page(Picture.SHORT_DECK, "The duel", "One on one with " + champion.name + ": nine to ace, " + duel.numberOfHands()
				+ " hands of 1 to " + duel.mostCards + " cards.", ""));
		return new Briefing("info:chapter", c, null, p);
	}

	public static Briefing chapter(Chapter c) {
		RuleSet r = c.rules();
		String tavern = tavern(c);
		Page welcome = new Page(Picture.CHAPTER, tavern,
				"Welcome to t" + tavern.substring(1) + ". Here, " + c.mode.label + " Oh Heck is played: hands of " + r.order.label(r.mostCards)
						+ " cards, where a made bid scores " + scoring(r) + "." + houseExtras(r),
				c.mode.label);
		return new Briefing("brief:chapter", c, null, List.of(welcome));
	}

	public static Briefing tableWon(Chapter c) {
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.WIN, "Well played",
				"Congrats on winning your first game here. Each player has their own quirks: find them in Chapter info, and use them"
						+ " against them.",
				"1st"));
		p.add(new Page(Picture.SHOTS, "Trick shots", "Trick shots are set hands, played face up, that ready you for the champion. Each one"
				+ " teaches a move to use against him at the final table and in the duel.", TrickShots.of(c).size() + " shots"));
		return new Briefing("brief:won", c, null, p);
	}

	public static Briefing championsRule(Chapter c) {
		Player champion = c.champion();
		Page rule = new Page(Picture.TWIST, champion.name + "'s rule: " + c.twist.label,
				"At the final table and in the duel, " + champion.name + " brings his own rule: " + c.twist.line, c.twist.figure);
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
		p.add(new Page(Picture.WIN, "To win", "Finish first to earn your duel with " + champion.name + ".", "1st"));
		return new Briefing("brief:final", c, "Play", p);
	}

	public static Briefing duel(Chapter c) {
		Player champion = c.champion();
		RuleSet r = c.rules(Stage.DUEL);
		List<Page> p = new ArrayList<Page>();
		p.add(new Page(Picture.CHAMPION, "Duel: " + champion.name, champion.trait, champion.name));
		p.add(new Page(Picture.SHORT_DECK, "A short deck", "Nine to ace, " + r.numberOfHands() + " hands of 1 to " + r.mostCards
				+ " cards" + (r.bigBids ? ", big bids" : "") + (r.blindBids ? ", blind bids" : "")
				+ (r.brokenTrumps ? ", trumps must be broken" : "") + ".", "9-A"));
		p.add(new Page(Picture.TWIST, c.twist.label, capital(c.twist.line), c.twist.figure));
		p.add(new Page(Picture.WIN, "To win", "Win to clear the chapter.", "1st"));
		return new Briefing("brief:duel", c, "Play", p);
	}

	private static String houseExtras(RuleSet r) {
		if (r.blindBids && r.brokenTrumps) {
			return " Blind bids; trumps must be broken.";
		}
		if (r.blindBids) {
			return " Bids are blind.";
		}
		if (r.brokenTrumps) {
			return " Trumps must be broken.";
		}
		return r.countsBags() ? " Tricks over a bid are bags." : "";
	}

	private static String scoring(RuleSet r) {
		return r.bigBids ? r.made() + " plus a bonus that grows with the bid" : r.made() + " plus " + r.perTrickBid() + " per trick";
	}

	private static String capital(String s) {
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

}
