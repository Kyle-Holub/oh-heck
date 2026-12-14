package ohheck.campaign;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import ohheck.rules.GameMode;
import ohheck.rules.RuleSet;

/*
 * A tavern's house rules for Chapter info: the same rows in the same order for every chapter, each a quirk when it
 * reads otherwise than Classic's; the basics (hands, bidding, scoring) are what a short list needs. The champion's
 * rule is sealed until the first door it is played behind is reached: the final table, or in chapter 1 Table 2.
 */
public final class House {

	public enum Mark {
		USUAL, QUIRK, SEALED
	}

	public record Rule(String label, String value, Mark mark) {
	}

	private record Row(String label, Function<RuleSet, String> value) {
	}


	private static final String SEALED_TILL_FINAL = "Revealed when the final table opens", SEALED_TILL_SECOND = "Revealed when Table 2 opens";

	private static final List<Row> BASICS = List.of(
			new Row("Hands", r -> r.numberOfHands() + " hands of " + r.order.label(r.mostCards) + " cards"),
			new Row("Bidding", r -> r.blindBids ? "Blind: bids are shown together, and the dealer is free" : "In turn; the dealer can't make bids add up"),
			new Row("Scoring", House::scoring));

	private static final List<Row> FINER_POINTS = List.of(
			new Row("Trumps", r -> r.brokenTrumps ? "Not led until one is played on another suit" : "Lead them any time"),
			new Row("Bags", r -> r.countsBags() ? "Every " + RuleSet.BAG_LIMIT + "th bag costs " + r.bagPenalty() : "Not counted"));

	private House() {
	}

	public static List<Rule> of(Chapter c, Campaign progress) {
		List<Rule> rules = basics(c);
		add(rules, FINER_POINTS, c);
		rules.add(championsRule(c, progress));
		RuleSet duel = c.rules(Stage.DUEL);
		rules.add(new Rule("Showdown", c.champion().name + ": nine to ace, " + duel.numberOfHands() + " hands of " + duel.order.label(duel.mostCards), Mark.USUAL));
		return rules;
	}

	public static List<Rule> basics(Chapter c) {
		List<Rule> rules = new ArrayList<Rule>();
		add(rules, BASICS, c);
		return rules;
	}

	private static void add(List<Rule> rules, List<Row> rows, Chapter c) {
		RuleSet r = c.rules(), classic = GameMode.CLASSIC.rules(RuleSet.STANDARD);
		for (Row row : rows) {
			String value = row.value().apply(r);
			rules.add(new Rule(row.label(), value, value.equals(row.value().apply(classic)) ? Mark.USUAL : Mark.QUIRK));
		}
	}

	public static Rule championsRule(Chapter c, Campaign progress) {
		return championsRule(c, progress.ready(c, rulesDoor(c)));
	}

	private static Door rulesDoor(Chapter c) {
		return c.openHands() ? Door.SECOND : Door.FINAL;
	}

	private static Rule championsRule(Chapter c, boolean known) {
		String line = c.twist.line;
		return known ? new Rule("Champion's rule", c.twist.label + ": " + line.substring(0, line.length() - 1), Mark.QUIRK)
				: new Rule("Champion's rule", sealedTill(c), Mark.SEALED);
	}

	private static String sealedTill(Chapter c) {
		return c.openHands() ? SEALED_TILL_SECOND : SEALED_TILL_FINAL;
	}

	private static String scoring(RuleSet r) {
		String made = r.bigBids ? r.made() + " + a bonus growing with the bid" : r.made() + " + " + r.perTrickBid() + " a trick";
		return "Made: " + made + ". Missed: -" + r.perTrickOff() + " a trick";
	}
}
