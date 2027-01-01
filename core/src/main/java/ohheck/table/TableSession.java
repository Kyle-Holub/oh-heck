package ohheck.table;

import java.util.Random;

import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.PracticeCoach;
import ohheck.players.Seating;
import ohheck.records.SavedGame;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;

/*
 * What sets one kind of table apart: who sits down (and the TableCast that names them) and under which rules, the sign
 * that drops in, how play starts, what is kept of the game, and where the table leads once it's over. Each kind is a
 * class of its own (CustomSession, CampaignSession, PracticeSession, TrickShotSession), answering only what it does
 * differently from the plain table here.
 */
abstract class TableSession implements TableFlow.Listener {

	final TableKind kind;
	final GameHost game;
	private TableCast cast;

	TableSession(GameHost game, TableKind kind) {
		this.game = game;
		this.kind = kind;
	}

	static TableSession of(GameHost game, TableSetup setup) {
		return switch (setup.kind) {
		case CUSTOM -> new CustomSession(game, setup);
		case CAMPAIGN, DUEL -> new CampaignSession(game, setup);
		case PRACTICE -> new PracticeSession(game, setup.firstPractice);
		case TRICK_SHOT -> new TrickShotSession(game, setup.shot);
		};
	}

	abstract String sign();

	abstract Seating players(Random seating);

	abstract Match match(Random deck);

	abstract void leave(float time);

	final Seating seat(Random seating) {
		Seating players = players(seating);
		cast = castOf(players);
		return players;
	}

	TableCast castOf(Seating players) {
		return new TableCast(players, kind, -1);
	}

	final TableCast cast() {
		return cast;
	}

	void start(TableFlow flow, Match m) {
		flow.start(m);
		flow.pick().waitFor(kind.coveredFor());
	}

	void save(Match m) {
	}

	SavedGame saving(Match m) {
		return null;
	}

	boolean newBest() {
		return false;
	}

	int championId() {
		return -1;
	}

	Chapter sigil() {
		return null;
	}

	Cosmetic championsLook() {
		return null;
	}

	ChallengeView challenge() {
		return null;
	}

	ShotGuide shot() {
		return null;
	}

	int leaving() {
		return -1;
	}

	boolean showdownLost(Match m) {
		return false;
	}

	boolean returnsToChapter() {
		return false;
	}

	void playAgain() {
	}

	String devButton() {
		return null;
	}

	void forceWin(Match m) {
	}

	PracticeCoach.Tip tip() {
		return null;
	}

	void dismissTip() {
	}

	boolean allows(Match m, Move move) {
		return true;
	}

	boolean holdsTheTable(TableScene t, float dt) {
		return false;
	}

	boolean holdsBid(TableScene t, int b) {
		return false;
	}

	boolean holdsPlay(TableScene t, Card c) {
		return false;
	}

	boolean finishing() {
		return false;
	}

	void drawFinale(Painter paint, float w, float h) {
	}

	String stateTag(TableScene t) {
		return TableState.describe(t);
	}
}
