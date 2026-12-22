package ohheck.campaign;

import ohheck.rules.RuleSet;

/* The rule a chapter's champion brings to the final table and the duel. */
public enum Twist {
	MOMENTUM("Momentum", "x2", "make three bids in a row and the third scores double, then the count starts again."),
	PICK_TRUMP("Dealer picks trump", "pick", "the dealer names each hand's trump suit before bidding."),
	HANDS_WON("Hands won", "1-0", "a made bid scores 1 point and a missed one scores nothing. A tie for first plays on with one-card hands."),
	WIDOW("The widow", "+1", "whoever made the highest bid last hand may swap a card for one of two set aside, the 'widow'.");

	public final String label, figure, line;

	Twist(String label, String figure, String line) {
		this.label = label;
		this.figure = figure;
		this.line = line;
	}

	public RuleSet apply(RuleSet r) {
		return switch (this) {
		case MOMENTUM -> r.withMomentum(true);
		case PICK_TRUMP -> r.withPickTrump(true);
		case HANDS_WON -> r.withHandsWon(true);
		case WIDOW -> r.withWidow(true);
		};
	}
}
