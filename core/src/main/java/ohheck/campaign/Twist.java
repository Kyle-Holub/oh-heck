package ohheck.campaign;

import ohheck.rules.RuleSet;

/* The rule a chapter's champion brings to the final table and the duel. */
public enum Twist {
	MOMENTUM(RuleSet.Flag.MOMENTUM, "Momentum", "x2", "every third bid made in a row scores double."),
	PICK_TRUMP(RuleSet.Flag.PICK, "Dealer picks trump", "pick", "the dealer names each hand's trump suit before bidding."),
	FACE_VALUE(RuleSet.Flag.FACE, "Face value", "3 = 3", "a made bid scores the number you bid, a made zero scores 1 and a miss scores nothing. A tie for first plays on with one-card hands."),
	WIDOW(RuleSet.Flag.WIDOW, "The widow", "+1", "whoever made the highest bid last hand may swap a card for one of two set aside, the 'widow'.");

	private final RuleSet.Flag flag;
	public final String label, figure, line;

	Twist(RuleSet.Flag flag, String label, String figure, String line) {
		this.flag = flag;
		this.label = label;
		this.figure = figure;
		this.line = line;
	}

	public RuleSet apply(RuleSet r) {
		return r.with(flag, true);
	}
}
