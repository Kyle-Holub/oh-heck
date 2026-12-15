package ohheck.table;

import ohheck.campaign.Campaign;
import ohheck.campaign.PracticeCoach;
import ohheck.campaign.TrickShot;
import ohheck.players.Seating;
import ohheck.rules.Match;

/*
 * A trick shot at the table: its lesson and goal, up before play until tapped away; your bid, placed for you when the
 * shot writes it; and, once the hand is over, whether it was solved, recorded in the campaign, with what to say: the
 * seal it earned, or a missed shot's lesson again.
 */
final class ShotGuide {

	private static final String SOLVED = "Solved!", MISSED = "Not this time", SEAL = "+1 seal";

	final TrickShot shot;
	private final PracticeCoach.Tip intro;
	private boolean introOpen = true, solved;
	private String title = "", line = "";

	ShotGuide(TrickShot shot) {
		this.shot = shot;
		this.intro = new PracticeCoach.Tip("shot", shot.title + "\n\n" + shot.lesson() + "\n\n" + shot.goalText(),
				PracticeCoach.Anchor.TABLE, -1, null);
	}

	PracticeCoach.Tip tip() {
		return introOpen ? intro : null;
	}

	void dismiss() {
		introOpen = false;
	}

	boolean holds(TableFlow f) {
		if (introOpen) {
			return true;
		}
		int written = shot.bid(Seating.YOU);
		if (written >= 0 && f.yourTurnToBid()) {
			f.bid(written);
		}
		return false;
	}

	void finish(Match m, Campaign progress) {
		solved = shot.reached(m);
		title = solved ? SOLVED : MISSED;
		line = solved ? SEAL : shot.lesson();
		if (solved) {
			progress.solve(shot.id);
		}
	}

	boolean solved() {
		return solved;
	}

	String title() {
		return title;
	}

	String line() {
		return line;
	}
}
