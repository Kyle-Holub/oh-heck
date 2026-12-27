package ohheck.rules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

import ohheck.util.Ints;

/* A Match as "key=value" lines, for saving. The stock and the cards passed up are written only when hands are built by keep or refuse. */
final class MatchCodec {

	private MatchCodec() {
	}

	private static final String FORMAT = "oh-heck-match-10", NO_TRUMP = "-", NOT_YET = "-";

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
			line(sb, "hand" + s, cards(m.seats[s].hand));
		}
		line(sb, "bids", bids(m.seats));
		line(sb, "tricks", Ints.join(m.perSeat(s -> s.tricks)));
		line(sb, "scores", Ints.join(m.perSeat(s -> s.score)));
		line(sb, "points", Ints.join(m.perSeat(s -> s.lastHandPoints)));
		line(sb, "streaks", Ints.join(m.perSeat(s -> s.streak)));
		line(sb, "bags", Ints.join(m.perSeat(s -> s.bags)));
		line(sb, "bagPenalties", Ints.join(m.perSeat(s -> s.bagPenalties)));
		line(sb, "trick", cards(m.trick.cards));
		line(sb, "trickSeats", seats(m.trick.seats));
		line(sb, "last", cards(m.lastTrick));
		line(sb, "lastSeats", seats(m.lastTrickSeats));
		line(sb, "lastWinner", String.valueOf(m.lastTrickWinner));
		line(sb, "pastBids", perHand(m.scoredHands, ScoredHand::bids));
		line(sb, "pastTricks", perHand(m.scoredHands, ScoredHand::tricks));
		line(sb, "pastPoints", perHand(m.scoredHands, ScoredHand::points));
		line(sb, "history", cards(m.history));
		line(sb, "historySeats", seats(m.historySeats));
		if (m.rules().keepOrRefuse) {
			line(sb, "stock", cards(m.stock));
			for (int s = 0; s < m.players; s++) {
				line(sb, "passed" + s, cards(m.seats[s].passed));
			}
		}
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
			readScoredHands(m, v);
			readChoices(m, v);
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
		String[] bids = req(v, "bids").split(",");
		int[] tricks = perSeat(m, v, "tricks"), scores = perSeat(m, v, "scores"), points = perSeat(m, v, "points"),
				streaks = perSeat(m, v, "streaks"), bags = perSeat(m, v, "bags"), penalties = perSeat(m, v, "bagPenalties");
		for (int s = 0; s < m.players; s++) {
			Seat seat = m.seats[s];
			seat.hand = parseCards(req(v, "hand" + s));
			seat.bid = bids[s].equals(NOT_YET) ? Match.NO_BID : Integer.parseInt(bids[s]);
			seat.tricks = tricks[s];
			seat.score = scores[s];
			seat.lastHandPoints = points[s];
			seat.streak = streaks[s];
			seat.bags = bags[s];
			seat.bagPenalties = penalties[s];
		}
	}

	private static int[] perSeat(Match m, Map<String, String> v, String key) {
		return Ints.parse(req(v, key), m.players);
	}

	private static void readTricks(Match m, Map<String, String> v) {
		m.trick.cards.addAll(parseCards(req(v, "trick")));
		m.trick.seats.addAll(parseSeats(req(v, "trickSeats")));
		m.lastTrick = Collections.unmodifiableList(parseCards(req(v, "last")));
		m.lastTrickSeats = Collections.unmodifiableList(parseSeats(req(v, "lastSeats")));
		m.lastTrickWinner = Integer.parseInt(req(v, "lastWinner"));
		m.history.addAll(parseCards(req(v, "history")));
		m.historySeats.addAll(parseSeats(req(v, "historySeats")));
	}

	private static void readScoredHands(Match m, Map<String, String> v) {
		List<int[]> bids = parseHands(req(v, "pastBids"), m.players), tricks = parseHands(req(v, "pastTricks"), m.players),
				points = parseHands(req(v, "pastPoints"), m.players);
		for (int hand = 0; hand < bids.size(); hand++) {
			m.scoredHands.add(new ScoredHand(bids.get(hand), tricks.get(hand), points.get(hand)));
		}
	}

	private static void readChoices(Match m, Map<String, String> v) {
		if (!m.rules().keepOrRefuse) {
			return;
		}
		m.stock.addAll(parseCards(req(v, "stock")));
		for (int s = 0; s < m.players; s++) {
			m.seats[s].passed.addAll(parseCards(req(v, "passed" + s)));
		}
	}

	private static String bids(Seat[] seats) {
		StringBuilder sb = new StringBuilder();
		for (Seat s : seats) {
			sb.append(sb.length() > 0 ? "," : "").append(s.hasBid() ? String.valueOf(s.bid) : NOT_YET);
		}
		return sb.toString();
	}

	private static String perHand(List<ScoredHand> hands, Function<ScoredHand, int[]> value) {
		StringBuilder sb = new StringBuilder();
		for (ScoredHand hand : hands) {
			sb.append(sb.length() > 0 ? ";" : "").append(Ints.join(value.apply(hand)));
		}
		return sb.toString();
	}

	private static List<int[]> parseHands(String s, int players) {
		List<int[]> list = new ArrayList<int[]>();
		for (String hand : s.isEmpty() ? new String[0] : s.split(";")) {
			list.add(Ints.parse(hand, players));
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

	static void check(Match m) {
		boolean pastLastHand = m.handIndex >= m.rules().numberOfHands() && !m.rules().bidPlusOne;
		require(m.handIndex >= 0 && !pastLastHand, "hand " + m.handIndex + " is out of range");
		require(m.dealer >= 0 && m.dealer < m.players, "dealer " + m.dealer + " is not a seat");
		require(m.current >= 0 && m.current < m.players, "current " + m.current + " is not a seat");
		require(m.clock >= 0 && m.clock < Float.POSITIVE_INFINITY, "clock " + m.clock + " is not a time");
		require(m.trick.cards.size() == m.trick.seats.size(), "the trick's cards and seats differ in number");
		require(m.trick.size() < m.players, "the trick holds a card from every seat");
		require(m.history.size() == m.historySeats.size(), "the history's cards and seats differ in number");
		require(m.choosing() == !m.stock.isEmpty() && m.stock.size() % RuleSet.CHOICE_CARDS == 0, "the stock holds " + m.stock.size() + " cards");
		Set<Card> seen = new HashSet<Card>();
		if (m.trumpCard != null) {
			seen.add(m.trumpCard);
		}
		List<List<Card>> places = new ArrayList<List<Card>>();
		for (Seat s : m.seats) {
			places.add(s.hand);
			places.add(s.passed);
		}
		places.add(m.widow);
		places.add(m.stock);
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
