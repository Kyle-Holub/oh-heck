package ohheck.table;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;

public class TableKindTest {

	@Test
	public void eachTableIsTheRightKind() {
		assertEquals(TableKind.PRACTICE, TableSetup.practice(false).kind);
		assertEquals(TableKind.CUSTOM, TableSetup.custom().kind);
		assertEquals(TableKind.CAMPAIGN, TableSetup.campaign(Chapter.ONE, Stage.TABLE).kind);
		assertEquals(TableKind.CAMPAIGN, TableSetup.campaign(Chapter.ONE, Stage.FINAL).kind);
		assertEquals(TableKind.DUEL, TableSetup.campaign(Chapter.ONE, Stage.DUEL).kind);
	}

	@Test
	public void onlyCustomGamesCountInTheStatisticsAndPracticeAndTrickShotsAreNeverSaved() {
		for (TableKind k : TableKind.values()) {
			assertEquals(k.name(), k == TableKind.CUSTOM, k.highScores());
			assertEquals(k.name(), k != TableKind.PRACTICE && k != TableKind.TRICK_SHOT, k.saved());
		}
	}
}
