package ohheck.table;

/*
 * Orders the game's end: the cards fall, then the scores, after fireworks first if you won. A tap while the
 * cards are falling skips to the scores.
 */
final class GameEnd {

	static final float FIREWORKS_FIRST = 1.4f, SCORES_AFTER_CARDS = 0.3f;

	private boolean started, waitingForCards, celebrate, celebrated;
	private float cardsGoneAt = Float.MAX_VALUE;

	void start(boolean won) {
		started = true;
		waitingForCards = true;
		celebrate = won;
		celebrated = false;
		cardsGoneAt = Float.MAX_VALUE;
	}

	void reset() {
		started = false;
		waitingForCards = false;
		cardsGoneAt = Float.MAX_VALUE;
	}

	boolean update(float stateTime, boolean cardsGone) {
		if (waitingForCards && cardsGone) {
			waitingForCards = false;
			cardsGoneAt = stateTime;
		}
		if (celebrate && !celebrated && stateTime >= cardsGoneAt) {
			celebrated = true;
			return true;
		}
		return false;
	}

	private float resultsDelay() {
		return celebrate ? FIREWORKS_FIRST : SCORES_AFTER_CARDS;
	}

	float sinceResults(float stateTime) {
		return stateTime - cardsGoneAt - resultsDelay();
	}

	boolean resultsShown(float stateTime) {
		return started && !waitingForCards && sinceResults(stateTime) >= 0;
	}

	void tap(float stateTime) {
		if (started && waitingForCards) {
			waitingForCards = false;
			cardsGoneAt = stateTime - resultsDelay();
		}
	}
}
