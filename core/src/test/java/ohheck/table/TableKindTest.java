package ohheck.table;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import ohheck.campaign.Stage;

public class TableKindTest {

	@Test
	public void eachTableIsTheRightKind() {
		assertEquals(TableKind.PRACTICE, TableKind.of(true, null, false));
		assertEquals(TableKind.CUSTOM, TableKind.of(false, null, false));
		assertEquals(TableKind.CAMPAIGN, TableKind.of(false, Stage.TABLE, false));
		assertEquals(TableKind.CAMPAIGN, TableKind.of(false, Stage.FINAL, false));
		assertEquals(TableKind.DUEL, TableKind.of(false, Stage.DUEL, false));
		assertEquals(TableKind.TRICK_SHOT, TableKind.of(false, null, true));
	}

	@Test
	public void onlyCustomGamesCountInTheStatisticsAndPracticeAndTrickShotsAreNeverSaved() {
		for (TableKind k : TableKind.values()) {
			assertEquals(k.name(), k == TableKind.CUSTOM, k.highScores());
			assertEquals(k.name(), k != TableKind.PRACTICE && k != TableKind.TRICK_SHOT, k.saved());
		}
	}
}
