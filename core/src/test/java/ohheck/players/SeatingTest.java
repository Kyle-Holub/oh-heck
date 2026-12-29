package ohheck.players;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.Test;

public class SeatingTest {

	@Test
	public void readsBackWhatItWrites() {
		Seating s = Seating.of(4, 10, 1);
		assertEquals("4,10,1", s.encode());
		assertEquals(s, Seating.parse(s.encode()));
		assertEquals(10, s.idAt(2));
		assertEquals(Player.byId(1), s.at(3));
	}

	@Test
	public void shufflingKeepsTheSamePlayersAndMovesThem() {
		Seating s = Seating.of(4, 10, 1);
		Set<String> orders = new HashSet<String>();
		Random rng = new Random(1);
		for (int i = 0; i < 200; i++) {
			Seating mixed = s.shuffled(rng);
			int[] ids = mixed.ids();
			Arrays.sort(ids);
			assertArrayEquals(new int[] { 1, 4, 10 }, ids);
			orders.add(mixed.encode());
		}
		assertEquals(6, orders.size());
	}

	@Test
	public void seatsTwoAtAThreeHandedTable() {
		Seating s = Seating.of(4, 10);
		assertEquals(Seating.TRIO_SEATS, s.players());
		assertEquals(s, Seating.parse("4,10"));
		assertEquals(Player.byId(10), s.at(2));
	}

	@Test
	public void onlyOneToThreeComputerPlayers() {
		assertThrows(IllegalArgumentException.class, () -> Seating.parse("4,10,1,2"));
		assertThrows(IllegalArgumentException.class, () -> Seating.parse("4,x,1"));
		assertThrows(IllegalArgumentException.class, () -> Seating.parse("4,99,1"));
		try {
			Seating.of(1, 2, 3, 5);
			assertTrue("four ids for three seats", false);
		} catch (IllegalArgumentException expected) {
		}
	}

	@Test(expected = IllegalArgumentException.class)
	public void yourSeatHasNoComputerPlayer() {
		Seating.of(4, 10, 1).idAt(Seating.YOU);
	}

	@Test
	public void knowsWhenSomeoneHasLeftTheRoster() {
		assertTrue(Seating.of(4, 10, 1).onRoster());
		assertFalse(Seating.of(4, 99, 1).onRoster());
	}
}
