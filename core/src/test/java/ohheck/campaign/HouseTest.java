package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class HouseTest {

	private static List<String> labels(Chapter c) {
		return House.posted(c).stream().map(House.Rule::label).toList();
	}

	private static House.Rule rule(Chapter c, String label) {
		return House.posted(c).stream().filter(r -> r.label().equals(label)).findFirst().orElseThrow();
	}

	@Test
	public void everyTavernPostsTheBasicsThenOnlyItsOwnFinerPoints() {
		assertEquals(List.of("Hands", "Scoring"), labels(Chapter.ONE));
		assertEquals(List.of("Hands", "Scoring"), labels(Chapter.TWO));
		assertEquals(List.of("Hands", "Scoring", "Bidding", "Trumps"), labels(Chapter.THREE));
		assertEquals(List.of("Hands", "Scoring", "Bags"), labels(Chapter.FOUR));
	}

	@Test
	public void classicHasNoQuirksAndTheOthersMarkTheirs() {
		for (House.Rule r : House.posted(Chapter.ONE)) {
			assertTrue(r.label(), r.mark() == House.Mark.USUAL);
		}
		assertEquals(House.Mark.QUIRK, rule(Chapter.TWO, "Scoring").mark());
		assertEquals(House.Mark.QUIRK, rule(Chapter.FOUR, "Hands").mark());
		assertEquals(House.Mark.USUAL, rule(Chapter.FOUR, "Scoring").mark());
		assertEquals(House.Mark.QUIRK, rule(Chapter.THREE, "Trumps").mark());
	}

	@Test
	public void theChampionsRuleIsSealedUntilItsTableOpens() {
		Campaign progress = new Campaign();
		House.Rule sealed = House.championsRule(Chapter.ONE, progress);
		assertEquals(House.Mark.SEALED, sealed.mark());
		assertFalse(sealed.value().contains("Momentum"));
		progress.place(Chapter.ONE, Stage.TABLE, 4);
		House.Rule known = House.championsRule(Chapter.ONE, progress);
		assertEquals(House.Mark.QUIRK, known.mark());
		assertTrue(known.value(), known.value().startsWith("Momentum: make your bid"));
	}
}
