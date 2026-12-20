package ohheck.campaign;

/* A feat worth a badge in the Hall of Fame. Beating a chapter's champion earns that champion's badge too, read from the chapter. */
public enum Badge {
	FIRST_DUEL("First Showdown", "Win a showdown"),
	CLEAN_SWEEP("Clean Sweep", "Make every bid in a game"),
	BIG_SPENDER("Big Spender", "Make a bid of 5 or more in a game with big bids"),
	POKER_FACE("Poker Face", "Win a blind-bid game and make every bid"),
	MARATHONER("Marathoner", "Finish a Marathon");

	public final String title, how;

	Badge(String title, String how) {
		this.title = title;
		this.how = how;
	}
}
