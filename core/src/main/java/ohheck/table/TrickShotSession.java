package ohheck.table;

import java.util.Random;

import ohheck.campaign.Cosmetic;
import ohheck.campaign.PracticeCoach;
import ohheck.campaign.TrickShot;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.ui.GameHost;

/*
 * A trick shot: one hand, already dealt. Its guide holds the table for the shot's intro and records the shot once the
 * hand is over; the way out is back to its chapter's notice board.
 */
final class TrickShotSession extends TableSession {

	private static final String SKIP = "Skip";

	private final TrickShot shot;
	private final ShotGuide guide;

	TrickShotSession(GameHost game, TrickShot shot) {
		super(game, TableKind.TRICK_SHOT);
		this.shot = shot;
		guide = new ShotGuide(shot);
	}

	@Override
	String sign() {
		return shot.title;
	}

	@Override
	Seating players(Random seating) {
		return shot.seating();
	}

	@Override
	Cosmetic houseLook() {
		return Cosmetic.regulars(shot.chapter);
	}

	@Override
	TableCast castOf(Seating players) {
		return new TableCast(players, kind, shot.chapter.championId);
	}

	@Override
	Match match(Random deck) {
		return shot.deal();
	}

	@Override
	void start(TableFlow flow, Match m) {
		flow.useBots(shot.bots());
		flow.endHandsWith(TableState.SHOT_OVER);
		flow.resume(m);
	}

	@Override
	public void handEnded(Match m) {
		guide.finish(m, game.records().campaign());
		game.records().saveCampaign();
	}

	@Override
	ShotGuide shot() {
		return guide;
	}

	@Override
	PracticeCoach.Tip tip() {
		return guide.tip();
	}

	@Override
	void dismissTip() {
		guide.dismiss();
	}

	@Override
	boolean holdsTheTable(TableScene t, float dt) {
		return guide.holds(t.flow());
	}

	@Override
	void playAgain() {
		game.playTrickShot(shot);
	}

	@Override
	String devButton() {
		return SKIP;
	}

	@Override
	void forceWin(Match m) {
		game.records().campaign().solve(shot.id);
		game.records().saveCampaign();
	}

	@Override
	String stateTag(TableScene t) {
		return "shot:" + shot.id + (guide.tip() != null ? "" : ":" + super.stateTag(t));
	}

	@Override
	void leave(float time) {
		game.showBoard(shot.chapter);
	}
}
