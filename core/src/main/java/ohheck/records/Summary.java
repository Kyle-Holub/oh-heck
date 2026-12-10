package ohheck.records;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import ohheck.campaign.Chapter;
import ohheck.players.Difficulty;
import ohheck.rules.RuleSet;

/*
 * The statistics of some logged games. Games, wins, recent form, levels and points count tables only (custom games,
 * campaign tables and final tables); duels are counted per chapter as won and lost; bidding counts every hand.
 */
public final class Summary {

	public static final int FORM = 10;

	public int games, wins;
	public final List<Integer> form = new ArrayList<Integer>();
	public final int[] levelGames = new int[Difficulty.values().length], levelWins = new int[Difficulty.values().length];
	public final Map<Chapter, int[]> duels = new EnumMap<Chapter, int[]>(Chapter.class);
	public int hands, made, over, under, zeroBids, zeroMade;
	public final int[] handsBySize = new int[RuleSet.MOST_CARDS + 1], madeBySize = new int[RuleSet.MOST_CARDS + 1];
	public long points;
	public int pointHands, bestGame = Integer.MIN_VALUE;

	public static Summary of(List<LoggedGame> logged) {
		Summary s = new Summary();
		for (LoggedGame g : logged) {
			if (g.duel()) {
				s.addDuel(g);
			} else {
				s.addTable(g);
			}
			for (int h = 0; h < g.hands(); h++) {
				s.addHand(g.rules().handSize(h), g.bids()[h], g.tricks()[h]);
			}
		}
		return s;
	}

	private void addDuel(LoggedGame g) {
		int[] wonLost = duels.computeIfAbsent(g.chapter(), c -> new int[2]);
		wonLost[g.won() ? 0 : 1]++;
	}

	private void addTable(LoggedGame g) {
		games++;
		wins += g.won() ? 1 : 0;
		levelGames[g.level().ordinal()]++;
		levelWins[g.level().ordinal()] += g.won() ? 1 : 0;
		form.add(g.place());
		if (form.size() > FORM) {
			form.remove(0);
		}
		points += g.score();
		pointHands += g.hands();
		bestGame = Math.max(bestGame, g.score());
	}

	private void addHand(int size, int bid, int won) {
		hands++;
		handsBySize[size]++;
		if (bid == won) {
			made++;
			madeBySize[size]++;
		} else if (won > bid) {
			over++;
		} else {
			under++;
		}
		if (bid == 0) {
			zeroBids++;
			zeroMade += won == 0 ? 1 : 0;
		}
	}

	public double winRate() {
		return games == 0 ? 0 : (double) wins / games;
	}

	public double madeRate() {
		return hands == 0 ? 0 : (double) made / hands;
	}

	public double pointsPerHand() {
		return pointHands == 0 ? 0 : (double) points / pointHands;
	}
}
