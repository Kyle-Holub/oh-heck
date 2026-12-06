package ohheck.table;

import ohheck.campaign.Stage;
import ohheck.ui.CardWipe;

/*
 * What sort of game a table plays, and what follows from it: whether it is saved and counted in the statistics,
 * whether it ends on the podium, how it opens (a curtain of cards for a custom game, a warm light for a campaign
 * table, the versus banner for a duel) and when the location sign drops, after that opening; a practice round's
 * or a trick shot's drops once its first tip is tapped away.
 */
enum TableKind {
	CUSTOM(CardWipe.LENGTH), PRACTICE(-1), CAMPAIGN(0.8f), DUEL(VersusBanner.LENGTH), TRICK_SHOT(-1);

	final float signFrom;

	TableKind(float signFrom) {
		this.signFrom = signFrom;
	}

	static TableKind of(boolean practice, Stage stage, boolean trickShot) {
		return trickShot ? TRICK_SHOT : practice ? PRACTICE : stage == null ? CUSTOM : stage == Stage.DUEL ? DUEL : CAMPAIGN;
	}

	boolean campaign() {
		return this == CAMPAIGN || this == DUEL;
	}

	boolean saved() {
		return this != PRACTICE && this != TRICK_SHOT;
	}

	boolean highScores() {
		return this == CUSTOM;
	}

	boolean podium() {
		return this == CUSTOM || this == CAMPAIGN;
	}
}
