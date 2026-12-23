package ohheck.table;

import java.util.Random;

import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.players.Difficulty;
import ohheck.players.Player;
import ohheck.players.Seating;
import ohheck.records.SavedGame;
import ohheck.rules.Match;
import ohheck.ui.GameHost;

/* A table whose game is saved as it goes, can be resumed, and is added to the game log once it's over. */
abstract class SavedSession extends TableSession {

	final Chapter chapter;
	final Stage stage;
	final GameRecorder recorder;
	private final SavedGame saved;
	private final Difficulty level;
	private Seating players;

	SavedSession(GameHost game, TableSetup setup) {
		super(game, setup.kind);
		chapter = setup.chapter;
		stage = setup.stage;
		saved = setup.saved;
		level = saved == null ? game.settings().difficulty() : saved.level();
		recorder = new GameRecorder(game.records(), chapter, stage);
	}

	abstract Seating freshPlayers(Difficulty level, Random seating);

	abstract Match freshMatch(Seating players, Random deck);

	@Override
	final Seating players(Random seating) {
		if (saved == null) {
			players = freshPlayers(level, seating);
		} else {
			players = saved.players() != null ? saved.players() : Player.draw(level, seating);
		}
		recorder.table(level, players);
		return players;
	}

	@Override
	final Match match(Random deck) {
		return saved == null ? freshMatch(players, deck) : saved.match();
	}

	final Seating seated() {
		return players;
	}

	@Override
	public void gameEnded(Match m) {
		recorder.gameEnded(m);
	}

	@Override
	final void save(Match m) {
		if (m.phase() == Match.Phase.GAME_OVER) {
			game.records().clearSavedGame();
		} else {
			game.records().saveGame(saving(m));
		}
	}

	@Override
	final SavedGame saving(Match m) {
		return new SavedGame(m, level, players, chapter, stage);
	}

	@Override
	final boolean newBest() {
		return recorder.newBest();
	}
}
