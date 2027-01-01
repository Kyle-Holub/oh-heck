package ohheck.campaign;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import ohheck.util.Log;

/*
 * How far the campaign has got: the stages won in each chapter, your best place in each game, the challenges met at
 * its tables, the puzzles solved, and the badges earned. Where a chapter's doors stand comes from these: each door
 * after the first waits for the game before it, the final table's for a parley won, and the duel's for the final table and the chapter's number of seals as well; a door gone through once stays open though more is asked of it since. The puzzles
 * open two at a time, the first two once Table 1 is played and the rest once Table 2 is. A chapter's seals
 * are counted door by door, in the hall's order: three a table, lit by your best place there as the scorecard shows it
 * (3 for 1st, 2 for 2nd, 1 for 3rd, none for last place), then one for its challenge, none for the three-handed game
 * or the duel, and after the doors one per puzzle. Saved as "key=value" lines, a line of chapters per stage, then best
 * places as CHAPTER:STAGE:place, and the most bids made in a parley as CHAPTER:bids, current format only.
 */
public final class Campaign {

	public static final int PLACE_SEALS = 3, PARLEY_SEALS = 4, PUZZLES_PER_TABLE = 2;
	private static final String FORMAT = "oh-heck-campaign-6", DARE_BEFORE = "CHAMPION_SET";

	private final Set<Badge> badges = EnumSet.noneOf(Badge.class);

	private final Map<Stage, Set<Chapter>> won = new EnumMap<Stage, Set<Chapter>>(Stage.class);
	private final Map<Stage, int[]> best = new EnumMap<Stage, int[]>(Stage.class);
	private final int[] bestParley = new int[Chapter.values().length];
	private final Set<Chapter> parleysWon = EnumSet.noneOf(Chapter.class);
	private final Set<String> shotsMade = new TreeSet<String>();
	private final Set<TableChallenge> challengesMet = EnumSet.noneOf(TableChallenge.class);

	public Campaign() {
		for (Stage s : Stage.values()) {
			won.put(s, EnumSet.noneOf(Chapter.class));
			best.put(s, new int[Chapter.values().length]);
		}
	}

	public boolean open(Chapter c) {
		return c.ordinal() == 0 || cleared(Chapter.at(c.ordinal() - 1));
	}

	public boolean onMap(Chapter c) {
		return c.ordinal() == 0 || open(Chapter.at(c.ordinal() - 1));
	}

	public boolean won(Chapter c, Stage s) {
		return won.get(s).contains(c);
	}

	public int best(Chapter c, Stage s) {
		return best.get(s)[c.ordinal()];
	}

	public boolean played(Chapter c, Stage s) {
		return best(c, s) > 0;
	}

	public boolean ready(Chapter c, Door d) {
		return open(c) && switch (d) {
		case FIRST -> true;
		case SECOND -> played(c, Stage.TABLE);
		case PARLEY -> played(c, Stage.SECOND);
		case SITTING -> wonParley(c) || played(c, Stage.FINAL);
		case DUEL -> won(c, Stage.DUEL) || finalTableDone(c) && enoughSeals(c);
		};
	}

	public boolean enoughSeals(Chapter c) {
		return seals(c) >= c.showdownSeals;
	}

	public boolean finalTableDone(Chapter c) {
		return played(c, FinalThree.PLAYED ? Stage.TRIO : Stage.FINAL);
	}

	public boolean puzzleOpen(Chapter c, int puzzle) {
		return played(c, puzzle < PUZZLES_PER_TABLE ? Stage.TABLE : Stage.SECOND);
	}

	public boolean done(Chapter c, Door d) {
		return switch (d) {
		case DUEL -> won(c, Stage.DUEL);
		case PARLEY -> wonParley(c);
		default -> played(c, d.first());
		};
	}

	public boolean wonParley(Chapter c) {
		return parleysWon.contains(c);
	}

	public int bestParley(Chapter c) {
		return bestParley[c.ordinal()];
	}

	public void parley(Chapter c, int bidsMade, boolean won) {
		bestParley[c.ordinal()] = Math.max(bestParley(c), bidsMade);
		if (won) {
			parleysWon.add(c);
		}
	}

	public boolean cleared(Chapter c) {
		return won(c, Stage.DUEL);
	}

	public boolean complete(Chapter c) {
		return cleared(c) && seals(c) == maxSeals(c);
	}

	public boolean allCleared() {
		for (Chapter c : Chapter.values()) {
			if (!cleared(c)) {
				return false;
			}
		}
		return true;
	}

	public boolean solved(String shot) {
		return shotsMade.contains(shot);
	}

	private static int stageSlots(Stage s) {
		return s == Stage.DUEL || s == Stage.TRIO ? 0 : PLACE_SEALS;
	}

	public boolean met(TableChallenge t) {
		return challengesMet.contains(t);
	}

	public void meet(TableChallenge t) {
		challengesMet.add(t);
	}

	public static int placeSeals(int place, int seats) {
		return place <= 0 || place >= seats ? 0 : PLACE_SEALS + 1 - place;
	}

	public static int slots(Chapter c, Door d) {
		if (d == Door.PARLEY) {
			return PARLEY_SEALS;
		}
		int n = TableChallenge.on(c, d) == null ? 0 : 1;
		for (Stage s : d.stages) {
			n += stageSlots(s);
		}
		return n;
	}

	public int firstSeal(Chapter c, Door d) {
		int n = 0;
		for (Door before : Door.IN_ORDER) {
			if (before == d) {
				return n;
			}
			n += slots(c, before);
		}
		return n;
	}

	public static int maxSeals(Chapter c) {
		int n = puzzleSlots(c);
		for (Door d : Door.IN_ORDER) {
			n += slots(c, d);
		}
		return n;
	}

	public int firstPuzzleSeal(Chapter c) {
		return maxSeals(c) - puzzleSlots(c);
	}

	private static int puzzleSlots(Chapter c) {
		return TrickShots.of(c).size();
	}

	public int seals(Chapter c) {
		int n = 0;
		for (int seal = 0; seal < maxSeals(c); seal++) {
			n += sealWon(c, seal) ? 1 : 0;
		}
		return n;
	}

	public boolean sealWon(Chapter c, int seal) {
		for (Door d : Door.IN_ORDER) {
			int n = slots(c, d);
			if (seal < n) {
				return sealWon(c, d, seal);
			}
			seal -= n;
		}
		return seal < puzzleSlots(c) && solved(TrickShots.of(c).get(seal).id);
	}

	private boolean sealWon(Chapter c, Door d, int k) {
		if (d == Door.PARLEY) {
			return k < bestParley(c);
		}
		for (Stage s : d.stages) {
			int n = stageSlots(s);
			if (k < n) {
				return k < placeSeals(best(c, s), s.seats);
			}
			k -= n;
		}
		return met(TableChallenge.on(c, d));
	}

	public void place(Chapter c, Stage s, int place) {
		int[] places = best.get(s);
		int was = places[c.ordinal()];
		places[c.ordinal()] = was == 0 ? place : Math.min(was, place);
	}

	public void win(Chapter c, Stage s) {
		won.get(s).add(c);
	}

	public void winThrough(Chapter c, Stage last) {
		for (Door d : Door.IN_ORDER) {
			if (d == Door.PARLEY) {
				parley(c, PARLEY_SEALS, true);
			}
			for (Stage s : d.stages) {
				win(c, s);
				place(c, s, 1);
				if (s == last) {
					return;
				}
			}
		}
	}

	public void solve(String shot) {
		shotsMade.add(shot);
	}

	public boolean has(Badge b) {
		return badges.contains(b);
	}

	public boolean earn(Badge b) {
		return badges.add(b);
	}

	public String encode() {
		StringBuilder sb = new StringBuilder(FORMAT).append('\n');
		for (Stage s : Stage.values()) {
			sb.append(s.key).append('=').append(names(won.get(s))).append('\n');
		}
		sb.append("places=").append(places()).append('\n').append("challenges=").append(names(challengesMet)).append('\n');
		sb.append("parleys=").append(parleys()).append('\n').append("parleyWins=").append(names(parleysWon)).append('\n');
		return sb.append("shots=").append(String.join(",", shotsMade)).append("\nbadges=").append(names(badges)).append('\n')
				.toString();
	}

	public static Campaign decode(String saved) {
		Campaign c = new Campaign();
		if (saved == null || saved.isEmpty()) {
			return c;
		}
		try {
			String[] lines = saved.split("\n");
			if (!lines[0].trim().equals(FORMAT)) {
				throw new IllegalArgumentException("Not a campaign");
			}
			for (int i = 1; i < lines.length; i++) {
				int eq = lines[i].indexOf('=');
				if (eq >= 0) {
					c.read(lines[i].substring(0, eq), lines[i].substring(eq + 1).trim());
				}
			}
			return c;
		} catch (RuntimeException e) {
			Log.warn("Campaign", "Unreadable campaign progress; starting afresh", e);
			return new Campaign();
		}
	}

	private String parleys() {
		return Arrays.stream(Chapter.values()).filter(c -> bestParley(c) > 0).map(c -> c.name() + ":" + bestParley(c)).collect(Collectors.joining(","));
	}

	private String places() {
		StringBuilder sb = new StringBuilder();
		for (Stage s : Stage.values()) {
			for (Chapter c : Chapter.values()) {
				if (played(c, s)) {
					sb.append(sb.length() > 0 ? "," : "").append(c.name()).append(':').append(s.name()).append(':').append(best(c, s));
				}
			}
		}
		return sb.toString();
	}

	private void read(String key, String value) {
		Stage stage = stageKeyed(key);
		for (String item : value.isEmpty() ? new String[0] : value.split(",")) {
			if (stage != null) {
				won.get(stage).add(Chapter.valueOf(item));
			} else if (key.equals("places")) {
				String[] f = item.split(":");
				place(Chapter.valueOf(f[0]), Stage.valueOf(f[1]), Integer.parseInt(f[2]));
			} else if (key.equals("challenges")) {
				challengesMet.add(item.equals(DARE_BEFORE) ? TableChallenge.ONLY_ONE : TableChallenge.valueOf(item));
			} else if (key.equals("parleys")) {
				String[] f = item.split(":");
				parley(Chapter.valueOf(f[0]), Integer.parseInt(f[1]), false);
			} else if (key.equals("parleyWins")) {
				parleysWon.add(Chapter.valueOf(item));
			} else if (key.equals("shots")) {
				shotsMade.add(item);
			} else if (key.equals("badges")) {
				badges.add(Badge.valueOf(item));
			}
		}
	}

	private static Stage stageKeyed(String key) {
		for (Stage s : Stage.values()) {
			if (s.key.equals(key)) {
				return s;
			}
		}
		return null;
	}

	private static String names(Set<? extends Enum<?>> items) {
		return items.stream().map(Enum::name).collect(Collectors.joining(","));
	}
}
