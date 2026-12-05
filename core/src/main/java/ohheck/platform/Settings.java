package ohheck.platform;

import java.util.function.UnaryOperator;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

import ohheck.campaign.Cosmetic;
import ohheck.players.Difficulty;
import ohheck.records.Records;
import ohheck.rules.GameMode;
import ohheck.rules.HandSort;
import ohheck.rules.RuleSet;

/* The player's options, in the device's preferences. */
public final class Settings {

	private static final String VIBRATION = "vibration", BUTTON_SOUNDS = "buttonSounds", MUTED = "muted", HINTS = "hints",
			FORCED_PLAYS = "forcedPlays", LEFTY = "lefty", SHAKE = "shake";
	private static final String MUSIC = "musicVolume", SOUND = "soundVolume", EFFECTS = "effects", FAST_GAME = "fastGame", LEVEL = "level",
			MODE = "mode", CUSTOM_RULES = "customRules", CARD_BACK = "cardBack", CARD_FACES = "cardFaces", FELT = "felt", HAND_SORT = "handSort", KNOWS_HOW_TO_PLAY = "knowsHowToPlay",
			CAMPAIGN_INTRO_SEEN = "campaignIntroSeen", INTRO_SEEN = "introSeen.";

	private static final float STANDARD_PACE = 0.6f, FAST_PACE = 1.4f;

	private final Preferences prefs = Gdx.app.getPreferences("oh-heck");
	private final Records.Store records = new RecordPrefs(prefs);

	public Records.Store recordStore() {
		return records;
	}

	public float musicVolume() {
		return prefs.getFloat(MUSIC, 1);
	}

	public void setMusicVolume(float volume) {
		prefs.putFloat(MUSIC, volume).putBoolean(MUTED, false).flush();
	}

	public float soundVolume() {
		return prefs.getFloat(SOUND, 1);
	}

	public void setSoundVolume(float volume) {
		prefs.putFloat(SOUND, volume).putBoolean(MUTED, false).flush();
	}

	public boolean music() {
		return !muted() && musicVolume() > 0;
	}

	public boolean sound() {
		return !muted() && soundVolume() > 0;
	}

	public boolean buttonSounds() {
		return !muted() && prefs.getBoolean(BUTTON_SOUNDS, true);
	}

	public void setButtonSounds(boolean on) {
		prefs.putBoolean(BUTTON_SOUNDS, on).putBoolean(MUTED, false).flush();
	}

	public boolean vibration() {
		return !muted() && prefs.getBoolean(VIBRATION, true);
	}

	public void setVibration(boolean on) {
		prefs.putBoolean(VIBRATION, on).putBoolean(MUTED, false).flush();
	}

	public boolean muted() {
		return prefs.getBoolean(MUTED, false);
	}

	public void setMuted(boolean muted) {
		prefs.putBoolean(MUTED, muted).flush();
	}

	public boolean shake() {
		return prefs.getBoolean(SHAKE, true);
	}

	public void setShake(boolean on) {
		prefs.putBoolean(SHAKE, on).flush();
	}

	public boolean hints() {
		return prefs.getBoolean(HINTS, true);
	}

	public void setHints(boolean on) {
		prefs.putBoolean(HINTS, on).flush();
	}

	public void forgetHints() {
		for (String key : prefs.get().keySet()) {
			if (key.startsWith(INTRO_SEEN)) {
				prefs.remove(key);
			}
		}
		prefs.remove(CAMPAIGN_INTRO_SEEN);
		prefs.remove(KNOWS_HOW_TO_PLAY);
		prefs.putBoolean(HINTS, true).flush();
	}

	public boolean forcedPlays() {
		return prefs.getBoolean(FORCED_PLAYS, false);
	}

	public void setForcedPlays(boolean on) {
		prefs.putBoolean(FORCED_PLAYS, on).flush();
	}

	public boolean lefty() {
		return prefs.getBoolean(LEFTY, false);
	}

	public void setLefty(boolean on) {
		prefs.putBoolean(LEFTY, on).flush();
	}

	public boolean effects() {
		return prefs.getBoolean(EFFECTS, true);
	}

	public void setEffects(boolean on) {
		prefs.putBoolean(EFFECTS, on).flush();
	}

	public boolean fastGame() {
		return prefs.getBoolean(FAST_GAME, false);
	}

	public void setFastGame(boolean fast) {
		prefs.putBoolean(FAST_GAME, fast).flush();
	}

	public float speedFactor() {
		return fastGame() ? FAST_PACE : STANDARD_PACE;
	}

	public Difficulty difficulty() {
		return Difficulty.named(prefs.getString(LEVEL, Difficulty.NORMAL.name()));
	}

	public void setDifficulty(Difficulty d) {
		prefs.putString(LEVEL, d.name()).flush();
	}

	public GameMode mode() {
		return GameMode.named(prefs.getString(MODE, GameMode.CLASSIC.name()));
	}

	public void setMode(GameMode mode) {
		prefs.putString(MODE, mode.name()).flush();
	}

	public RuleSet customRules() {
		try {
			return RuleSet.parse(prefs.getString(CUSTOM_RULES, RuleSet.STANDARD.code()));
		} catch (IllegalArgumentException e) {
			return RuleSet.STANDARD;
		}
	}

	public RuleSet rules() {
		return mode().rules(customRules());
	}

	public void customize(UnaryOperator<RuleSet> change) {
		prefs.putString(CUSTOM_RULES, change.apply(rules()).code());
		prefs.putString(MODE, GameMode.CUSTOM.name()).flush();
	}

	public HandSort handSort() {
		return prefs.getString(HAND_SORT, "").equals(HandSort.RANK.name()) ? HandSort.RANK : HandSort.SUIT;
	}

	public void setHandSort(HandSort sort) {
		prefs.putString(HAND_SORT, sort.name()).flush();
	}

	public Cosmetic cardBack() {
		return Cosmetic.named(prefs.getString(CARD_BACK, Cosmetic.CLASSIC.name()));
	}

	public void setCardBack(Cosmetic c) {
		prefs.putString(CARD_BACK, c.name()).flush();
	}

	public Cosmetic cardFaces() {
		return Cosmetic.named(prefs.getString(CARD_FACES, Cosmetic.CLASSIC.name()));
	}

	public void setCardFaces(Cosmetic c) {
		prefs.putString(CARD_FACES, c.name()).flush();
	}

	public Cosmetic felt() {
		return Cosmetic.named(prefs.getString(FELT, Cosmetic.CLASSIC.name()));
	}

	public void setFelt(Cosmetic c) {
		prefs.putString(FELT, c.name()).flush();
	}

	public void forgetEverything() {
		prefs.clear();
		prefs.flush();
	}

	public boolean knowsHowToPlay() {
		return !hints() || prefs.getBoolean(KNOWS_HOW_TO_PLAY, false);
	}

	public void setKnowsHowToPlay(boolean knows) {
		prefs.putBoolean(KNOWS_HOW_TO_PLAY, knows).flush();
	}

	public boolean campaignIntroSeen() {
		return !hints() || prefs.getBoolean(CAMPAIGN_INTRO_SEEN, false);
	}

	public void setCampaignIntroSeen(boolean seen) {
		prefs.putBoolean(CAMPAIGN_INTRO_SEEN, seen).flush();
	}

	public boolean seen(String intro) {
		return prefs.getBoolean(INTRO_SEEN + intro, false);
	}

	public boolean seeFirstTime(String intro) {
		String key = INTRO_SEEN + intro;
		if (!hints() || prefs.getBoolean(key, false)) {
			return false;
		}
		prefs.putBoolean(key, true).flush();
		return true;
	}
}
