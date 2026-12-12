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
		assertTrue(chapter, chapter.contains("Welcome to the Tavern of Spades. Here Classic Oh Heck is played.")
				&& chapter.contains("Check the info panel"));
		assertTrue(text(Briefing.chapter(Chapter.THREE)).contains("Tavern of Hearts"));
		String won = text(Briefing.tableWon(Chapter.ONE));
		assertTrue(won, won.contains("own quirks") && won.contains("Open Hand"));
		assertTrue(chapter, chapter.contains("3 for 1st") && chapter.contains("9 seals open the showdown"));
		assertTrue(!text(Briefing.chapter(Chapter.TWO)).contains("seals"));
		String lock = text(Briefing.openHand(TrickShots.lock(Chapter.ONE, Door.SECOND)));
		assertTrue(lock, lock.contains("Open Hand: Keep the streak") && lock.contains("open Table 2") && lock.contains("scores double"));
		String second = text(Briefing.secondTable(Chapter.ONE));
		assertTrue(second, second.contains("The regulars play Nathaniel's rule"));
		String rule = text(Briefing.championsRule(Chapter.ONE));
		assertTrue(rule, rule.contains("Nathaniel's rule: Momentum") && rule.contains("scores double"));
		Campaign progress = new Campaign();
		progress.solve("greeds-price");
		Briefing shots = Briefing.shots(Chapter.TWO, progress);
		assertTrue(shots.picks());
		assertEquals("Name the trump", shots.pages().get(0).figure());
		assertEquals(Briefing.Picture.WIN, shots.pages().get(1).picture());
		assertEquals(Briefing.Picture.SHOTS, shots.pages().get(2).picture());
		String finalTable = text(Briefing.finalTable(Chapter.ONE));
		assertTrue(finalTable, finalTable.contains("Nathaniel takes Barnaby's seat") && finalTable.contains("with Edmund and Horatio")
				&& finalTable.contains("Momentum") && finalTable.contains("Last place leaves"));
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
	public void openHandCaptionsStayShort() {
		for (TrickShot lock : TrickShots.of(Chapter.ONE)) {
			for (Briefing.Page p : Briefing.openHand(lock).pages()) {
				assertTrue(p.line(), p.line().length() <= 110);
			}
		}
	}

	@Test
	public void captionsStayShort() {
		for (Chapter c : Chapter.values()) {
			for (Briefing b : new Briefing[] { Briefing.chapter(c), Briefing.tableWon(c), Briefing.championsRule(c), Briefing.finalTable(c),
					Briefing.duel(c), Briefing.secondTable(c) }) {
				for (Briefing.Page p : b.pages()) {
					assertTrue(p.line(), p.line().length() <= (b.isStage() ? 110 : 190));
				}
			}
		}
	}
}
