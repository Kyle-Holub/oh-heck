package ohheck.table;

import java.util.List;

import ohheck.campaign.Campaign;
import ohheck.campaign.PracticeCoach;
import ohheck.campaign.TrickShot;
import ohheck.campaign.TrickShots;
import ohheck.players.Seating;
import ohheck.rules.Match;

/*
 * A trick shot at the table: its lesson and goal, up before play until tapped away; your bid, placed for you when the
 * shot writes it; and, once the hand is over, whether the shot was made, recorded in the campaign, with what to say:
 * a missed shot's lesson again, or for the last of a chapter's shots a word that the champion's game is learned.
 */
final class ShotGuide {

	private static final String MADE = "Shot made!", MISSED = "Not this time", ALL_MADE = "Every shot made!";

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
		title = solved ? MADE : MISSED;
		line = solved ? "" : shot.lesson();
		if (!solved) {
			return;
		}
		boolean lastOne = !progress.allMade(shot.chapter);
		progress.solve(shot.id);
		if (lastOne && progress.allMade(shot.chapter)) {
			title = ALL_MADE;
			line = "You know " + shot.chapter.champion().name + "'s game now. The final table awaits.";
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

	TrickShot next() {
		List<TrickShot> all = TrickShots.of(shot.chapter);
		int at = all.indexOf(shot);
		return at + 1 < all.size() ? all.get(at + 1) : null;
	}
}
