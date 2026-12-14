package ohheck.table;

import ohheck.ui.CardWipe;

/*
 * What sort of game a table plays, and what follows from it: whether it is saved and counted in the statistics,
 * how it opens (a curtain of cards for a custom game, a warm light for a campaign
 * table, the versus banner for a duel) and when the location sign drops, after that opening; a practice round's
 * or a trick shot's drops once its first tip is tapped away.
 */
enum TableKind {
	CUSTOM(CardWipe.LENGTH), PRACTICE(-1), CAMPAIGN(0.8f), DUEL(VersusBanner.LENGTH), TRICK_SHOT(-1);

	final float signFrom;

	TableKind(float signFrom) {
		this.signFrom = signFrom;
	}

	float coveredFor() {
		return this == CUSTOM ? CardWipe.LENGTH : 0;
	}

	boolean campaign() {
		return this == CAMPAIGN || this == DUEL;
	}

	boolean saved() {
		return this != PRACTICE && this != TRICK_SHOT;
	}
}
