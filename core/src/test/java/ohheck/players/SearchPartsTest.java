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
		TableView v = m.view(me);
		@SuppressWarnings("unchecked")
		List<Card>[] real = new List[m.players()];
		for (int s = 0; s < m.players(); s++) {
			real[s] = m.hand(s);
		}
		Playout p = new Playout(v, real);
		NormalBot bot = new NormalBot();
		p.playOut(bot);
		while (m.phase() == Match.Phase.PLAYING) {
			m.playCard(m.currentSeat(), bot.choosePlay(m.view(m.currentSeat())));
		}
		assertEquals(m.rules().score(m.bid(me), m.tricksWon(me)), p.value(me, -1, 0, false), 0);
	}
}
