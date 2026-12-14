package ohheck.table;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.Test;

import ohheck.rules.Rank;

public class DealerPickTest {

	private static DealerPick drawn(int dealer, int players, long seed) {
		DealerPick pick = new DealerPick();
		pick.drawFrom(new Random(seed));
		pick.start(dealer, players);
		return pick;
	}

	@Test
	public void aShowdownStillTossesTheCoin() {
		assertTrue(drawn(0, 2, 1).coin());
		assertFalse(drawn(0, 3, 1).coin());
		assertFalse(drawn(0, 4, 1).coin());
	}

	@Test
	public void theCoinsLightStopsOnTheDealer() {
		for (int dealer = 0; dealer < 2; dealer++) {
			DealerPick pick = drawn(dealer, 2, 1);
			assertEquals(dealer, pick.litSeat(pick.landedAt()));
			assertEquals(dealer, pick.litSeat(pick.length()));
			assertEquals("no seat is lit while the coin appears", -1, pick.litSeat(DealerPick.COIN_APPEAR / 2));
		}
	}

	@Test
	public void theDealerAlwaysDrawsTheOneHighCard() {
		for (int players = 3; players <= 4; players++) {
			for (int dealer = 0; dealer < players; dealer++) {
				for (long seed = 0; seed < 50; seed++) {
					DealerPick pick = drawn(dealer, players, seed);
					Set<Rank> ranks = new HashSet<>();
					for (int seat = 0; seat < players; seat++) {
						assertTrue("no two cards share a rank", ranks.add(pick.card(seat).rank()));
						if (seat != dealer) {
							assertTrue(pick.card(dealer).rank().outranks(pick.card(seat).rank()));
						}
					}
				}
			}
		}
	}

	@Test
	public void theCardsTurnRoundTheTableAndTheLightEndsOnTheDealer() {
		DealerPick pick = drawn(2, 4, 7);
		int first = 0;
		for (int seat = 1; seat < 4; seat++) {
			if (pick.turnedFrom(seat) < pick.turnedFrom(first)) {
				first = seat;
			}
		}
		int next = (first + 1) % 4;
		assertEquals(first, pick.litSeat(pick.turnedFrom(first) + 0.01f));
		assertEquals(next, pick.litSeat(pick.turnedFrom(next) + 0.01f));
		for (int seat = 0; seat < 4; seat++) {
			assertTrue(pick.dealtFrom(seat) + DealerPick.FLIGHT < pick.turnedFrom(seat));
			assertTrue(pick.turnedFrom(seat) + DealerPick.FLIP <= pick.landedAt());
		}
		assertEquals(-1, pick.litSeat(pick.gather()));
		assertEquals(2, pick.litSeat(pick.landedAt()));
		assertFalse(pick.settled(pick.landedAt()));
		assertTrue(pick.settled(pick.landedAt() + DealerPick.CHIP_FLIGHT));
		assertTrue(pick.sweepFrom() > pick.landedAt() + DealerPick.CHIP_FLIGHT);
	}

	@Test
	public void aFastGameTurnsEveryCardAtOnceAndDrawsSooner() {
		DealerPick slow = drawn(1, 4, 3), fast = drawn(1, 4, 3);
		fast.fast(true);
		for (int seat = 1; seat < 4; seat++) {
			assertEquals(fast.turnedFrom(0), fast.turnedFrom(seat), 0);
		}
		assertEquals("no seat is lit while the cards turn together", -1, fast.litSeat(fast.turnedFrom(0)));
		assertTrue(fast.length() < slow.length() / 1.5f);
	}

	@Test
	public void theDrawWaitsForTheTablesOpeningToClear() {
		DealerPick open = drawn(1, 4, 3), covered = drawn(1, 4, 3);
		covered.waitFor(0.85f);
		assertEquals(open.dealtFrom(0) + 0.85f, covered.dealtFrom(0), 1e-5f);
		assertEquals(open.length() + 0.85f, covered.length(), 1e-5f);
		covered.start(1, 4);
		assertEquals("a new game's draw starts with no wait of its own", 0, covered.opensAt(), 0);
	}
}
