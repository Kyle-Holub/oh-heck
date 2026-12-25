package ohheck.table;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PayoffTest {

	@Test
	public void aBiggerBidIsNeverWorthLess() {
		for (int bid = 1; bid <= 13; bid++) {
			Payoff smaller = new Payoff(bid - 1, false), bigger = new Payoff(bid, false);
			assertTrue(bigger.sparks() >= smaller.sparks());
			assertTrue(bigger.shake() >= smaller.shake());
			assertTrue(bigger.force() >= smaller.force());
			assertTrue(bigger.coins() >= smaller.coins());
		}
	}

	@Test
	public void aSmallBidDoesNotShakeTheTable() {
		assertEquals(0, new Payoff(0, false).shake(), 0);
		assertEquals(0, new Payoff(1, false).shake(), 0);
	}

	@Test
	public void winningEveryTrickPaysMore() {
		assertTrue(new Payoff(5, true).sparks() > new Payoff(5, false).sparks());
	}
}
