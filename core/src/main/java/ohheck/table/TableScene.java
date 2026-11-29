package ohheck.table;

import ohheck.campaign.PracticeCoach;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;

/* The table as its parts read it. */
interface TableScene {

	TableFlow flow();

	default Match match() {
		return flow().match();
	}

	default TableState state() {
		return flow().state();
	}

	default float stateTime() {
		return flow().stateTime();
	}

	float time();

	String name(int seat);

	default String habit(int seat) {
		return "";
	}

	TableLayout layout();

	TableInput input();

	default boolean humanCanPlay() {
		return !input().menuOpen() && flow().yourTurnToPlay();
	}

	default boolean finishing() {
		return false;
	}

	default boolean inPractice() {
		return false;
	}

	default String placardName(int seat) {
		return name(seat);
	}

	default boolean playable(Card c) {
		return match().legalPlays(Seating.YOU).contains(c);
	}

	default boolean bidAllowed(int b) {
		return true;
	}

	default PracticeCoach.Tip tip() {
		return null;
	}

	default boolean inCampaign() {
		return false;
	}

	default boolean prizesWaiting() {
		return false;
	}

	default int reviewing() {
		return OverlayTargets.REVIEW_CLOSED;
	}

	boolean resultsShown();

	default float podiumTime() {
		return -1;
	}

	default boolean podiumDone() {
		return false;
	}

	default float sinceResults() {
		return 0;
	}
}
