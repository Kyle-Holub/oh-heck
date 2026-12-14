package ohheck.table;

import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.campaign.TrickShot;
import ohheck.players.Seating;
import ohheck.records.SavedGame;

/*
 * Which table to sit at: a new custom game, the practice round, a campaign table or duel, the three who play on at
 * chapter 1's final table, a trick shot, or a saved game.
 */
public final class TableSetup {

	final TableKind kind;
	Chapter chapter;
	Stage stage;
	TrickShot shot;
	Seating finalThree;
	SavedGame saved;
	boolean firstPractice;

	private TableSetup(TableKind kind) {
		this.kind = kind;
	}

	public static TableSetup custom() {
		return new TableSetup(TableKind.CUSTOM);
	}

	public static TableSetup practice(boolean firstTime) {
		TableSetup s = new TableSetup(TableKind.PRACTICE);
		s.firstPractice = firstTime;
		return s;
	}

	public static TableSetup campaign(Chapter chapter, Stage stage) {
		TableSetup s = new TableSetup(stage == Stage.DUEL ? TableKind.DUEL : TableKind.CAMPAIGN);
		s.chapter = chapter;
		s.stage = stage;
		return s;
	}

	public static TableSetup finalThree(Chapter chapter, Seating three) {
		TableSetup s = campaign(chapter, Stage.TRIO);
		s.finalThree = three;
		return s;
	}

	public static TableSetup trickShot(TrickShot shot) {
		TableSetup s = new TableSetup(TableKind.TRICK_SHOT);
		s.chapter = shot.chapter;
		s.shot = shot;
		return s;
	}

	public static TableSetup resume(SavedGame saved) {
		TableSetup s = saved.stage() == null ? custom() : campaign(saved.chapter(), saved.stage());
		s.saved = saved;
		return s;
	}
}
