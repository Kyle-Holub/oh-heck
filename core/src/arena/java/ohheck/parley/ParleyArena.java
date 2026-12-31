package ohheck.parley;

import java.util.Random;

import ohheck.rules.Suit;

/*
 * Measures the other player at a parley, at each level of care, against one who does everything by chance and one who
 * plays as well as he can: ParleyArena [parleys]. Prints how often he wins, the bids each makes and his slowest move.
 */
public final class ParleyArena {

	private static final double[] CARE = { 0, 0.45, 0.6, 0.75, 0.9, 1 };
	private static final int WARMING_UP = 20;
	private static final int[][] SEATED = { { 10, 11 }, { 12, 13 }, { 14, 15 }, { 16, 17 }, { 19, 20 } };
	private static final int BUILDER = 4, TURN = 5, VOIDS = 8;

	private ParleyArena() {
	}

	public static void main(String[] args) {
		int parleys = args.length > 0 ? Integer.parseInt(args[0]) : 1000;
		for (double yourCare : new double[] { 0, 1 }) {
			for (double care : CARE) {
				measure(care, yourCare, parleys);
			}
		}
	}

	private static void measure(double care, double yourCare, int parleys) {
		int won = 0, his = 0, yours = 0;
		long slowest = 0;
		Random rng = new Random(7);
		for (int n = 0; n < parleys; n++) {
			Parley p = new Parley(Suit.SPADES, rng);
			ParleyBot bot = new ParleyBot(care, rng), you = new ParleyBot(yourCare, rng);
			while (p.phase() != Parley.Phase.OVER) {
				long start = System.nanoTime();
				step(p, bot, you, rng);
				slowest = n < WARMING_UP ? 0 : Math.max(slowest, System.nanoTime() - start);
			}
			won += p.winner() == Parley.HIM ? 1 : 0;
			his += p.made(Parley.HIM);
			yours += p.made(Parley.YOU);
		}
		System.out.printf("care %.1f against %.0f: he wins %.1f%%, makes %.2f bids to %.2f, slowest move %d ms%n", care, yourCare, 100.0 * won / parleys,
				(double) his / parleys, (double) yours / parleys, slowest / 1_000_000);
	}

	private static Parley fromYourSide(Parley p, Random rng) {
		ParleySave s = p.snapshot();
		int[] n = s.numbers();
		for (int[] pair : SEATED) {
			int yours = n[pair[0]];
			n[pair[0]] = n[pair[1]];
			n[pair[1]] = yours;
		}
		n[BUILDER] = 1 - n[BUILDER];
		n[TURN] = 1 - n[TURN];
		n[VOIDS] = 0;
		return new Parley(p.trump(), rng, new ParleySave(s.trump(), n, s.his(), s.yours(), s.house(), s.deck()));
	}

	private static void step(Parley p, ParleyBot bot, ParleyBot you, Random rng) {
		switch (p.phase()) {
		case BUILDING -> p.choose(p.builder(), p.builder() == Parley.HIM ? bot.keeps(p) : you.keeps(fromYourSide(p, rng)));
		case BIDDING -> p.bid(you.bid(fromYourSide(p, rng)), bot.bid(p));
		case LEADING -> {
			ParleyBot.Play play = play(p, bot, you, rng);
			p.lead(play.card(), play.houseCard());
		}
		case ANSWERING -> p.answer(play(p, bot, you, rng).card());
		case ROUND_OVER -> p.nextRound();
		case LEVEL -> p.suddenDeath();
		case OVER -> {
		}
		}
	}

	private static ParleyBot.Play play(Parley p, ParleyBot bot, ParleyBot you, Random rng) {
		return p.turn() == Parley.HIM ? bot.play(p) : you.play(fromYourSide(p, rng));
	}
}
