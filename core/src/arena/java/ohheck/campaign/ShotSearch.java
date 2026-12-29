package ohheck.campaign;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ohheck.campaign.TrickShot.Goal;
import ohheck.players.Bot;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Deck;
import ohheck.rules.HandOrder;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.rules.Opening;
import ohheck.rules.Rank;
import ohheck.rules.Suit;

/*
 * Finds deals for the trick shots: deals random hands under a shot's chapter rules and opening, writes the others'
 * bids as their players would bid (with a shot's own twist on the champion's), walks every line of yours, and prints
 * the deals that pass the shot's test as TrickShots entries. Run: ShotSearch <shot id> [tries].
 */
final class ShotSearch {

	private record Spec(String id, Chapter chapter, Goal goal, int rival, int cards, boolean youDeal, boolean youChoose,
			Opening opening, int widowCards) {
	}

	private static int[] count(TrickShot s, List<String> firstChoices, List<int[]> perChoice) {
		int[] all = new int[2];
		walk(s, new ArrayList<Move>(), all, firstChoices, perChoice);
		return all;
	}

	private static void walk(TrickShot s, List<Move> mine, int[] all, List<String> firsts, List<int[]> per) {
		Match p = s.replay(mine);
		if (TrickShot.over(p)) {
			all[1]++;
			all[0] += s.reached(p) ? 1 : 0;
			if (!mine.isEmpty()) {
				String key = mine.get(0).toString();
				int i = firsts.indexOf(key);
				if (i < 0) {
					firsts.add(key);
					per.add(new int[2]);
					i = firsts.size() - 1;
				}
				per.get(i)[1]++;
				per.get(i)[0] += s.reached(p) ? 1 : 0;
			}
			return;
		}
		for (Move m : choices(p)) {
			mine.add(m);
			walk(s, mine, all, firsts, per);
			mine.remove(mine.size() - 1);
		}
	}

	static List<Move> choices(Match m) {
		List<Move> out = new ArrayList<Move>();
		switch (m.phase()) {
		case BIDDING -> {
			for (int b = 0; b <= m.handSize(); b++) {
				if (m.isLegalBid(b)) {
					out.add(new Move.Bid(0, b));
				}
			}
		}
		case PICKING_TRUMP -> {
			for (Suit suit : Suit.values()) {
				out.add(new Move.PickTrump(0, suit));
			}
		}
		case SWAPPING -> {
			out.add(new Move.SwapWidow(0, null, null));
			for (Card give : m.hand(0)) {
				for (Card take : m.widow()) {
					out.add(new Move.SwapWidow(0, give, take));
				}
			}
		}
		default -> {
			for (Card c : m.legalPlays(0)) {
				out.add(new Move.Play(0, c));
			}
		}
		}
		return out;
	}

	private static String codes(List<Card> cards) {
		StringBuilder sb = new StringBuilder();
		for (Card c : cards) {
			sb.append(sb.length() == 0 ? "" : " ").append(c.code());
		}
		return sb.toString();
	}

	private static int trumpsAndAces(List<Card> hand, Suit trump) {
		int n = 0;
		for (Card c : hand) {
			n += c.suit() == trump || c.rank() == Rank.ACE ? 1 : 0;
		}
		return n;
	}

	public static void main(String[] args) {
		String id = args[0];
		int tries = args.length > 1 ? Integer.parseInt(args[1]) : 4000;
		Spec spec = spec(id);
		int found = 0;
		for (int t = 0; t < tries && found < 4; t++) {
			Random rng = new Random(t * 7919L + id.hashCode());
			TrickShot probe = new TrickShot(id, id, spec.chapter, spec.goal).against(spec.rival)
					.dealt(null, 0, new int[4], Opening.NONE, "", "AS");
			Deck deck = Deck.shuffled(rng, probe.rules());
			List<List<Card>> hands = new ArrayList<List<Card>>();
			for (int s = 0; s < 4; s++) {
				hands.add(deck.deal(spec.cards));
			}
			Card trump = deck.deal();
			List<Card> widow = spec.widowCards > 0 ? deck.deal(spec.widowCards) : List.of();
			int dealer = spec.youDeal ? 0 : 1 + rng.nextInt(3);
			Opening opening = new Opening(spec.opening.streaks(), spec.opening.scores(), spec.opening.bags(), spec.opening.picker(), widow,
					spec.opening.suddenDeath());
			if (!accept(id, hands, trump)) {
				continue;
			}
			int[] bids = writtenBids(spec, probe, hands, trump, dealer, opening, rng);
			if (bids == null) {
				continue;
			}
			String[] handCodes = new String[4];
			for (int s = 0; s < 4; s++) {
				handCodes[s] = codes(hands.get(s));
			}
			String trumpCode = spec.chapter.rules().order == HandOrder.UP && spec.goal == Goal.NAME_THE_TRUMP ? trump.code()
					: trump.code();
			TrickShot shot = new TrickShot(id, id, spec.chapter, spec.goal).against(spec.rival)
					.dealt(trumpCode, dealer, bids, opening, handCodes);
			List<String> firsts = new ArrayList<String>();
			List<int[]> per = new ArrayList<int[]>();
			int[] r;
			try {
				r = count(shot, firsts, per);
			} catch (RuntimeException e) {
				continue;
			}
			if (r[0] == 0 || r[0] * 4 > r[1] && spec.goal != Goal.SUDDEN_DEATH) {
				continue;
			}
			int winningFirsts = 0;
			for (int[] c : per) {
				winningFirsts += c[0] > 0 ? 1 : 0;
			}
			boolean choosing = spec.youChoose || spec.goal == Goal.NAME_THE_TRUMP || spec.goal == Goal.MEND_THE_HAND;
			if (choosing && winningFirsts != 1) {
				continue;
			}
			if (spec.goal == Goal.MEND_THE_HAND && per.get(0)[0] > 0) {
				continue;
			}
			if (id.equals("big-call") && !bigWins(firsts, per)) {
				continue;
			}
			found++;
			StringBuilder line = new StringBuilder();
			line.append(String.format("%s: %d of %d lines; first choices:", id, r[0], r[1]));
			for (int i = 0; i < firsts.size(); i++) {
				line.append(" ").append(firsts.get(i)).append("=").append(per.get(i)[0]).append("/").append(per.get(i)[1]);
			}
			System.out.println(line);
			System.out.printf("  trump %s dealer %d bids {%d, %d, %d, %d} widow [%s]%n  hands \"%s\", \"%s\", \"%s\", \"%s\"%n", trumpCode,
					dealer, bids[0], bids[1], bids[2], bids[3], codes(widow), handCodes[0], handCodes[1], handCodes[2], handCodes[3]);
		}
		System.out.println(found + " found");
	}

	private static boolean bigWins(List<String> firsts, List<int[]> per) {
		for (int i = 0; i < firsts.size(); i++) {
			if (per.get(i)[0] > 0) {
				String f = firsts.get(i);
				return Integer.parseInt(f.substring(f.lastIndexOf(' ') + 1)) >= 3;
			}
		}
		return false;
	}

	private static boolean accept(String id, List<List<Card>> hands, Card trump) {
		if (id.equals("break-trumps")) {
			return hands.get(0).contains(Card.of(Rank.ACE, trump.suit())) && hands.get(0).contains(Card.of(Rank.KING, trump.suit()));
		}
		return true;
	}

	private static int[] writtenBids(Spec spec, TrickShot probe, List<List<Card>> hands, Card trump, int dealer, Opening opening,
			Random rng) {
		int[] placeholder = { spec.youChoose ? -1 : 0, 0, 0, 0 };
		TrickShot shell = new TrickShot(spec.id, spec.id, spec.chapter, spec.goal).against(spec.rival)
				.dealt(trump.code(), dealer, placeholder, opening, codes(hands.get(0)), codes(hands.get(1)), codes(hands.get(2)), codes(hands.get(3)));
		Match m = shell.deal();
		int[] bids = new int[4];
		Bot[] bots = new Bot[4];
		for (int s = 1; s < 4; s++) {
			bots[s] = shell.player(s).habitBot(new Random(s));
		}
		Bot yours = Difficulty.NORMAL.bot(new Random(9));
		if (m.phase() == Match.Phase.PICKING_TRUMP) {
			m.apply(yours.chooseMove(m.view(0)));
		}
		if (m.phase() == Match.Phase.SWAPPING) {
			m.apply(new Move.SwapWidow(0, null, null));
		}
		while (m.phase() == Match.Phase.BIDDING) {
			int s = m.currentSeat();
			int b = s == Seating.YOU ? yours.chooseBid(m.view(s)) : bots[s].chooseBid(m.view(s));
			if (s == 2 && spec.id.equals("count-trumps") || s == 2 && spec.id.equals("draw-trumps")) {
				b = Math.min(m.handSize(), trumpsAndAces(hands.get(2), trump.suit()));
			}
			if (s == 2 && spec.id.equals("greeds-price")) {
				b = Math.min(m.handSize(), b + 1);
			}
			if (spec.goal == Goal.NAME_THE_TRUMP && s == Seating.YOU) {
				b = Math.min(m.handSize(), 3);
			}
			if (spec.goal == Goal.MEND_THE_HAND && s == Seating.YOU) {
				b = 2;
			}
			if (spec.id.equals("blind-zero") && s == Seating.YOU) {
				b = 1;
			}
			if (!m.isLegalBid(b)) {
				return null;
			}
			bids[s] = b;
			m.placeBid(s, b);
		}
		if (spec.youChoose) {
			bids[0] = -1;
		}
		return bids;
	}

	private static Spec spec(String id) {
		Opening none = Opening.NONE;
		return switch (id) {
		case "count-trumps" -> new Spec(id, Chapter.ONE, Goal.CHOOSE_THE_BID, -1, 4, true, true, none, 0);
		case "keep-streak" -> new Spec(id, Chapter.ONE, Goal.MAKE_IT, -1, 4, false, false,
				new Opening(new int[] { 2, 0, 0, 0 }, null, null, -1, List.of(), false), 0);
		case "draw-trumps" -> new Spec(id, Chapter.ONE, Goal.SET_THEM, 2, 4, false, false,
				new Opening(new int[] { 0, 0, 2, 0 }, null, null, -1, List.of(), false), 0);
		case "name-trump" -> new Spec(id, Chapter.TWO, Goal.NAME_THE_TRUMP, -1, 5, false, false,
				new Opening(null, null, null, 0, List.of(), false), 0);
		case "greeds-price" -> new Spec(id, Chapter.TWO, Goal.SET_THEM, 2, 4, false, false, none, 0);
		case "big-call" -> new Spec(id, Chapter.TWO, Goal.CHOOSE_THE_BID, -1, 5, true, true, none, 0);
		case "behind-curtain" -> new Spec(id, Chapter.THREE, Goal.CHOOSE_THE_BID, -1, 4, true, true, none, 0);
		case "break-trumps" -> new Spec(id, Chapter.THREE, Goal.SET_THEM, 2, 4, false, false, none, 0);
		case "sudden-death" -> new Spec(id, Chapter.THREE, Goal.SUDDEN_DEATH, -1, 1, false, true,
				new Opening(null, new int[] { 7, 5, 7, 4 }, null, -1, List.of(), true), 0);
		case "widows-gift" -> new Spec(id, Chapter.FOUR, Goal.MEND_THE_HAND, -1, 4, false, false,
				new Opening(null, null, null, 0, List.of(), false), 2);
		case "long-count" -> new Spec(id, Chapter.FOUR, Goal.MAKE_IT, -1, 6, false, false, none, 0);
		case "dealers-choice" -> new Spec(id, Chapter.TWO, Goal.NAME_THE_TRUMP, -1, 4, true, true,
				new Opening(null, null, null, 0, List.of(), false), 0);
		case "blind-zero" -> new Spec(id, Chapter.THREE, Goal.MAKE_IT, -1, 4, false, false, none, 0);
		case "over-the-line" -> new Spec(id, Chapter.FOUR, Goal.MAKE_IT, -1, 5, false, false,
				new Opening(null, new int[] { 41, 38, 44, 35 }, new int[] { 9, 4, 6, 2 }, -1, List.of(), false), 0);
		case "the-hook" -> new Spec(id, Chapter.FOUR, Goal.SET_THEM, 2, 4, true, true, none, 0);
		default -> throw new IllegalArgumentException(id);
		};
	}
}
