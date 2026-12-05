package ohheck.table;

import java.util.Random;

import ohheck.platform.GameOptions;

/*
 * Separate random streams for seating, the bots and the deck, so drawing more from one leaves
 * the screenshot run's seeded game unchanged.
 */
final class TableStreams {

	final Random seating, bots, deck;

	TableStreams(Long seed) {
		seating = GameOptions.random(seed, 0x5EA7L);
		bots = GameOptions.random(seed, 0xB075L);
		deck = GameOptions.random(seed, 0xDEC4L);
	}
}
