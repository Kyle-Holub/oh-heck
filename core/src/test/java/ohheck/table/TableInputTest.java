package ohheck.table;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import com.badlogic.gdx.math.Rectangle;
import org.junit.Test;

import ohheck.campaign.Chapter;
import ohheck.campaign.PracticeCoach;
import ohheck.campaign.Stage;
import ohheck.players.Bot;
import ohheck.players.BotGame;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.HandOrder;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;
import ohheck.rules.Suit;
import ohheck.ui.TapAreas;
import ohheck.ui.Wording;

public class TableInputTest {

	static final class FakeTable implements TableScene, TableActions {
		final TableFlow flow = new TableFlow();
		final TableLayout layout = new TableLayout();
		final OverlayTargets targets = new OverlayTargets();
		final TableCast cast = new TableCast(Seating.of(4, 5, 6), TableKind.CUSTOM, -1);
		final GameEnd end = new GameEnd();
		final TableInput input = new TableInput(this, this, targets);
		final List<Card> handOrder = layout.handOrder;
		final List<Rectangle> handRects = layout.handRects;
		final List<String> did = new ArrayList<String>();
		TableState pretend;
		boolean results, finishing;
		PracticeCoach.Tip tip;

		FakeTable() {
			flow.seat(Seating.of(4, 5, 6), -1, new Random(1));
		}

		@Override
		public TableCast cast() {
			return cast;
		}

		@Override
		public GameEnd end() {
			return end;
		}

		@Override
		public TableInput input() {
			return input;
		}

		@Override
		public TableFlow flow() {
			return flow;
		}

		@Override
		public TableState state() {
			return pretend != null ? pretend : flow.state();
		}

		@Override
		public float time() {
			return 0;
		}

		@Override
		public TableLayout layout() {
			return layout;
		}

		@Override
		public boolean finishing() {
			return finishing;
		}

		@Override
		public PracticeCoach.Tip tip() {
			return tip;
		}

		@Override
		public void dismissTip() {
			tip = null;
		}

		@Override
		public boolean resultsShown() {
			return results;
		}

		@Override
		public void skipGameEnd() {
			did.add("skip end");
		}

		@Override
		public boolean bid(int b) {
			return flow.bid(b);
		}

		@Override
		public void play(Card c) {
			did.add("play " + c);
			flow.play(c);
		}

		@Override
		public void swapWidow(Card give, Card take) {
			did.add("swap " + give);
			flow.swapWidow(give, take);
		}

		@Override
		public void keepOrRefuse(boolean keep) {
			flow.keepOrRefuse(keep);
		}

		@Override
		public void pickTrump(Suit suit) {
			did.add("pick " + suit);
			flow.pickTrump(suit);
		}

		@Override
		public void skip() {
			flow.skip();
		}

		@Override
		public void nextHand() {
			flow.nextHand();
		}

		@Override
		public void hint(String s) {
			did.add("hint " + s);
		}

		@Override
		public void leaveTable() {
			did.add("leave table");
		}

		@Override
		public void newGame() {
			did.add("new game");
		}

		@Override
		public void showOptions() {
			did.add("options");
		}

		@Override
		public void showTitle() {
			did.add("title");
		}
	}

	private final FakeTable t = new FakeTable();

	private void skipToTurn() {
		for (int i = 0; i < 3 && t.flow.state() != TableState.TURN; i++) {
			t.flow.skip();
		}
	}

	private void letTheHandSort() {
		while (!t.flow.handSorted()) {
			t.flow.update(1 / 30f);
		}
	}

	private void resumeFromTheMenu() {
		t.input.openMenu();
		t.targets.menuItem(MenuItem.RESUME).set(300, 300, 200, 50);
		t.input.tap(400, 325);
		assertFalse(t.input.menuOpen());
	}

	@Test
	public void theMenuTakesTapsOverATip() {
		t.flow.start(Match.random(4, new Random(2), RuleSet.STANDARD));
		t.tip = new PracticeCoach.Tip("deal", "A tip", PracticeCoach.Anchor.TABLE, 0, null);
		resumeFromTheMenu();
		assertNotNull("the tip is still there to read", t.tip);
	}

	@Test
	public void theMenuTakesTapsDuringTheFinale() {
		t.flow.start(Match.random(4, new Random(2), RuleSet.STANDARD));
		t.finishing = true;
		resumeFromTheMenu();
	}

	@Test
	public void theMenuOpensAndGoesWhereItSays() {
		t.flow.start(Match.random(4, new Random(2), RuleSet.STANDARD));
		t.targets.button(OverlayTargets.Button.MENU).set(700, 0, 80, 40);
		t.input.tap(740, 20);
		assertTrue(t.input.menuOpen());
		for (MenuItem item : MenuItem.values()) {
			t.targets.menuItem(item).set(300, 300 - item.ordinal() * 60, 200, 50);
		}
		t.input.tap(400, 325 - MenuItem.OPTIONS.ordinal() * 60);
		assertEquals("options", t.did.get(0));
		assertTrue("the menu waits for your return", t.input.menuOpen());
		t.input.tap(400, 325 - MenuItem.RESUME.ordinal() * 60);
		assertFalse(t.input.menuOpen());
		t.input.back();
		assertTrue(t.input.menuOpen());
		t.input.back();
		assertFalse(t.input.menuOpen());
	}

	@Test
	public void atGameOverOnlyTheButtonsCount() {
		t.flow.start(Match.random(4, new Random(3), RuleSet.STANDARD));
		t.pretend = TableState.GAME_OVER;
		t.results = true;
		t.targets.button(OverlayTargets.Button.CONTINUE).set(200, 50, 170, 42);
		t.input.tap(100, 300);
		assertTrue(t.did.isEmpty());
		t.input.tap(450, 70);
		assertTrue(t.did.isEmpty());
		t.input.tap(250, 70);
		assertEquals("[leave table]", t.did.toString());
	}

	@Test
	public void aTapOnANumberBids() {
		Match m = new Match(4, new Random(4), 3, RuleSet.STANDARD);
		t.flow.start(m);
		skipToTurn();
		assertEquals(TableState.TURN, t.flow.state());
		TapAreas.sizeTo(t.targets.bids(), m.handSize() + 1);
		for (int b = 0; b <= m.handSize(); b++) {
			t.targets.bid(b).set(100 + b * 70, 100, 58, 58);
		}
		t.input.tap(105, 105);
		assertFalse("the numbers aren't up yet", m.hasBid(Seating.YOU));
		letTheHandSort();
		t.input.tap(105, 105);
		assertTrue(m.hasBid(Seating.YOU));
		assertEquals(0, m.bid(Seating.YOU));
	}

	@Test
	public void aCardDraggedOntoTheTableIsPlayed() {
		Match m = new Match(4, new Random(5), 3, RuleSet.STANDARD);
		t.flow.start(m);
		skipToTurn();
		TapAreas.sizeTo(t.targets.bids(), m.handSize() + 1);
		t.targets.bid(0).set(100, 100, 58, 58);
		letTheHandSort();
		t.input.tap(105, 105);
		while (!t.flow.yourTurnToPlay()) {
			t.flow.update(1 / 30f);
		}
		Card c = m.hand(Seating.YOU).get(0);
		t.handOrder.add(c);
		t.handRects.add(new Rectangle(300, 10, 80, 110));
		t.input.touchDown(340, 60);
		t.input.touchDragged(340, 200);
		assertTrue(t.input.dragging());
		assertTrue(t.input.touchUp(340, 260));
		assertEquals("play " + c, t.did.get(0));
	}

	@Test
	public void aTapBeforeTheScoresSkipsTheGameEnd() {
		t.flow.start(Match.random(4, new Random(3), RuleSet.STANDARD));
		t.pretend = TableState.GAME_OVER;
		t.input.tap(300, 300);
		assertEquals("[skip end]", t.did.toString());
	}

	@Test
	public void aButtonNotYetDrawnCantBeHit() {
		t.flow.start(Match.random(4, new Random(2), RuleSet.STANDARD));
		t.input.tap(0, 0);
		assertFalse(t.input.menuOpen());
		t.targets.clearGameOverButton();
		t.pretend = TableState.GAME_OVER;
		t.results = true;
		t.input.tap(0, 0);
		assertTrue(t.did.isEmpty());
	}

	@Test
	public void aCardThatDoesntFollowSuitGivesAHint() {
		for (long seed = 1; seed < 50; seed++) {
			FakeTable f = new FakeTable();
			Match m = new Match(4, new Random(seed), 2, RuleSet.STANDARD.withOrder(HandOrder.DOWN));
			f.flow.start(m);
			f.flow.skip();
			while (!f.flow.yourTurnToPlay()) {
				if (f.flow.yourTurnToBid()) {
					f.flow.bid(m.isLegalBid(0) ? 0 : 1);
				}
				f.flow.update(1 / 30f);
			}
			for (Card c : m.hand(Seating.YOU)) {
				if (!m.legalPlays(Seating.YOU).contains(c)) {
					f.handOrder.add(c);
					f.handRects.add(new Rectangle(300, 10, 80, 110));
					f.input.tap(340, 60);
					assertEquals("[hint " + Wording.mustFollow(m.leadSuit()) + "]", f.did.toString());
					assertTrue("the card is still yours", m.hand(Seating.YOU).contains(c));
					return;
				}
			}
		}
		assertTrue("no deal with a card that can't follow", false);
	}

	private static Match reached(RuleSet rules, Predicate<Match> where) {
		Bot bot = Bot.of(Difficulty.NORMAL, new Random(1));
		for (long seed = 0; seed < 500; seed++) {
			Match m = Match.random(4, new Random(seed), rules);
			while (m.phase() != Match.Phase.GAME_OVER) {
				if (where.test(m)) {
					return m;
				}
				BotGame.step(m, bot);
			}
		}
		throw new AssertionError("never reached");
	}

	@Test
	public void aTapOnASuitPicksTrump() {
		Match m = reached(RuleSet.STANDARD.with(RuleSet.Flag.PICK, true), x -> x.pickingTrump() && x.currentSeat() == Seating.YOU);
		t.flow.resume(m);
		assertTrue(t.flow.yourTurnToPick());
		t.targets.suit(Suit.HEARTS).set(100, 100, 80, 80);
		t.input.tap(140, 140);
		assertEquals(Suit.HEARTS, m.trump());
		assertEquals("pick HEARTS", t.did.get(0));
	}

	@Test
	public void youKeepTheCardShownOrTakeTheHiddenOneThenATapPassesTheReveal() {
		for (boolean keep : new boolean[] { true, false }) {
			Match m = null;
			for (long seed = 0; m == null || m.currentSeat() != Seating.YOU; seed++) {
				m = Match.random(2, new Random(seed), Chapter.ONE.rules(Stage.DUEL));
			}
			t.flow.resume(m);
			t.targets.button(OverlayTargets.Button.KEEP_CARD).set(100, 100, 80, 80);
			t.targets.button(OverlayTargets.Button.TAKE_HIDDEN).set(300, 100, 80, 80);
			Card offered = m.offered();
			t.input.tap(keep ? 140 : 340, 140);
			assertEquals(keep, m.hand(Seating.YOU).contains(offered));
			assertEquals(!keep, m.passed(Seating.YOU).contains(offered));
			assertEquals(keep, t.flow.yourChoiceShown().keep());
			t.input.tap(140, 140);
			assertTrue("too soon to be meant", t.flow.stateTime() < TableFlow.CHOICE_HOLD);
			t.flow.useBots(new Bot[] { null, Difficulty.EASY.bot(new Random(1)), null, null });
			t.flow.update(TableFlow.CHOICE_HOLD);
			t.input.tap(140, 140);
			t.flow.update(0.01f);
			assertEquals(1, m.hand(1).size());
			assertEquals(Match.Phase.BIDDING, m.phase());
		}
	}

	@Test
	public void aWidowCardThenOneOfYoursSwapsThem() {
		Match m = reached(RuleSet.STANDARD.with(RuleSet.Flag.WIDOW, true), x -> x.swapping() && x.currentSeat() == Seating.YOU);
		t.flow.resume(m);
		assertTrue(t.flow.yourTurnToSwap());
		Card take = m.widow().get(1), give = m.hand(Seating.YOU).get(0);
		t.targets.widowCard(1).set(300, 300, 60, 90);
		t.handOrder.add(give);
		t.handRects.add(new Rectangle(300, 10, 80, 110));
		t.input.tap(330, 340);
		assertEquals(1, t.targets.widowChoice());
		t.input.tap(340, 60);
		assertTrue(m.hand(Seating.YOU).contains(take) && m.widow().contains(give));
		assertEquals("swap " + give, t.did.get(0));
	}

	@Test
	public void keepMyHandLeavesTheWidowAlone() {
		Match m = reached(RuleSet.STANDARD.with(RuleSet.Flag.WIDOW, true), x -> x.swapping() && x.currentSeat() == Seating.YOU);
		List<Card> hand = new ArrayList<Card>(m.hand(Seating.YOU));
		t.flow.resume(m);
		t.targets.button(OverlayTargets.Button.KEEP_HAND).set(100, 100, 200, 40);
		t.input.tap(200, 120);
		assertEquals(hand, m.hand(Seating.YOU));
		assertEquals(Match.Phase.BIDDING, m.phase());
	}

	@Test
	public void aBidHangsOnTheLastTrickOnlyWhenThatTrickDecidesItInTheSecondHalf() {
		int hanging = 0, settled = 0;
		for (long seed = 0; seed < 60; seed++) {
			final long s = seed;
			Match m = reached(RuleSet.STANDARD, x -> x.phase() == Match.Phase.PLAYING && x.handSize() > 1 && x.currentSeat() == Seating.YOU
					&& x.hand(Seating.YOU).size() == 1 && x.handIndex() == 1 + (int) (s % 7));
			TableFlow flow = new TableFlow();
			flow.seat(Seating.of(4, 5, 6), -1, new Random(1));
			flow.resume(m);
			int need = m.bid(Seating.YOU) - m.tricksWon(Seating.YOU);
			boolean decides = m.secondHalf() && (need == 0 || need == 1);
			assertEquals(decides, flow.lastTrickDecidesYourBid());
			if (decides) {
				hanging++;
			} else {
				settled++;
			}
		}
		assertTrue(hanging > 0 && settled > 0);
		Match early = reached(RuleSet.STANDARD, x -> x.phase() == Match.Phase.PLAYING && x.hand(Seating.YOU).size() > 1);
		TableFlow flow = new TableFlow();
		flow.resume(early);
		assertFalse("not before the last trick", flow.lastTrickDecidesYourBid());
	}

	@Test
	public void theTricksButtonOpensTheReviewAndATapOnATrickOpensIt() {
		Match m = reached(RuleSet.STANDARD, x -> x.phase() == Match.Phase.HAND_OVER && x.handSize() > 2);
		t.flow.resume(m);
		t.pretend = TableState.RESULTS;
		t.targets.button(OverlayTargets.Button.TRICKS).set(500, 100, 100, 36);
		t.input.tap(550, 118);
		assertEquals(OverlayTargets.REVIEW_ALL, t.targets.review());
		TapAreas.sizeTo(t.targets.tricks(), 2);
		t.targets.tricks().get(1).set(300, 300, 80, 110);
		t.input.tap(340, 350);
		assertEquals(1, t.targets.review());
		t.targets.button(OverlayTargets.Button.REVIEW_BACK).set(100, 50, 150, 40);
		t.input.tap(170, 70);
		assertEquals(OverlayTargets.REVIEW_ALL, t.targets.review());
		t.targets.button(OverlayTargets.Button.REVIEW_CLOSE).set(1200, 50, 150, 40);
		t.input.tap(1270, 70);
		assertEquals(OverlayTargets.REVIEW_CLOSED, t.targets.review());
		assertEquals("nothing moved on while reviewing", Match.Phase.HAND_OVER, m.phase());
	}
}
