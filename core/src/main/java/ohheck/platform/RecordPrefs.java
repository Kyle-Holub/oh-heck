package ohheck.platform;

import java.util.Random;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;

import ohheck.records.Records;
import ohheck.records.SavedGame;

/* Records.Store on the device's preferences, with the game log in a file of its own beside them. */
final class RecordPrefs implements Records.Store {

	private static final String SAVED_GAME = "savedGame", CAMPAIGN = "campaign", PARLEY = "parley", LOG_FILE = "games.log";

	private final Preferences prefs;

	RecordPrefs(Preferences prefs) {
		this.prefs = prefs;
	}

	private static FileHandle logFile() {
		return Gdx.files.local(LOG_FILE);
	}

	@Override
	public String gameLog() {
		return logFile().exists() ? logFile().readString("UTF-8") : "";
	}

	@Override
	public void appendToGameLog(String lines) {
		logFile().writeString(lines, true, "UTF-8");
	}

	@Override
	public void clearGameLog() {
		logFile().delete();
	}

	@Override
	public String campaign() {
		return prefs.getString(CAMPAIGN, "");
	}

	@Override
	public void setCampaign(String encoded) {
		prefs.putString(CAMPAIGN, encoded).flush();
	}

	@Override
	public String parley() {
		return prefs.getString(PARLEY, "");
	}

	@Override
	public void setParley(String encoded) {
		prefs.putString(PARLEY, encoded).flush();
	}

	@Override
	public boolean hasSavedGame() {
		return !prefs.getString(SAVED_GAME, "").isEmpty();
	}

	@Override
	public SavedGame savedGame(Random rng) {
		String s = prefs.getString(SAVED_GAME, "");
		if (s.isEmpty()) {
			return null;
		}
		return SavedGame.decode(s, rng);
	}

	@Override
	public void saveGame(SavedGame game) {
		prefs.putString(SAVED_GAME, game.encode()).flush();
	}

	@Override
	public void clearSavedGame() {
		prefs.remove(SAVED_GAME);
		prefs.flush();
	}
}
