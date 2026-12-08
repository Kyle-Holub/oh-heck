package ohheck.records;

import java.util.Random;

import ohheck.campaign.Campaign;
import ohheck.players.Difficulty;
import ohheck.rules.RuleSet;
import ohheck.util.Log;

/* Statistics, high scores, the saved game and campaign progress, written to a Store only when persisting. */
public final class Records {

	public interface Store {
		String stats();

		void setStats(String encoded);

		String highScores();

		void setHighScores(String encoded);

		boolean hasSavedGame();

		SavedGame savedGame(Random rng);

		void saveGame(SavedGame game);

		void clearSavedGame();

		String campaign();

		void setCampaign(String encoded);
	}

	private final Store store;
	private final boolean persist;
	private Stats stats;
	private final Campaign campaign;

	public Records(Store store, boolean persist, Stats stats) {
		this.store = store;
		this.persist = persist;
		String savedStats = persist ? store.stats() : "";
		this.stats = stats != null ? stats : Stats.decode(savedStats);
		this.campaign = Campaign.decode(persist ? store.campaign() : "");
	}

	public Campaign campaign() {
		return campaign;
	}

	public void saveCampaign() {
		if (persist) {
			store.setCampaign(campaign.encode());
		}
	}

	public Stats stats() {
		return stats;
	}

	public void saveStats() {
		if (persist) {
			store.setStats(stats.encode());
		}
	}

	public void resetStats() {
		stats = new Stats();
		saveStats();
	}

	public HighScores highScores() {
		return HighScores.decode(persist ? store.highScores() : "");
	}

	public int recordHighScore(int score, int place, Difficulty level, RuleSet rules, String date) {
		if (!persist) {
			return -1;
		}
		HighScores h = highScores();
		int at = h.add(new HighScores.Entry(score, place, date, level, rules));
		if (at >= 0) {
			store.setHighScores(h.encode());
		}
		return at;
	}

	public boolean hasSavedGame() {
		return persist && store.hasSavedGame();
	}

	public SavedGame savedGame(Random rng) {
		if (!persist) {
			return null;
		}
		try {
			return store.savedGame(rng);
		} catch (IllegalArgumentException e) {
			Log.warn("Records", "Threw away a saved game that couldn't be read", e);
			store.clearSavedGame();
			return null;
		}
	}

	public void saveGame(SavedGame game) {
		if (persist) {
			store.saveGame(game);
		}
	}

	public void clearSavedGame() {
		if (persist) {
			store.clearSavedGame();
		}
	}
}
