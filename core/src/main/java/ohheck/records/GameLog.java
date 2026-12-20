package ohheck.records;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import ohheck.players.Player;
import ohheck.util.Log;

/*
 * Every finished game, oldest first, from which the high scores, statistics and rivals beaten are worked out. Saved as its format
 * line and then a line per game; a damaged line is reported through Log and skipped.
 */
public final class GameLog {

	static final String FORMAT = "oh-heck-log-1";
	public static final int TOP = 10;

	private final List<LoggedGame> games = new ArrayList<LoggedGame>();

	public List<LoggedGame> games() {
		return Collections.unmodifiableList(games);
	}

	public void add(LoggedGame game) {
		games.add(game);
	}

	public List<LoggedGame> where(Predicate<LoggedGame> test) {
		List<LoggedGame> found = new ArrayList<LoggedGame>();
		for (LoggedGame g : games) {
			if (test.test(g)) {
				found.add(g);
			}
		}
		return found;
	}

	public List<LoggedGame> best(Predicate<LoggedGame> inList) {
		List<LoggedGame> list = where(inList);
		list.sort(Comparator.comparingInt(LoggedGame::score).reversed());
		return list.subList(0, Math.min(TOP, list.size()));
	}

	public boolean beaten(Player p) {
		return winsAgainst(p) > 0;
	}

	public int winsAgainst(Player p) {
		int wins = 0;
		for (LoggedGame g : games) {
			if (g.won() && g.rivals().seats(p)) {
				wins++;
			}
		}
		return wins;
	}

	public boolean firstInItsList(LoggedGame game) {
		List<LoggedGame> list = best(game::sameList);
		return !list.isEmpty() && list.get(0) == game;
	}

	String encode() {
		StringBuilder sb = new StringBuilder(FORMAT).append('\n');
		for (LoggedGame g : games) {
			sb.append(g.encode()).append('\n');
		}
		return sb.toString();
	}

	static GameLog decode(String saved) {
		GameLog log = new GameLog();
		if (saved == null || saved.isEmpty()) {
			return log;
		}
		String[] lines = saved.split("\n");
		if (!lines[0].trim().equals(FORMAT)) {
			throw new IllegalArgumentException("Not a game log: " + lines[0]);
		}
		for (int i = 1; i < lines.length; i++) {
			if (!lines[i].isBlank()) {
				readLine(log, lines[i]);
			}
		}
		return log;
	}

	private static void readLine(GameLog log, String line) {
		try {
			log.add(LoggedGame.decode(line));
		} catch (RuntimeException e) {
			Log.warn("GameLog", "Skipped a damaged game: " + line, e);
		}
	}
}
