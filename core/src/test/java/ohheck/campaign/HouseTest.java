package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class HouseTest {

	private static House.Rule rule(List<House.Rule> rules, String label) {
		for (House.Rule r : rules) {
			if (r.label().equals(label)) {
				return r;
			}
		}
		throw new AssertionError("No " + label);
	}

	@Test
	public void everyTavernListsTheSameRowsInTheSameOrder() {
		List<House.Rule> first = House.of(Chapter.ONE, new Campaign());
		for (Chapter c : Chapter.values()) {
			List<House.Rule> rules = House.of(c, new Campaign());
			assertEquals(first.size(), rules.size());
			for (int i = 0; i < rules.size(); i++) {
				assertEquals(first.get(i).label(), rules.get(i).label());
			}
		}
	}

	@Test
	public void classicHasNoQuirksAndTheOthersMarkTheirs() {
		Campaign progress = new Campaign();
		for (House.Rule r : House.of(Chapter.ONE, progress)) {
			assertTrue(r.label(), r.mark() != House.Mark.QUIRK);
		}
		List<House.Rule> marathon = House.of(Chapter.FOUR, progress);
		assertEquals(House.Mark.QUIRK, rule(marathon, "Hands").mark());
		assertEquals(House.Mark.QUIRK, rule(marathon, "Bags").mark());
		assertEquals(House.Mark.USUAL, rule(marathon, "Bidding").mark());
		List<House.Rule> third = House.of(Chapter.THREE, progress);
		assertEquals(House.Mark.QUIRK, rule(third, "Bidding").mark());
		assertEquals(House.Mark.QUIRK, rule(third, "Trumps").mark());
		assertEquals(House.Mark.QUIRK, rule(House.of(Chapter.TWO, progress), "Scoring").mark());
	}

	@Test
	public void theChampionsRuleIsSealedUntilItsTableOpens() {
		Campaign progress = new Campaign();
		House.Rule sealed = rule(House.of(Chapter.ONE, progress), "Champion's rule");
		assertEquals(House.Mark.SEALED, sealed.mark());
		assertFalse(sealed.value().contains("Momentum"));
		progress.place(Chapter.ONE, Stage.TABLE, 4);
		House.Rule known = rule(House.of(Chapter.ONE, progress), "Champion's rule");
		assertEquals(House.Mark.QUIRK, known.mark());
		assertTrue(known.value(), known.value().startsWith("Momentum: make your bid"));
		assertTrue(rule(House.of(Chapter.ONE, progress), "Showdown").value().contains("Nathaniel: nine to ace, 5 hands of 1 to 5"));
	}
}
