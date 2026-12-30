package ohheck.parley;

import java.util.Random;

import ohheck.rules.Suit;

/*
 * Measures the other player at a parley against one who does everything by chance, at each level of care:
 * ParleyArena [parleys]. Prints how often he wins, the bids each makes and how long he thinks at most.
 */
public final class ParleyArena {

	private static final double[] CARE = { 0, 0.5, 1 };

	private ParleyArena() {
	}

	public static void main(String[] args) {
		int parleys = args.length > 0 ? Integer.parseInt(args[0]) : 1000;
		for (double care : CARE) {
			measure(care, parleys);
		}
	}

	private static void measure(double care, int parleys) {
		int won = 0, his = 0, yours = 0;
		long slowest = 0;
		Random rng = new Random(7);
		for (int n = 0; n < parleys; n++) {
			Parley p = new Parley(Suit.SPADES, rng);
			ParleyBot bot = new ParleyBot(care, rng);
			while (p.phase() != Parley.Phase.OVER) {
				long start = System.nanoTime();
				step(p, bot, rng);
				slowest = n < 20 ? 0 : Math.max(slowest, System.nanoTime() - start);
			}
			won += p.winner() == Parley.HIM ? 1 : 0;
			his += p.made(Parley.HIM);
			yours += p.made(Parley.YOU);
		}
		System.out.printf("care %.1f: he wins %.1f%%, makes %.2f bids to %.2f, slowest move %d ms%n", care, 100.0 * won / parleys,
				(double) his / parleys, (double) yours / parleys, slowest / 1_000_000);
	}

	private static void step(Parley p, ParleyBot bot, Random rng) {
		switch (p.phase()) {
		case BUILDING -> p.choose(p.builder(), p.builder() == Parley.HIM ? bot.keeps(p) : rng.nextBoolean());
		case BIDDING -> p.bid(chance(p, rng), bot.bid(p));
		case LEADING, ANSWERING -> play(p, bot, rng);
		case ROUND_OVER -> p.nextRound();
		case LEVEL -> p.suddenDeath();
		case OVER -> {
		}
		}
	}

	private static int chance(Parley p, Random rng) {
		int bid;
		do {
			bid = rng.nextInt(Parley.ROUNDS);
		} while (!p.canBid(Parley.YOU, bid));
		return bid;
	}

	private static void play(Parley p, ParleyBot bot, Random rng) {
		boolean leading = p.phase() == Parley.Phase.LEADING;
		ParleyBot.Play play = p.turn() == Parley.HIM ? bot.play(p) : null;
		while (play == null) {
			ParleyBot.Play tried = new ParleyBot.Play(rng.nextInt(Parley.HAND), leading ? rng.nextInt(Parley.HAND) : p.foughtOver());
			play = p.canPlay(Parley.YOU, tried.card(), tried.houseCard()) ? tried : null;
		}
		if (leading) {
			p.lead(play.card(), play.houseCard());
		} else {
			p.answer(play.card());
		}
	}
}
