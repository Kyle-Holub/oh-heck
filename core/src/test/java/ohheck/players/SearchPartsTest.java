package ohheck.players;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.Test;

import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;
import ohheck.rules.TableView;

public class SearchPartsTest {

	private static Match midHand() {
		Match m = new Match(4, new Random(6), 0, RuleSet.STANDARD);
		NormalBot bot = new NormalBot();
		while (m.phase() == Match.Phase.BIDDING) {
			m.placeBid(m.currentSeat(), bot.chooseBid(m.view(m.currentSeat())));
		}
		for (int i = 0; i < 2; i++) {
			m.playCard(m.currentSeat(), bot.choosePlay(m.view(m.currentSeat())));
		}
		return m;
	}

	@Test
	public void imaginedDealsGiveEachSeatItsCardsAndNoCardTwice() {
		Match m = midHand();
		TableView v = m.view(m.currentSeat());
		for (List<Card>[] deal : new DealSampler(new Random(1), new NormalBot()).deals(v, 20)) {
			Set<Card> seen = new HashSet<Card>();
			for (int s = 0; s < v.players(); s++) {
				assertEquals(v.cardsLeft(s), deal[s].size());
				for (Card c : deal[s]) {
					assertTrue(seen.add(c));
					assertTrue(!v.played(c) && c != v.trumpCard());
				}
			}
			assertEquals(v.hand(), deal[v.seat()]);
		}
	}

	@Test
	public void aPlayoutOfTheRealDealMatchesTheGamePlayedOut() {
		Match m = midHand();
		int me = m.currentSeat();
		Playout p = playoutOfTheRealDeal(m, me);
		NormalBot bot = new NormalBot();
		p.playOut(bot);
		while (m.phase() == Match.Phase.PLAYING) {
			m.playCard(m.currentSeat(), bot.choosePlay(m.view(m.currentSeat())));
		}
		assertEquals(m.rules().score(m.bid(me), m.tricksWon(me)), p.value(me, -1, 0), 0);
	}

	private static Playout playoutOfTheRealDeal(Match m, int me) {
		@SuppressWarnings("unchecked")
		List<Card>[] real = new List[m.players()];
		for (int s = 0; s < m.players(); s++) {
			real[s] = m.hand(s);
		}
		return new Playout(m.view(me), real);
	}

	@Test
	public void suddenDeathIsWorthWinning() {
		NormalBot bot = new NormalBot();
		int won = 0, lost = 0;
		for (long seed = 0; seed < 400; seed++) {
			Match m = Match.random(4, new Random(seed), RuleSet.STANDARD.with(RuleSet.Flag.PLUS_ONE, true));
			while (m.phase() != Match.Phase.GAME_OVER && !(m.suddenDeath() && m.phase() == Match.Phase.PLAYING)) {
				BotGame.step(m, bot);
			}
			if (m.phase() == Match.Phase.GAME_OVER) {
				continue;
			}
			int me = m.currentSeat();
			Playout p = playoutOfTheRealDeal(m, me);
			p.playOut(bot);
			BotGame.playHand(m, bot);
			boolean ahead = m.leaders().contains(me);
			assertEquals(ahead, p.value(me, HardBot.rival(m.view(me)), HardBot.SPOIL) > 20);
			won += ahead ? 1 : 0;
			lost += ahead ? 0 : 1;
		}
		assertTrue(won > 0 && lost > 0);
	}
}
