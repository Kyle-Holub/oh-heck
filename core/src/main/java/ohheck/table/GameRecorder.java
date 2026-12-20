package ohheck.table;

import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.records.LoggedGame;
import ohheck.records.Records;
import ohheck.rules.Match;
import ohheck.util.Dates;

/* Adds each finished game to the game log (a dev-mode forced win as one you won by a point), and knows whether it tops its high score list. */
final class GameRecorder implements TableFlow.Listener {

	private final Records records;
	private final Chapter chapter;
	private final Stage stage;
	private Difficulty level;
	private Seating players;
	private LoggedGame logged;

	GameRecorder(Records records, Chapter chapter, Stage stage) {
		this.records = records;
		this.chapter = chapter;
		this.stage = stage;
	}

	void table(Difficulty level, Seating players) {
		this.level = level;
		this.players = players;
		logged = null;
	}

	LoggedGame logged() {
		return logged;
	}

	boolean newBest() {
		return logged != null && logged.score() > 0 && records.log().firstInItsList(logged);
	}

	@Override
	public void gameEnded(Match m) {
		log(m, scores(m));
	}

	void forcedWin(Match m) {
		int[] scores = scores(m);
		int best = Integer.MIN_VALUE;
		for (int s = 0; s < scores.length; s++) {
			best = s == Seating.YOU ? best : Math.max(best, scores[s]);
		}
		scores[Seating.YOU] = Math.max(scores[Seating.YOU], best + 1);
		log(m, scores);
	}

	private static int[] scores(Match m) {
		int[] scores = new int[m.players()];
		for (int s = 0; s < scores.length; s++) {
			scores[s] = m.score(s);
		}
		return scores;
	}

	private void log(Match m, int[] scores) {
		int hands = m.handsScored();
		int[] bids = new int[hands], tricks = new int[hands];
		for (int h = 0; h < hands; h++) {
			bids[h] = m.bidInHand(Seating.YOU, h);
			tricks[h] = m.tricksInHand(Seating.YOU, h);
		}
		logged = new LoggedGame(Dates.today(), chapter, stage, m.rules(), level, players, scores, bids, tricks);
		records.record(logged);
	}
}
