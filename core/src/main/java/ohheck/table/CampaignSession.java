package ohheck.table;

import java.util.List;
import java.util.Random;

import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.FinalThree;
import ohheck.campaign.Stage;
import ohheck.campaign.TableChallenge;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.ui.GameHost;

/*
 * A table of a campaign chapter, or its duel, which wears the chapter's cloth. It records your place, the table's
 * challenge and a win, and leads back to the chapter: from a duel that clears it by way of its prizes, and from a final
 * table straight on to the game of the three who stay, unless you are the one who leaves.
 */
final class CampaignSession extends SavedSession {

	private static final String WIN = "Win";

	private final Seating finalThree;
	private final ChallengeView challenge;
	private int leaving = -1;
	private boolean prizesWaiting;

	CampaignSession(GameHost game, TableSetup setup) {
		super(game, setup);
		finalThree = setup.finalThree;
		TableChallenge t = duel() ? null : TableChallenge.at(chapter, stage);
		challenge = t == null ? null : new ChallengeView(t, chapter, progress().met(t));
	}

	private Campaign progress() {
		return game.records().campaign();
	}

	private boolean duel() {
		return stage == Stage.DUEL;
	}

	private boolean playsOnInThree() {
		return FinalThree.PLAYED && stage == Stage.FINAL;
	}

	@Override
	String sign() {
		return "Chapter " + chapter.numeral() + " - " + stage.title;
	}

	@Override
	Seating freshPlayers(Difficulty level, Random seating) {
		return stage == Stage.TRIO ? finalThree : chapter.seating(stage).shuffled(seating);
	}

	@Override
	Match freshMatch(Seating players, Random deck) {
		return Match.random(players.players(), deck, chapter.rules(stage));
	}

	@Override
	void start(TableFlow flow, Match m) {
		super.start(flow, m);
		if (duel()) {
			flow.enter(TableState.VERSUS);
		}
	}

	@Override
	public void gameEnded(Match m) {
		super.gameEnded(m);
		place(m.placeOf(Seating.YOU));
		if (playsOnInThree()) {
			leaving = FinalThree.leaving(m);
		}
		if (challenge != null && challenge.met(m)) {
			progress().meet(challenge.challenge);
		}
		if (m.leaders().equals(List.of(Seating.YOU))) {
			win();
		}
		game.records().saveCampaign();
	}

	@Override
	void forceWin(Match m) {
		place(1);
		if (playsOnInThree()) {
			leaving = FinalThree.lowestRival(m);
		}
		if (challenge != null) {
			progress().meet(challenge.challenge);
		}
		recorder.forcedWin(m);
		win();
		game.records().saveCampaign();
	}

	private void place(int place) {
		if (!duel()) {
			progress().place(chapter, stage, place);
		}
	}

	private void win() {
		prizesWaiting = duel() && !progress().cleared(chapter);
		progress().win(chapter, stage);
	}

	@Override
	int championId() {
		return stage == Stage.TABLE ? -1 : chapter.championId;
	}

	@Override
	Chapter sigil() {
		return chapter;
	}

	@Override
	Cosmetic duelLook() {
		return duel() ? Cosmetic.of(chapter) : null;
	}

	@Override
	ChallengeView challenge() {
		return challenge;
	}

	@Override
	int leaving() {
		return leaving;
	}

	@Override
	boolean showdownLost(Match m) {
		return duel() && m.placeOf(Seating.YOU) != 1;
	}

	@Override
	void playAgain() {
		game.playCampaign(chapter, stage);
	}

	@Override
	String devButton() {
		return WIN;
	}

	@Override
	boolean returnsToChapter() {
		return !prizesWaiting && leaving <= Seating.YOU;
	}

	@Override
	void leave(float time) {
		if (prizesWaiting) {
			game.showChapterCleared(chapter);
		} else if (leaving > Seating.YOU) {
			game.playFinalThree(chapter, FinalThree.staying(seated(), leaving));
		} else {
			game.showChapter(chapter);
		}
	}
}
