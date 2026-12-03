package ohheck.campaign;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import ohheck.campaign.TrickShot.Goal;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.rules.Suit;

public class TrickShotsTest {

	private static Map<Move, int[]> linesByFirstChoice(TrickShot s) {
		Map<Move, int[]> byFirst = new LinkedHashMap<Move, int[]>();
		walk(s, new ArrayList<Move>(), byFirst);
		return byFirst;
	}

	private static void walk(TrickShot s, List<Move> mine, Map<Move, int[]> byFirst) {
		TrickShotPlay p = new TrickShotPlay(s);
		for (Move m : mine) {
			p.finishOthers();
			p.move(m);
		}
		p.finishOthers();
		if (p.over()) {
			int[] count = byFirst.computeIfAbsent(mine.get(0), k -> new int[2]);
			count[0] += p.solved() ? 1 : 0;
			count[1]++;
			return;
		}
		for (Move m : choices(p.match())) {
			mine.add(m);
			walk(s, mine, byFirst);
			mine.remove(mine.size() - 1);
		}
	}

	private static List<Move> choices(Match m) {
		List<Move> out = new ArrayList<Move>();
		switch (m.phase()) {
		case BIDDING -> {
			for (int b = 0; b <= m.handSize(); b++) {
				if (m.isLegalBid(b)) {
					out.add(new Move.Bid(0, b));
				}
			}
		}
		case PICKING_TRUMP -> {
			for (Suit suit : Suit.values()) {
				out.add(new Move.PickTrump(0, suit));
			}
		}
		case SWAPPING -> {
			out.add(new Move.SwapWidow(0, null, null));
			for (Card give : m.hand(0)) {
				for (Card take : m.widow()) {
					out.add(new Move.SwapWidow(0, give, take));
				}
			}
		}
		default -> {
			for (Card c : m.legalPlays(0)) {
				out.add(new Move.Play(0, c));
			}
		}
		}
		return out;
	}

	@Test
	public void everyTrickShotHasALineThatWorksAndMostLinesDont() {
		for (TrickShot s : TrickShots.ALL) {
			int solved = 0, all = 0, winningChoices = 0;
			for (int[] c : linesByFirstChoice(s).values()) {
				solved += c[0];
				all += c[1];
				winningChoices += c[0] > 0 ? 1 : 0;
			}
			assertTrue(s.id + " has no solution", solved > 0);
			if (s.goal != Goal.SUDDEN_DEATH) {
				assertTrue(s.id + " is solved by " + solved + " of " + all + " lines", solved * 4 <= all);
			}
			if (s.bid(0) < 0 || s.goal == Goal.NAME_THE_TRUMP || s.goal == Goal.MEND_THE_HAND) {
				assertEquals(s.id + " has one right choice", 1, winningChoices);
			}
		}
	}

	@Test
	public void theWidowsGiftNeedsTheSwap() {
		for (TrickShot s : TrickShots.ALL) {
			if (s.goal == Goal.MEND_THE_HAND) {
				assertEquals(s.id, 0, linesByFirstChoice(s).get(new Move.SwapWidow(0, null, null))[0]);
			}
		}
	}

	@Test
	public void trickShotsHaveUniqueIdsAndEachChapterHasThree() {
		Set<String> ids = new HashSet<String>();
		for (TrickShot s : TrickShots.ALL) {
			assertTrue(s.id, ids.add(s.id));
		}
		for (Chapter c : Chapter.values()) {
			assertEquals(c.name(), 3, TrickShots.of(c).size());
		}
	}

	@Test
	public void eachShotPlaysItsChaptersFinalTableRulesWithItsChampion() {
		for (TrickShot s : TrickShots.ALL) {
			assertEquals(s.id, s.chapter.rules(Stage.FINAL), s.deal().rules());
			assertEquals(s.id, s.chapter.champion(), s.player(2));
		}
	}

	@Test
	public void restartingDealsTheShotAgain() {
		TrickShotPlay p = new TrickShotPlay(TrickShots.ALL.get(0));
		p.finishOthers();
		p.move(choices(p.match()).get(0));
		p.restart();
		p.finishOthers();
		assertEquals(TrickShots.ALL.get(0).deal().hand(0), p.match().hand(0));
	}
}
