package ohheck.ui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import ohheck.campaign.Badge;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.campaign.TrickShots;
import ohheck.players.Difficulty;
import ohheck.players.Player;
import ohheck.records.Stats;
import ohheck.rules.Suit;

/* The game's sentences. */
public final class Wording {

	static final String NONE = "—";

	private Wording() {
	}

	private static final Map<Difficulty, String[]> LEVEL_WORDS = new EnumMap<Difficulty, String[]>(Difficulty.class);
	static {
		LEVEL_WORDS.put(Difficulty.EASY, new String[] { "easy-going players", "an easy-going player" });
		LEVEL_WORDS.put(Difficulty.NORMAL, new String[] { "solid players", "a solid player" });
		LEVEL_WORDS.put(Difficulty.HARD, new String[] { "experts", "an expert" });
		for (Difficulty d : Difficulty.values()) {
			if (!LEVEL_WORDS.containsKey(d)) {
				throw new IllegalStateException("No words for " + d);
			}
		}
	}
	private static final int PLURAL = 0, ONE = 1;
	private static final String[] COUNTS = { "No", "One", "Two", "Three" }, SEATS = { "first", "second", "third" };

	public static String tableDescription(Difficulty setting) {
		List<String> sure = new ArrayList<String>();
		for (Difficulty level : Difficulty.values()) {
			int seats = seatsSurelyAt(setting, level);
			if (seats > 0) {
				sure.add(COUNTS[seats] + " " + LEVEL_WORDS.get(level)[seats == 1 ? ONE : PLURAL]);
			}
		}
		StringBuilder sb = new StringBuilder(String.join(", ", sure));
		for (int seat = 0; seat < setting.tableSeats(); seat++) {
			if (!seatIsSure(setting, seat)) {
				sb.append("; the ").append(SEATS[seat]).append(" is ").append(openSeat(setting, seat));
			}
		}
		return sb.append('.').toString();
	}

	private static int seatsSurelyAt(Difficulty setting, Difficulty level) {
		int seats = 0;
		for (int seat = 0; seat < setting.tableSeats(); seat++) {
			seats += setting.chanceAt(seat, level) == 1 ? 1 : 0;
		}
		return seats;
	}

	private static boolean seatIsSure(Difficulty setting, int seat) {
		for (Difficulty level : Difficulty.values()) {
			if (setting.chanceAt(seat, level) == 1) {
				return true;
			}
		}
		return false;
	}

	private static String openSeat(Difficulty setting, int seat) {
		Difficulty likeliest = likeliest(setting, seat);
		List<String> others = new ArrayList<String>();
		for (Difficulty level : Difficulty.values()) {
			double p = setting.chanceAt(seat, level);
			if (p > 0 && level != likeliest) {
				others.add(LEVEL_WORDS.get(level)[ONE] + " " + Math.round(p * 100) + "% of the time");
			}
		}
		return others.isEmpty() ? LEVEL_WORDS.get(likeliest)[ONE] : String.join(" and ", others);
	}

	private static Difficulty likeliest(Difficulty setting, int seat) {
		Difficulty likeliest = null;
		for (Difficulty level : Difficulty.values()) {
			if (likeliest == null || setting.chanceAt(seat, level) > setting.chanceAt(seat, likeliest)) {
				likeliest = level;
			}
		}
		return likeliest;
	}

	public static String winners(List<String> names, boolean youAlone) {
		if (names.size() == 1) {
			return names.get(0) + (youAlone ? " win the game!" : " wins the game!");
		}
		return list(names) + " tie!";
	}

	static String list(List<String> names) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < names.size(); i++) {
			if (i > 0) {
				sb.append(i == names.size() - 1 ? " and " : ", ");
			}
			sb.append(names.get(i));
		}
		return sb.toString();
	}

	public static String dealerCantBid(int bid, int tricks) {
		return "As dealer you can't bid " + bid + ": the bids would add up to " + tricks;
	}

	public static final String TRUMPS_NOT_BROKEN = "Trumps aren't broken yet: lead another suit";

	public static String mustFollow(Suit led) {
		return "You must follow suit: play a " + singular(led);
	}

	public static String handResult(boolean made) {
		return made ? "Bid tricks!" : "Set!";
	}

	public static String ordinal(int n) {
		return n >= 0 && n < ORDINALS.length ? ORDINALS[n] : n + "th";
	}

	private static final String[] ORDINALS = ordinals(21);

	private static String[] ordinals(int count) {
		String[] words = new String[count];
		for (int n = 0; n < count; n++) {
			words[n] = n + switch (n) {
			case 1 -> "st";
			case 2 -> "nd";
			case 3 -> "rd";
			default -> "th";
			};
		}
		return words;
	}

	public static String handResults(int hand) {
		if (hand >= 0 && hand < HAND_RESULTS.length) {
			if (HAND_RESULTS[hand] == null) {
				HAND_RESULTS[hand] = "Hand " + hand + " results";
			}
			return HAND_RESULTS[hand];
		}
		return "Hand " + hand + " results";
	}

	private static final String[] HAND_RESULTS = new String[64];

	public static final String SUDDEN_DEATH = "Tied for first: sudden death, one card each.";

	public static String widowSwap(String who, boolean swapped) {
		return who + (swapped ? " swaps a card with the widow." : " keeps their hand.");
	}

	public static String pickedTrump(String who, Suit suit) {
		return (who == null ? "You pick " : who + " picks ") + suit.name().toLowerCase(Locale.US) + " as trump.";
	}

	static String singular(Suit suit) {
		String n = suit.name().toLowerCase(Locale.US);
		return n.substring(0, n.length() - 1);
	}

	static String percent(double share) {
		return Math.round(share * 100) + "%";
	}

	public static String[][] campaignRows(Campaign progress) {
		int tables = 0, finals = 0, champions = 0, shots = 0, shotsMade = 0, badges = 0;
		for (Chapter c : Chapter.values()) {
			tables += progress.won(c, Stage.TABLE) ? 1 : 0;
			finals += progress.won(c, Stage.FINAL) ? 1 : 0;
			champions += progress.cleared(c) ? 1 : 0;
			shots += TrickShots.of(c).size();
			shotsMade += progress.madeIn(c);
		}
		for (Badge b : Badge.values()) {
			badges += progress.has(b) ? 1 : 0;
		}
		int chapters = Chapter.values().length;
		return new String[][] {
				{ "Tables won", tables + " of " + chapters },
				{ "Trick shots made", shotsMade + " of " + shots },
				{ "Final tables won", finals + " of " + chapters },
				{ "Champions beaten", champions + " of " + chapters },
				{ "Badges earned", (champions + badges) + " of " + (chapters + Badge.values().length) } };
	}

	public static String[][] gameRows(Stats.Totals t) {
		boolean g = t.anyGames();
		return new String[][] {
				{ "Games played", String.valueOf(t.games) },
				{ "Games won", g ? t.wins + "  (" + percent(t.winRate()) + ")" : NONE },
				{ "Winning streak", g ? t.streak + "  (best " + t.bestStreak + ")" : NONE },
				{ "Average finish", g ? String.format(Locale.US, "%.1f", t.averagePlace()) : NONE },
				{ "Perfect games", g ? String.valueOf(t.perfect) : NONE },
				{ "Nemesis", t.nemesis() >= 0 ? Player.byId(t.nemesis()).name : NONE } };
	}

	public static String[][] handRows(Stats.Totals t) {
		boolean hd = t.anyHands();
		int misses = t.over + t.under;
		return new String[][] {
				{ "Hands played", String.valueOf(t.hands) },
				{ "Bids made", hd ? percent(t.madeRate()) + "  (" + t.made + ")" : NONE },
				{ "Zero bids made", t.zeroBids > 0 ? t.zeroMade + " of " + t.zeroBids : NONE },
				{ "Misses: over / under", misses > 0 ? t.over + " / " + t.under : NONE },
				{ "Tricks won", hd ? t.tricks + "  (" + String.format(Locale.US, "%.1f", t.tricksPerHand()) + " a hand)" : NONE },
				{ "Points a hand", hd ? String.format(Locale.US, "%.1f", t.pointsPerHand()) : NONE },
				{ "Best hand", hd ? t.bestHand + " points" : NONE },
				{ "Worst hand", hd ? t.worstHand + " points" : NONE } };
	}
}
