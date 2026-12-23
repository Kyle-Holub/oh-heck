package ohheck.lwjgl3;

import java.util.List;

import ohheck.OhHeckGame;
import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.platform.GameOptions;

/*
 * Campaign games played to the end by a bot in your seat, for the endings the Tour and the Wanders
 * don't reach. Most hands are skipped. Each game's ending shows for a while, and one that never ends is left.
 */
final class Season implements Run {

	private static final List<Integer> SKIPPED = List.of(1, 2, 3, 5, 6);
	private static final int ENDING_SHOWN = 30, LONGEST = 420;

	private final List<Runnable> games;
	private int next, playing = LONGEST, ending;

	Season(OhHeckGame game) {
		games = List.of(() -> game.playCampaign(Chapter.ONE, Stage.DUEL), () -> game.playCampaign(Chapter.TWO, Stage.FINAL),
				() -> game.playCampaign(Chapter.FOUR, Stage.TABLE),
				() -> game.playCampaign(Chapter.THREE, Stage.DUEL),
				() -> game.playCampaign(Chapter.THREE, Stage.SECOND), () -> game.showHallOfFame(null));
	}

	static GameOptions options(GameOptions.FrameListener listener) {
		GameOptions o = Tour.options(listener);
		o.skipHands.clear();
		o.skipHands.addAll(SKIPPED);
		return o;
	}

	@Override
	public void onFrame(String state) {
		playing++;
		ending = state.contains("gameover") ? ending + 1 : 0;
		if (ending >= ENDING_SHOWN || playing >= LONGEST) {
			playing = 0;
			ending = 0;
			if (next < games.size()) {
				games.get(next).run();
			}
			next++;
		}
	}

	@Override
	public boolean over() {
		return next > games.size();
	}
}
