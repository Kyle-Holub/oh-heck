package ohheck.table;

import ohheck.campaign.PracticeCoach;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;

/* The table as its parts read it: the flow of the game, where things go, your touches, who sits there and how the game ends. */
interface TableScene {

	TableFlow flow();

	TableLayout layout();

	TableInput input();

	TableCast cast();

	GameEnd end();

	float time();

	default Match match() {
		return flow().match();
	}

	default TableState state() {
		return flow().state();
	}

	default float stateTime() {
		return flow().stateTime();
	}

	default boolean humanCanPlay() {
		return !input().menuOpen() && flow().yourTurnToPlay();
	}

	default boolean finishing() {
		return false;
	}

	default PracticeCoach.Tip tip() {
		return null;
	}

	default ShotGuide shot() {
		return null;
	}

	default ChallengeView challenge() {
		return null;
	}

	default String devButton() {
		return null;
	}

	default int leaving() {
		return -1;
	}

	default boolean playable(Card c) {
		return match().legalPlays(Seating.YOU).contains(c);
	}

	default boolean bidAllowed(int b) {
		return true;
	}

	default int reviewing() {
		return OverlayTargets.REVIEW_CLOSED;
	}

	default boolean showdownLost() {
		return false;
	}

	default boolean newBest() {
		return false;
	}

	default boolean resultsShown() {
		return state() == TableState.GAME_OVER && end().resultsShown(stateTime());
	}

	default float sinceResults() {
		return end().sinceResults(stateTime());
	}
}
