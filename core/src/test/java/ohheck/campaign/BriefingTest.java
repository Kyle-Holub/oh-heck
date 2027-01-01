package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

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
	public void everyChapterHasANumeral() {
		assertEquals("I", Chapter.ONE.numeral());
		assertEquals("IV", Chapter.values()[Chapter.values().length - 1].numeral());
	}

	@Test
	public void aLockedDoorSaysWhatOpensIt() {
		Campaign c = new Campaign();
		assertEquals("Play Table 1 to open this door.", lock(Door.SECOND, c));
		assertEquals("Win a parley to open this door.", lock(Door.SITTING, c));
		assertEquals("Play the final table and win 12 more seals to open the showdown.", lock(Door.DUEL, c));
		c.winThrough(Chapter.ONE, Stage.SECOND);
		c.place(Chapter.ONE, Stage.FINAL, 2);
		c.parley(Chapter.ONE, 3, true);
		assertEquals("Win 1 more seal to open the showdown.", lock(Door.DUEL, c));
	}

	private static String lock(Door d, Campaign c) {
		return Briefing.locked(Chapter.ONE, d, c).pages().get(0).line();
	}

	@Test
	public void boardNewsPointsOutEachNewThing() {
		Chapter c = Chapter.ONE;
		Briefing two = Briefing.boardNews(c, false, List.of(c.rivals.at(1), c.rivals.at(2)), false);
		assertEquals(1, two.pages().size());
		assertTrue(text(two).contains(c.rivals.at(1).name + " and " + c.rivals.at(2).name + " twice each"));
		Briefing all = Briefing.boardNews(c, true, List.of(c.rivals.at(3)), true);
		assertEquals(3, all.pages().size());
		assertTrue(text(all).contains(c.twist.label));
		assertTrue(text(all).contains("An envelope from an unknown sender"));
	}

	@Test
	public void laterChaptersBriefOnlyWhatsNew() {
		for (Chapter c : Chapter.values()) {
			if (c != Chapter.ONE) {
				assertEquals(2, Briefing.chapter(c).pages().size());
				assertEquals(1, Briefing.secondTable(c).pages().size());
				assertTrue(Briefing.finalTable(c).pages().isEmpty());
				assertFalse(text(Briefing.chapter(c)).contains("seals"));
			}
		}
	}

	@Test
	public void briefingsNameTheRulesAndThePlayers() {
		String chapter = text(Briefing.chapter(Chapter.ONE));
		assertTrue(chapter, chapter.contains("Welcome to the Tavern of Spades, where Classic Oh Heck is played.")
				&& chapter.contains("notice board"));
		assertTrue(text(Briefing.chapter(Chapter.THREE)).contains("Tavern of Hearts") && text(Briefing.chapter(Chapter.THREE)).contains("In red on the board"));
		String won = text(Briefing.tableWon(Chapter.ONE));
		assertTrue(won, won.contains("Win two games") && won.contains("Flourishes"));
		assertTrue(chapter, chapter.contains("3 for 1st") && chapter.contains("dare") && chapter.contains("collect 12 seals to open the showdown"));
		assertTrue(text(Briefing.chapter(Chapter.TWO)).contains("a bid of 1 scores 12, 2 scores 16 and 3 scores 24."));
		assertTrue(text(Briefing.chapter(Chapter.THREE)).contains("Everyone bids at once") && text(Briefing.chapter(Chapter.THREE)).contains("another suit."));
		assertTrue(text(Briefing.chapter(Chapter.FOUR)).contains("25 hands, from 1 card up to 13") && text(Briefing.chapter(Chapter.FOUR)).contains("Every 10th bag costs 50."));
		String puzzle = text(Briefing.openHand(TrickShots.of(Chapter.ONE).get(0)));
		assertTrue(puzzle, puzzle.contains("Flourish: Keep the streak") && puzzle.contains("a seal") && puzzle.contains("scores double"));
		String second = text(Briefing.secondTable(Chapter.ONE));
		assertTrue(second, second.contains("Nathaniel's rule here is Momentum: every third bid") && second.contains("Dare: score a doubled bid"));
		String finalTable = text(Briefing.finalTable(Chapter.ONE));
		assertTrue(finalTable, finalTable.contains("Nathaniel takes Barnaby's place") && finalTable.contains("with Edmund and Horatio")
				&& finalTable.contains("Momentum") && finalTable.contains("12 seals") && finalTable.contains("be the only one not set"));
		String secondRule = text(Briefing.secondTable(Chapter.TWO));
		assertTrue(secondRule, secondRule.contains("Phillip's rule here is Dealer picks trump"));
	}

	@Test
	public void openHandCaptionsStayShort() {
		for (TrickShot shot : TrickShots.of(Chapter.ONE)) {
			for (Briefing.Page p : Briefing.openHand(shot).pages()) {
				assertTrue(p.line(), p.line().length() <= 110);
			}
		}
	}

	@Test
	public void captionsStayShort() {
		for (Chapter c : Chapter.values()) {
			for (Briefing b : new Briefing[] { Briefing.chapter(c), Briefing.tableWon(c), Briefing.finalTable(c),
					Briefing.secondTable(c) }) {
				int stageText = 0;
				for (Briefing.Page p : b.pages()) {
					assertTrue(p.line(), b.isStage() || p.line().length() <= 190);
					stageText += p.line().length() + 1;
				}
				assertTrue(b.tag(), !b.isStage() || stageText <= 300);
			}
		}
	}
}
