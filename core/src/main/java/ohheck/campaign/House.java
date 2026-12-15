package ohheck.campaign;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import ohheck.rules.GameMode;
import ohheck.rules.RuleSet;

/*
 * A tavern's house rules for its notice board: the basics (hands and scoring) at every tavern, then only the finer
 * points it plays otherwise than Classic, each row a quirk when it reads otherwise than Classic's. The champion's
 * rule is sealed until Table 2, the first door it is played behind, is reached.
 */
public final class House {

	public enum Mark {
		USUAL, QUIRK, SEALED
	}

	public record Rule(String label, String value, Mark mark) {
	}

	private record Row(String label, Function<RuleSet, String> value) {
	}

	private static final String SEALED = "Revealed when Table 2 opens";

	private static final List<Row> BASICS = List.of(
			new Row("Hands", r -> r.numberOfHands() + " hands of " + r.order.label(r.mostCards) + " cards"),
			new Row("Scoring", House::scoring));

	private static final List<Row> FINER_POINTS = List.of(
			new Row("Bidding", r -> r.blindBids ? "Blind, shown at once; dealer free" : "In turn; the dealer can't make bids add up"),
			new Row("Trumps", r -> r.brokenTrumps ? "Led only once broken" : "Lead them any time"),
			new Row("Bags", r -> r.countsBags() ? "Every " + RuleSet.BAG_LIMIT + "th bag costs " + r.bagPenalty() : "Not counted"));

	private House() {
	}

	public static List<Rule> posted(Chapter c) {
		List<Rule> rules = new ArrayList<Rule>();
		for (Row row : BASICS) {
			rules.add(rule(row, c));
		}
		for (Row row : FINER_POINTS) {
			Rule rule = rule(row, c);
			if (rule.mark() == Mark.QUIRK) {
				rules.add(rule);
			}
		}
		return rules;
	}

	private static Rule rule(Row row, Chapter c) {
		String value = row.value().apply(c.rules());
		boolean classic = value.equals(row.value().apply(GameMode.CLASSIC.rules(RuleSet.STANDARD)));
		return new Rule(row.label(), value, classic ? Mark.USUAL : Mark.QUIRK);
	}

	public static Rule championsRule(Chapter c, Campaign progress) {
		return championsRule(c, progress.ready(c, Door.SECOND));
	}

	private static Rule championsRule(Chapter c, boolean known) {
		String line = c.twist.line;
		return known ? new Rule("Champion's rule", c.twist.label + ": " + line.substring(0, line.length() - 1), Mark.QUIRK)
				: new Rule("Champion's rule", SEALED, Mark.SEALED);
	}

	private static String scoring(RuleSet r) {
		String made = r.bigBids ? r.made() + " + a bonus growing with the bid" : r.made() + " + " + r.perTrickBid() + " a trick";
		return "Made: " + made + ". Missed: -" + r.perTrickOff() + " a trick";
	}
}
