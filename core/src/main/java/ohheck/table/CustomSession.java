package ohheck.table;

import java.util.Random;

import ohheck.players.Difficulty;
import ohheck.players.Player;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.ui.GameHost;

/* A custom game: players drawn at your difficulty, under your rules, leading to the Hall of Fame. */
final class CustomSession extends SavedSession {

	CustomSession(GameHost game, TableSetup setup) {
		super(game, setup);
	}

	@Override
	String sign() {
		return "Custom game – " + game.settings().mode().label;
	}

	@Override
	Seating freshPlayers(Difficulty level, Random seating) {
		return Player.draw(level, seating);
	}

	@Override
	Match freshMatch(Seating players, Random deck) {
		return Match.random(players.players(), deck, game.settings().rules());
	}

	@Override
	void leave(float time) {
		game.showHallOfFame(recorder.logged());
	}
}
