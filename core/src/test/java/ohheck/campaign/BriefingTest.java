package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BriefingTest {

	private static String text(Briefing b) {
		StringBuilder s = new StringBuilder();
		for (Briefing.Page p : b.pages()) {
			s.append(p.heading()).append(' ').append(p.line()).append(' ').append(p.figure()).append(' ');
		}
		return s.toString();
	}

	@Test
	public void briefingsNameTheRulesAndThePlayers() {
		String chapter = text(Briefing.chapter(Chapter.ONE));
		assertTrue(chapter, chapter.contains("Welcome to the Tavern of Spades. Here, Classic Oh Heck is played: hands of 1 to 8 cards,"
				+ " where a made bid scores 10 plus 2 per trick."));
		assertTrue(text(Briefing.chapter(Chapter.TWO)).contains("scores 8 plus a bonus that grows with the bid"));
		assertTrue(text(Briefing.chapter(Chapter.THREE)).contains("Tavern of Hearts"));
		String won = text(Briefing.tableWon(Chapter.ONE));
		assertTrue(won, won.contains("own quirks") && won.contains("ready you for the champion") && won.contains("3 shots"));
		String rule = text(Briefing.championsRule(Chapter.ONE));
		assertTrue(rule, rule.contains("Nathaniel's rule: Momentum") && rule.contains("scores double"));
		Campaign progress = new Campaign();
		progress.solve("keep-streak");
		Briefing shots = Briefing.shots(Chapter.ONE, progress);
		assertTrue(shots.picks());
		assertEquals("Count trumps", shots.pages().get(0).figure());
		assertEquals(Briefing.Picture.WIN, shots.pages().get(1).picture());
		assertEquals(Briefing.Picture.SHOTS, shots.pages().get(2).picture());
		String finalTable = text(Briefing.finalTable(Chapter.ONE));
		assertTrue(finalTable, finalTable.contains("Nathaniel takes Barnaby's seat") && finalTable.contains("with Edmund and Horatio")
				&& finalTable.contains("Momentum"));
		String secondFinal = text(Briefing.finalTable(Chapter.TWO));
		assertTrue(secondFinal, secondFinal.contains("Dealer picks trump") && secondFinal.contains("Phillip's rule"));
		String duel = text(Briefing.duel(Chapter.ONE));
		assertTrue(duel, duel.contains("a trick for every trump") && duel.contains("5 hands"));
		String secondDuel = text(Briefing.duel(Chapter.TWO));
		assertTrue(secondDuel, secondDuel.contains("big bids") && !secondDuel.contains("momentum") && secondDuel.contains("trump suit"));
		String thirdDuel = text(Briefing.duel(Chapter.THREE));
		assertTrue(thirdDuel, thirdDuel.contains("blind bids") && thirdDuel.contains("Hands won") && thirdDuel.contains("one card a hand"));
		String fourthDuel = text(Briefing.duel(Chapter.FOUR));
		assertTrue(fourthDuel, fourthDuel.contains("9 hands") && fourthDuel.contains("The widow"));
	}

	@Test
	public void chapterInfoListsTheChaptersWaysAndKeepsTheRuleUntilLearned() {
		Briefing first = Briefing.info(Chapter.ONE, false);
		assertTrue(first.isInfo());
		String unknown = text(first);
		assertTrue(unknown, unknown.contains("Classic Oh Heck") && unknown.contains("8 hands of 1 to 8 cards")
				&& unknown.contains("loses 5 a trick") && unknown.contains("5 hands of 1 to 5 cards") && !unknown.contains("Momentum"));
		assertTrue(text(Briefing.info(Chapter.ONE, true)).contains("Nathaniel's rule: Momentum"));
		String third = text(Briefing.info(Chapter.THREE, true));
		assertTrue(third, third.contains("Blind bids") && third.contains("Trumps must be broken") && third.contains("Hands won"));
	}

	@Test
	public void captionsStayShort() {
		for (Chapter c : Chapter.values()) {
			for (Briefing b : new Briefing[] { Briefing.chapter(c), Briefing.tableWon(c), Briefing.championsRule(c), Briefing.finalTable(c),
					Briefing.duel(c), Briefing.info(c, true) }) {
				for (Briefing.Page p : b.pages()) {
					assertTrue(p.line(), p.line().length() <= (b.isStage() ? 110 : 190));
				}
			}
		}
	}
}
