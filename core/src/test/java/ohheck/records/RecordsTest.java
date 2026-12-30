package ohheck.records;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import org.junit.Test;

import ohheck.campaign.Badge;
import ohheck.campaign.Chapter;
import ohheck.parley.Parley;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.rules.RuleSet;
import ohheck.rules.Suit;

public class RecordsTest {

	static final class MemoryStore implements Records.Store {
		private String parley = "";

		@Override
		public String parley() {
			return parley;
		}

		@Override
		public void setParley(String encoded) {
			parley = encoded;
		}

		String log = "", saved = "", campaign = "";

		public String gameLog() {
			return log;
		}

		public void appendToGameLog(String lines) {
			log += lines;
		}

		public void clearGameLog() {
			log = "";
		}

		public boolean hasSavedGame() {
			return !saved.isEmpty();
		}

		public SavedGame savedGame(Random rng) {
			return saved.isEmpty() ? null : SavedGame.decode(saved, rng);
		}

		public void saveGame(SavedGame game) {
			saved = game.encode();
		}

		public void clearSavedGame() {
			saved = "";
		}

		public String campaign() {
			return campaign;
		}

		public void setCampaign(String encoded) {
			campaign = encoded;
		}
	}

	@Test
	public void keepsScoresAndGamesWhenPersisting() {
		MemoryStore store = new MemoryStore();
		Records r = new Records(store, true, null);
		r.record(GameLogTest.custom(50, Difficulty.HARD));
		r.record(GameLogTest.custom(70, Difficulty.HARD));
		assertEquals(70, new Records(store, true, null).log().best(g -> true).get(0).score());

		Match m = Match.random(4, new Random(1), RuleSet.STANDARD);
		r.saveGame(new SavedGame(m, Difficulty.EASY, Seating.of(0, 1, 2), null, null));
		assertTrue(r.hasSavedGame());
		assertEquals(Difficulty.EASY, r.savedGame(new Random(2)).level());
		r.clearSavedGame();
		assertFalse(r.hasSavedGame());
	}

	@Test
	public void writesNothingWhenNotPersisting() {
		MemoryStore store = new MemoryStore();
		Records r = new Records(store, false, null);
		r.record(GameLogTest.custom(50, Difficulty.HARD));
		r.saveGame(new SavedGame(Match.random(4, new Random(1), RuleSet.STANDARD), Difficulty.EASY, Seating.of(0, 1, 2), null, null));
		assertEquals("", store.log);
		assertEquals(1, r.log().games().size());
		assertFalse(r.hasSavedGame());
	}

	@Test
	public void setsAsideALogInAnotherFormatAndResetClearsIt() {
		MemoryStore store = new MemoryStore();
		store.log = "stats.format=2\nall.games=3\n";
		Records r = new Records(store, true, null);
		assertTrue(r.log().games().isEmpty());
		assertEquals("", store.log);
		r.record(GameLogTest.custom(40, Difficulty.EASY));
		assertEquals(1, new Records(store, true, null).log().games().size());
		r.resetLog();
		assertTrue(new Records(store, true, null).log().games().isEmpty());
	}

	@Test
	public void forgettingEverythingEmptiesTheRecordsScreensAlreadyHold() {
		MemoryStore store = new MemoryStore();
		Records r = new Records(store, true, null);
		r.record(GameLogTest.custom(50, Difficulty.HARD));
		r.campaign().earn(Badge.CLEAN_SWEEP);
		r.saveCampaign();
		r.saveGame(new SavedGame(Match.random(4, new Random(1), RuleSet.STANDARD), Difficulty.EASY, Seating.of(0, 1, 2), null, null));
		r.forgetEverything();
		for (Records after : new Records[] { r, new Records(store, true, null) }) {
			assertTrue(after.log().games().isEmpty());
			assertFalse(after.campaign().has(Badge.CLEAN_SWEEP));
			assertFalse(after.hasSavedGame());
		}
		r.record(GameLogTest.custom(60, Difficulty.HARD));
		assertEquals(1, new Records(store, true, null).log().games().size());
	}

	@Test
	public void throwsAwayAnUnreadableSave() {
		MemoryStore store = new MemoryStore();
		store.saved = "garbage";
		assertNull(new Records(store, true, null).savedGame(new Random()));
		assertEquals("", store.saved);
	}

	@Test
	public void aParleyIsKeptApartFromTheSavedGameUntilItIsOver() {
		MemoryStore store = new MemoryStore();
		Records records = new Records(store, true, new GameLog());
		assertNull(records.savedParley(new Random(1)));
		Parley parley = new Parley(Suit.SPADES, new Random(3));
		parley.choose(Parley.YOU, true);
		records.saveParley(new SavedParley(Chapter.ONE, 3, parley));
		assertFalse(records.hasSavedGame());
		SavedParley back = new Records(store, true, new GameLog()).savedParley(new Random(1));
		assertEquals(3, back.rivalId());
		assertEquals(parley.save(), back.parley().save());
		records.clearSavedParley();
		assertNull(records.savedParley(new Random(1)));
		store.setParley("scribble");
		assertNull("one that can't be read is thrown away", records.savedParley(new Random(1)));
		assertEquals("", store.parley());
	}
}
