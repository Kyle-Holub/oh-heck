package ohheck.table;

import java.util.List;
import java.util.Random;

import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.FinalThree;
import ohheck.campaign.PracticeCoach;
import ohheck.campaign.PracticeRound;
import ohheck.campaign.Stage;
import ohheck.campaign.TableChallenge;
import ohheck.platform.GameOptions;
import ohheck.players.Difficulty;
import ohheck.players.Player;
import ohheck.players.Seating;
import ohheck.records.SavedGame;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;

/*
 * What sets one kind of table apart (a custom game, the practice round, a campaign table or duel, a trick shot): who sits down and
 * under which rules (and the TableCast that names them), the sign that drops in, the duel's cloth, saving as it goes,
 * the record a campaign table leaves (your place, its challenge, and who leaves the final table), and where the
 * table leads once it's over: from a final table straight on to its three-handed game, unless you left. In practice the guide may hold
 * the table while it shows a tip, hold back a move it isn't teaching, and close the round with its finale; a trick
 * shot's guide holds it for the shot's intro and records the shot once its one hand is over.
 */
final class TableSession {

	private static final String PRACTICE_SIGN = "Practice round";

	final TableKind kind;
	private final PracticeGuide guide;
	private final ShotGuide shot;
	private final ChallengeView challenge;
	final GameRecorder recorder;
	final String sign;
	private final GameHost game;
	private final Chapter chapter;
	private final Stage stage;
	private final boolean firstPractice;
	private final Seating finalThree;
	private int leaving = -1;
	private boolean prizesWaiting;
	private Difficulty level;
	private Seating players;
	private TableCast cast;

	TableSession(GameHost game, TableSetup setup) {
		this.game = game;
		this.kind = setup.kind;
		this.chapter = setup.chapter;
		this.stage = setup.stage;
		this.firstPractice = setup.firstPractice;
		this.finalThree = setup.finalThree;
		this.guide = kind == TableKind.PRACTICE ? new PracticeGuide(game.assets(), GameOptions.random(game.options().seed, 0xF1A1EL)) : null;
		this.shot = kind == TableKind.TRICK_SHOT ? new ShotGuide(setup.shot) : null;
		this.recorder = new GameRecorder(game.records(), chapter, stage);
		this.challenge = challengeView();
		this.sign = sign();
	}

	private ChallengeView challengeView() {
		TableChallenge t = kind == TableKind.CAMPAIGN ? TableChallenge.at(chapter, stage) : null;
		return t == null ? null : new ChallengeView(t, chapter, game.records().campaign().met(t));
	}

	ChallengeView challenge() {
		return challenge;
	}

	private String sign() {
		return switch (kind) {
		case PRACTICE -> PRACTICE_SIGN;
		case TRICK_SHOT -> shot.shot.title;
		case CUSTOM -> "Custom game – " + game.settings().mode().label;
		case CAMPAIGN, DUEL -> "Chapter " + chapter.numeral() + " - " + stage.title;
		};
	}

	TableFlow.Listener keeper() {
		if (shot != null) {
			return new TableFlow.Listener() {
				@Override
				public void handEnded(Match m) {
					shot.finish(m, game.records().campaign());
					game.records().saveCampaign();
				}
			};
		}
		if (!kind.saved()) {
			return new TableFlow.Listener() {
			};
		}
		if (!kind.campaign()) {
			return recorder;
		}
		return new TableFlow.Listener() {
			@Override
			public void gameEnded(Match m) {
				recorder.gameEnded(m);
				finish(m);
			}
		};
	}

	private void finish(Match m) {
		if (placed()) {
			game.records().campaign().place(chapter, stage, m.placeOf(Seating.YOU));
		}
		if (playsOnInThree()) {
			leaving = FinalThree.leaving(m);
		}
		if (challenge != null && challenge.met(m)) {
			game.records().campaign().meet(challenge.challenge);
		}
		if (m.leaders().equals(List.of(Seating.YOU))) {
			win();
		}
		game.records().saveCampaign();
	}

	private boolean playsOnInThree() {
		return FinalThree.PLAYED && stage == Stage.FINAL;
	}

	void forceWin(Match m) {
		if (placed()) {
			game.records().campaign().place(chapter, stage, 1);
		}
		if (playsOnInThree()) {
			leaving = FinalThree.lowestRival(m);
		}
		if (challenge != null) {
			game.records().campaign().meet(challenge.challenge);
		}
		recorder.forcedWin(m);
		win();
	}

	void skipShot() {
		game.records().campaign().solve(shot.shot.id);
		game.records().saveCampaign();
	}

	private boolean placed() {
		return stage != Stage.DUEL;
	}

	private void win() {
		prizesWaiting = kind == TableKind.DUEL && !game.records().campaign().cleared(chapter);
		game.records().campaign().win(chapter, stage);
		game.records().saveCampaign();
	}

	int leaving() {
		return leaving;
	}

	boolean prizesWaiting() {
		return prizesWaiting;
	}

	Seating seatFresh(Random seating) {
		level = game.settings().difficulty();
		players = switch (kind) {
		case PRACTICE -> PracticeRound.RIVALS;
		case TRICK_SHOT -> shot.shot.seating();
		case CAMPAIGN, DUEL -> stage == Stage.TRIO ? finalThree : chapter.seating(stage).shuffled(seating);
		case CUSTOM -> Player.draw(level, seating);
		};
		if (kind.saved()) {
			recorder.table(level, players);
		}
		cast = new TableCast(players, kind, chapter == null ? -1 : chapter.championId);
		return players;
	}

	Seating seatSaved(SavedGame saved, Random seating) {
		level = saved.level();
		players = saved.players() != null ? saved.players() : Player.draw(level, seating);
		if (kind.saved()) {
			recorder.table(level, players);
		}
		cast = new TableCast(players, kind, chapter == null ? -1 : chapter.championId);
		return players;
	}

	int championId() {
		return kind.campaign() && stage != Stage.TABLE ? chapter.championId : -1;
	}

	Match newMatch(Random deck) {
		return switch (kind) {
		case PRACTICE -> PracticeRound.match();
		case TRICK_SHOT -> shot.shot.deal();
		case CAMPAIGN, DUEL -> Match.random(players.players(), deck, chapter.rules(stage));
		case CUSTOM -> Match.random(players.players(), deck, game.settings().rules());
		};
	}

	void save(Match m) {
		if (!kind.saved()) {
			return;
		}
		if (m.phase() == Match.Phase.GAME_OVER) {
			game.records().clearSavedGame();
		} else {
			game.records().saveGame(saving(m));
		}
	}

	SavedGame saving(Match m) {
		return new SavedGame(m, level, players, chapter, stage);
	}

	Cosmetic duelLook() {
		if (kind != TableKind.DUEL) {
			return null;
		}
		return Cosmetic.of(chapter);
	}

	TableCast cast() {
		return cast;
	}

	boolean allows(Match m, Move move) {
		return guide == null || guide.allows(m, move);
	}

	PracticeCoach.Tip tip() {
		return switch (kind) {
		case PRACTICE -> guide.tip();
		case TRICK_SHOT -> shot.tip();
		default -> null;
		};
	}

	ShotGuide shot() {
		return shot;
	}

	boolean finishing() {
		return guide != null && guide.finishing();
	}

	void dismissTip() {
		if (guide != null) {
			guide.dismiss();
		}
		if (shot != null) {
			shot.dismiss();
		}
	}

	boolean holdsTheTable(TableScene t, float dt) {
		if (shot != null) {
			return shot.holds(t.flow());
		}
		if (guide == null) {
			return false;
		}
		if (guide.finishing()) {
			guide.stepFinale(dt, t.layout().w, t.layout().h);
			if (guide.finaleEnds()) {
				game.finishPractice();
			}
			return true;
		}
		return guide.update(t);
	}

	boolean holdsBid(TableScene t, int b) {
		return guide != null && (!t.flow().trumpFaceUp() || guide.update(t) || !guide.allows(t.match(), new Move.Bid(Seating.YOU, b)));
	}

	boolean holdsPlay(TableScene t, Card c) {
		return guide != null && (guide.update(t) || !t.playable(c));
	}

	void drawFinale(Painter paint, float w, float h) {
		if (finishing()) {
			guide.drawFinale(paint, w, h);
		}
	}

	String stateTag(TableScene t) {
		PracticeCoach.Tip tip = tip();
		if (kind == TableKind.TRICK_SHOT) {
			return tip != null ? "shot:" + shot.shot.id : "shot:" + shot.shot.id + ":" + TableState.describe(t);
		}
		if (tip != null) {
			return "tip:" + tip.id();
		}
		return kind == TableKind.PRACTICE ? "practice:" + TableState.describe(t) : TableState.describe(t);
	}

	Chapter sigil() {
		return kind.campaign() ? chapter : null;
	}

	boolean showdownLost(Match m) {
		return kind == TableKind.DUEL && m.placeOf(Seating.YOU) != 1;
	}

	void playAgain() {
		game.playCampaign(chapter, stage);
	}

	boolean returnsToChapter() {
		return kind.campaign() && !prizesWaiting && leaving <= Seating.YOU;
	}

	void leave(float time) {
		if (kind == TableKind.PRACTICE && firstPractice) {
			guide.startFinale(time);
		} else if (kind == TableKind.PRACTICE) {
			game.back();
		} else if (prizesWaiting) {
			game.showChapterCleared(chapter);
		} else if (leaving > Seating.YOU) {
			game.playFinalThree(chapter, FinalThree.staying(players, leaving));
		} else if (kind.campaign()) {
			game.showChapter(chapter);
		} else {
			game.showHallOfFame(recorder.logged());
		}
	}
}
