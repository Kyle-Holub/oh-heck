package ohheck.table;

import ohheck.campaign.Chapter;
import ohheck.campaign.TableChallenge;
import ohheck.rules.Match;

/*
 * The words a campaign table shows for its challenge: the progress in the challenge note during play, rebuilt only when the count
 * moves, and the results line once the game is over, which says whether the seal is new.
 */
final class ChallengeView {

	private static final String MET = "Challenge met", MET_GOAL = "Challenge met: ", MISSED_GOAL = "Challenge missed: ", NEW_SEAL = "+1 seal",
			EARNED_BEFORE = "Seal earned before";

	final TableChallenge challenge;
	final Chapter chapter;
	private final boolean metBefore;
	private int counted = -1;
	private String progress = "", title = "", note = "";

	ChallengeView(TableChallenge challenge, Chapter chapter, boolean metBefore) {
		this.challenge = challenge;
		this.chapter = chapter;
		this.metBefore = metBefore;
	}

	String progress(Match m) {
		int now = Math.min(challenge.count(m), challenge.needed);
		if (now != counted) {
			counted = now;
			progress = now >= challenge.needed ? MET : challenge.counted(chapter) + "  " + now + " / " + challenge.needed;
		}
		return progress;
	}

	boolean met(Match m) {
		return challenge.met(m);
	}

	private void settle(Match m) {
		boolean met = challenge.met(m);
		title = (met ? MET_GOAL : MISSED_GOAL) + challenge.goal(chapter);
		if (met) {
			note = metBefore ? EARNED_BEFORE : NEW_SEAL;
		} else {
			note = progress(m);
		}
	}

	String title(Match m) {
		if (title.isEmpty()) {
			settle(m);
		}
		return title;
	}

	String note(Match m) {
		if (note.isEmpty()) {
			settle(m);
		}
		return note;
	}
}
