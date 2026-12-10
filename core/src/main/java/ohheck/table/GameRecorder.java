package ohheck.table;

import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.records.LoggedGame;
import ohheck.records.Records;
import ohheck.rules.Match;
import ohheck.util.Dates;

/* Adds each finished game to the game log, and knows whether it tops its high score list. */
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
		return logged != null && records.log().firstInItsList(logged);
	}

	@Override
	public void gameEnded(Match m) {
		int[] scores = new int[m.players()];
		for (int s = 0; s < scores.length; s++) {
			scores[s] = m.score(s);
		}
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
