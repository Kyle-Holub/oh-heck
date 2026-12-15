package ohheck.rules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/* A Match as "key=value" lines, for saving. */
final class MatchCodec {

	private MatchCodec() {
	}

	private static final String FORMAT = "oh-heck-match-10", NO_TRUMP = "-";

	static String encode(Match m) {
		StringBuilder sb = new StringBuilder(FORMAT).append('\n');
		line(sb, "rules", m.rules().code());
		line(sb, "players", String.valueOf(m.players));
		line(sb, "phase", m.phase.name());
		line(sb, "hand", String.valueOf(m.handIndex));
		line(sb, "dealer", String.valueOf(m.dealer));
		line(sb, "current", String.valueOf(m.current));
		line(sb, "clock", Float.toString(m.clock));
		line(sb, "trump", m.trumpCard == null ? NO_TRUMP : m.trumpCard.code());
		line(sb, "picked", m.pickedTrump == null ? NO_TRUMP : m.pickedTrump.name());
		line(sb, "widow", cards(m.widow));
		for (int s = 0; s < m.players; s++) {
			line(sb, "hand" + s, cards(m.hands.get(s)));
		}
		StringBuilder b = new StringBuilder();
		for (int s = 0; s < m.players; s++) {
			b.append(s > 0 ? "," : "").append(m.bids[s] == Match.NO_BID ? "-" : String.valueOf(m.bids[s]));
		}
		line(sb, "bids", b.toString());
		line(sb, "tricks", ints(m.tricks));
		line(sb, "scores", ints(m.scores));
		line(sb, "points", ints(m.lastHandPoints));
		line(sb, "streaks", ints(m.streaks));
		line(sb, "bags", ints(m.bags));
		line(sb, "bagPenalties", ints(m.bagPenalties));
		line(sb, "trick", cards(m.trick.cards));
		line(sb, "trickSeats", seats(m.trick.seats));
		line(sb, "last", cards(m.lastTrick));
		line(sb, "lastSeats", seats(m.lastTrickSeats));
		line(sb, "lastWinner", String.valueOf(m.lastTrickWinner));
		line(sb, "pastBids", hands(m.pastBids));
		line(sb, "pastTricks", hands(m.pastTricks));
		line(sb, "pastPoints", hands(m.pastPoints));
		line(sb, "history", cards(m.history));
		line(sb, "historySeats", seats(m.historySeats));
		return sb.toString();
	}

	static Match decode(String saved, Random rng) {
		try {
			String[] lines = saved.split("\n");
			String format = lines[0].trim();
			if (!format.equals(FORMAT)) {
				throw new IllegalArgumentException("Not a saved game");
			}
			Map<String, String> v = keyValues(lines);
			Match m = new Match(Integer.parseInt(req(v, "players")), rng, RuleSet.parse(req(v, "rules")));
			readHand(m, v);
			readSeats(m, v);
			readTricks(m, v);
			check(m);
			return m;
		} catch (RuntimeException e) {
			throw new IllegalArgumentException("Corrupt saved game: " + e.getMessage(), e);
		}
	}

	private static Map<String, String> keyValues(String[] lines) {
		Map<String, String> v = new HashMap<String, String>();
		for (int i = 1; i < lines.length; i++) {
			int eq = lines[i].indexOf('=');
			if (eq > 0) {
				v.put(lines[i].substring(0, eq), lines[i].substring(eq + 1).trim());
			}
		}
		return v;
	}

	private static void readHand(Match m, Map<String, String> v) {
		m.phase = Match.Phase.valueOf(req(v, "phase"));
		m.handIndex = Integer.parseInt(req(v, "hand"));
		m.dealer = Integer.parseInt(req(v, "dealer"));
		m.current = Integer.parseInt(req(v, "current"));
		m.clock = Float.parseFloat(req(v, "clock"));
		String trump = req(v, "trump");
		m.trumpCard = trump.equals(NO_TRUMP) ? null : Card.parse(trump);
		String picked = req(v, "picked");
		m.pickedTrump = picked.equals(NO_TRUMP) ? null : Suit.valueOf(picked);
		m.widow.addAll(parseCards(req(v, "widow")));
	}

	private static void readSeats(Match m, Map<String, String> v) {
		for (int s = 0; s < m.players; s++) {
			m.hands.set(s, parseCards(req(v, "hand" + s)));
		}
		String[] b = req(v, "bids").split(",");
		int[] t = parseInts(req(v, "tricks"), m.players), sc = parseInts(req(v, "scores"), m.players),
				pt = parseInts(req(v, "points"), m.players), st = parseInts(req(v, "streaks"), m.players),
				bg = parseInts(req(v, "bags"), m.players), bp = parseInts(req(v, "bagPenalties"), m.players);
		for (int s = 0; s < m.players; s++) {
			m.bids[s] = b[s].equals("-") ? Match.NO_BID : Integer.parseInt(b[s]);
			m.tricks[s] = t[s];
			m.scores[s] = sc[s];
			m.lastHandPoints[s] = pt[s];
			m.streaks[s] = st[s];
			m.bags[s] = bg[s];
			m.bagPenalties[s] = bp[s];
		}
	}

	private static void readTricks(Match m, Map<String, String> v) {
		m.trick.cards.addAll(parseCards(req(v, "trick")));
		m.trick.seats.addAll(parseSeats(req(v, "trickSeats")));
		m.lastTrick = Collections.unmodifiableList(parseCards(req(v, "last")));
		m.lastTrickSeats = Collections.unmodifiableList(parseSeats(req(v, "lastSeats")));
		m.lastTrickWinner = Integer.parseInt(req(v, "lastWinner"));
		m.history.addAll(parseCards(req(v, "history")));
		m.historySeats.addAll(parseSeats(req(v, "historySeats")));
		m.pastBids.addAll(parseHands(req(v, "pastBids"), m.players));
		m.pastTricks.addAll(parseHands(req(v, "pastTricks"), m.players));
		m.pastPoints.addAll(parseHands(req(v, "pastPoints"), m.players));
	}

	private static String hands(List<int[]> perHand) {
		StringBuilder sb = new StringBuilder();
		for (int[] hand : perHand) {
			sb.append(sb.length() > 0 ? ";" : "").append(ints(hand));
		}
		return sb.toString();
	}

	private static List<int[]> parseHands(String s, int players) {
		List<int[]> list = new ArrayList<int[]>();
		for (String hand : s.isEmpty() ? new String[0] : s.split(";")) {
			list.add(parseInts(hand, players));
		}
		return list;
	}

	private static void line(StringBuilder sb, String key, String value) {
		sb.append(key).append('=').append(value).append('\n');
	}

	private static String req(Map<String, String> v, String key) {
		String s = v.get(key);
		if (s == null) {
			throw new IllegalArgumentException("Missing " + key);
		}
		return s;
	}

	private static String cards(List<Card> cs) {
		StringBuilder sb = new StringBuilder();
		for (Card c : cs) {
			sb.append(sb.length() > 0 ? "," : "").append(c.code());
		}
		return sb.toString();
	}

	private static List<Card> parseCards(String s) {
		List<Card> list = new ArrayList<Card>();
		for (String p : s.isEmpty() ? new String[0] : s.split(",")) {
			list.add(Card.parse(p.trim()));
		}
		return list;
	}

	private static String seats(List<Integer> seats) {
		StringBuilder sb = new StringBuilder();
		for (Integer i : seats) {
			sb.append(sb.length() > 0 ? "," : "").append(i);
		}
		return sb.toString();
	}

	private static List<Integer> parseSeats(String s) {
		List<Integer> list = new ArrayList<Integer>();
		for (String p : s.isEmpty() ? new String[0] : s.split(",")) {
			list.add(Integer.valueOf(p));
		}
		return list;
	}

	private static String ints(int[] a) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < a.length; i++) {
			sb.append(i > 0 ? "," : "").append(a[i]);
		}
		return sb.toString();
	}

	private static int[] parseInts(String s, int n) {
		String[] p = s.split(",");
		if (p.length != n) {
			throw new IllegalArgumentException("Expected " + n + " values");
		}
		int[] a = new int[n];
		for (int i = 0; i < n; i++) {
			a[i] = Integer.parseInt(p[i]);
		}
		return a;
	}

	static void check(Match m) {
		boolean pastLastHand = m.handIndex >= m.rules().numberOfHands() && !m.rules().handsWon;
		require(m.handIndex >= 0 && !pastLastHand, "hand " + m.handIndex + " is out of range");
		require(m.dealer >= 0 && m.dealer < m.players, "dealer " + m.dealer + " is not a seat");
		require(m.current >= 0 && m.current < m.players, "current " + m.current + " is not a seat");
		require(m.clock >= 0 && m.clock < Float.POSITIVE_INFINITY, "clock " + m.clock + " is not a time");
		require(m.trick.cards.size() == m.trick.seats.size(), "the trick's cards and seats differ in number");
		require(m.trick.size() < m.players, "the trick holds a card from every seat");
		require(m.history.size() == m.historySeats.size(), "the history's cards and seats differ in number");
		Set<Card> seen = new HashSet<Card>();
		if (m.trumpCard != null) {
			seen.add(m.trumpCard);
		}
		List<List<Card>> places = new ArrayList<List<Card>>(m.hands);
		places.add(m.widow);
		places.add(m.trick.cards);
		for (List<Card> place : places) {
			for (Card c : place) {
				require(seen.add(c), "card appears twice: " + c);
			}
		}
	}

	private static void require(boolean holds, String problem) {
		if (!holds) {
			throw new IllegalArgumentException("Inconsistent game state: " + problem);
		}
	}
}
