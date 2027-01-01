package ohheck.ui;

import java.util.Set;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;

import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.Stage;
import ohheck.campaign.TrickShot;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.platform.Settings;
import ohheck.players.Seating;
import ohheck.records.LoggedGame;
import ohheck.records.Records;
import ohheck.records.SavedGame;

/* Everything a screen needs from the game: the shared services and the ways between screens. */
public interface GameHost {

	String version();

	String build();

	GameOptions options();

	boolean drawsThisFrame();

	String frameReport();

	SpriteBatch batch();

	Assets assets();

	Settings settings();

	Audio audio();

	PostProcessor post();

	Records records();

	void fitViewportToTarget();

	void back();

	void showTitle();

	void showPlayMenu();

	void showGameSetup();

	void showOptions();

	void showHallOfFame(LoggedGame justPlayed);

	void showDeck();

	void showCampaign();

	void showChapter(Chapter chapter);

	void showBoard(Chapter chapter);

	void playCampaign(Chapter chapter, Stage stage);

	void playFinalThree(Chapter chapter, Seating three);

	void playParley(Chapter chapter);

	void playTrickShot(TrickShot shot);

	void playPractice(boolean firstTime);

	void finishPractice();

	void showChapterCleared(Chapter chapter);

	void showUnlocked(Chapter chapter, Set<Cosmetic.Part> parts);

	void newGame();

	void abandonGame();

	void continueGame();

	boolean hasGameInProgress();

	BaseScreen tableInProgress();

	SavedGame gameInProgress();

	void drawOffscreen(BaseScreen screen, FrameBuffer target);

	void startFresh();
}
