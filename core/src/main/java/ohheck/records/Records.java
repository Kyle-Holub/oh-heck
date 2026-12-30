package ohheck.records;

import java.util.Random;

import ohheck.campaign.Campaign;
import ohheck.util.Log;

/* The game log (behind the high scores and statistics), the saved game and campaign progress, written to a Store only when persisting. */
public final class Records {

	public interface Store {
		String gameLog();

		void appendToGameLog(String lines);

		void clearGameLog();

		boolean hasSavedGame();

		SavedGame savedGame(Random rng);

		void saveGame(SavedGame game);

		void clearSavedGame();

		String campaign();

		void setCampaign(String encoded);

		String parley();

		void setParley(String encoded);
	}

	private final Store store;
	private final boolean persist;
	private GameLog log;
	private Campaign campaign;

	public Records(Store store, boolean persist, GameLog log) {
		this.store = store;
		this.persist = persist;
		this.log = log != null ? log : savedLog();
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

	private GameLog savedLog() {
		if (!persist) {
			return new GameLog();
		}
		try {
			return GameLog.decode(store.gameLog());
		} catch (IllegalArgumentException e) {
			Log.warn("Records", "Set aside a game log that couldn't be read", e);
			store.clearGameLog();
			return new GameLog();
		}
	}

	public GameLog log() {
		return log;
	}

	public void record(LoggedGame game) {
		log.add(game);
		if (persist) {
			String header = log.games().size() == 1 ? GameLog.FORMAT + "\n" : "";
			store.appendToGameLog(header + game.encode() + "\n");
		}
	}

	public void resetLog() {
		log = new GameLog();
		if (persist) {
			store.clearGameLog();
		}
	}

	public void forgetEverything() {
		resetLog();
		clearSavedGame();
		clearSavedParley();
		campaign = new Campaign();
		saveCampaign();
	}

	public SavedParley savedParley(Random rng) {
		String saved = persist ? store.parley() : "";
		if (saved.isEmpty()) {
			return null;
		}
		try {
			return SavedParley.decode(saved, rng);
		} catch (RuntimeException e) {
			Log.warn("Records", "Threw away a parley that couldn't be read", e);
			clearSavedParley();
			return null;
		}
	}

	public void saveParley(SavedParley parley) {
		if (persist) {
			store.setParley(parley.encode());
		}
	}

	public void clearSavedParley() {
		if (persist) {
			store.setParley("");
		}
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
