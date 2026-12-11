package ohheck.records;

import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.rules.GameMode;
import ohheck.rules.RuleSet;

/*
 * One finished game in the log: when, where (a campaign chapter and stage, or neither for a custom game), the rules,
 * your level, who sat with you, every seat's final score (yours first), and your bid and tricks in each hand. Saved
 * as one line of space-separated fields in that order; a custom game writes "-" for its chapter and stage, and each
 * hand is written bid/tricks.
 */
public record LoggedGame(String date, Chapter chapter, Stage stage, RuleSet rules, Difficulty level, Seating rivals, int[] scores,
		int[] bids, int[] tricks) {

	private static final String NONE = "-";
	private static final int FIELDS = 8;

	public boolean campaign() {
		return chapter != null;
	}

	public boolean duel() {
		return stage == Stage.DUEL;
	}

	public GameMode mode() {
		return GameMode.of(rules);
	}

	public int score() {
		return scores[Seating.YOU];
	}

	public int place() {
		return place(Seating.YOU);
	}

	public int place(int seat) {
		int place = 1;
		for (int s : scores) {
			place += s > scores[seat] ? 1 : 0;
		}
		return place;
	}

	public boolean won() {
		return place() == 1;
	}

	public int hands() {
		return bids.length;
	}

	public boolean sameList(LoggedGame other) {
		if (campaign()) {
			return other.campaign() && duel() == other.duel();
		}
		return !other.campaign() && mode() == other.mode() && level == other.level;
	}

	String encode() {
		StringBuilder hands = new StringBuilder();
		for (int i = 0; i < bids.length; i++) {
			hands.append(i > 0 ? "," : "").append(bids[i]).append('/').append(tricks[i]);
		}
		return String.join(" ", date, chapter == null ? NONE : chapter.name(), stage == null ? NONE : stage.name(), rules.code(),
				level.name(), rivals.encode(), ints(scores), hands.length() > 0 ? hands : NONE);
	}

	static LoggedGame decode(String line) {
		String[] f = line.trim().split(" ");
		if (f.length != FIELDS) {
			throw new IllegalArgumentException("Expected " + FIELDS + " fields");
		}
		Seating rivals = Seating.parse(f[5]);
		if (rivals == null || !rivals.onRoster()) {
			throw new IllegalArgumentException("Unknown seating " + f[5]);
		}
		String[] hands = f[7].equals(NONE) ? new String[0] : f[7].split(",");
		int[] bids = new int[hands.length], tricks = new int[hands.length];
		for (int i = 0; i < hands.length; i++) {
			String[] bt = hands[i].split("/");
			bids[i] = Integer.parseInt(bt[0]);
			tricks[i] = Integer.parseInt(bt[1]);
		}
		Chapter chapter = f[1].equals(NONE) ? null : Chapter.valueOf(f[1]);
		Stage stage = f[2].equals(NONE) ? null : Stage.valueOf(f[2]);
		int[] scores = parseInts(f[6]);
		if (scores.length != rivals.players()) {
			throw new IllegalArgumentException("A score for each of " + rivals.players() + " seats");
		}
		return new LoggedGame(f[0], chapter, stage, RuleSet.parse(f[3]), Difficulty.valueOf(f[4]), rivals, scores, bids, tricks);
	}

	private static String ints(int[] a) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < a.length; i++) {
			sb.append(i > 0 ? "," : "").append(a[i]);
		}
		return sb.toString();
	}

	private static int[] parseInts(String s) {
		String[] p = s.split(",");
		int[] a = new int[p.length];
		for (int i = 0; i < p.length; i++) {
			a[i] = Integer.parseInt(p[i]);
		}
		return a;
	}
}
