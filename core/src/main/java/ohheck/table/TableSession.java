package ohheck.table;

import java.util.List;
import java.util.Random;

import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.PracticeCoach;
import ohheck.campaign.PracticeRound;
import ohheck.campaign.Stage;
import ohheck.fx.Sparks;
import ohheck.players.Difficulty;
import ohheck.players.Player;
import ohheck.players.Seating;
import ohheck.records.SavedGame;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.rules.RuleSet;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;

/*
 * What sets one kind of table apart (a custom game, the practice round, a campaign table or duel): who sits down and
 * under which rules (and the TableCast that names them), the sign that drops in, the duel's cloth, saving as it goes,
 * the record a won campaign table leaves, and where the table leads once it's over. In practice the guide may hold
 * the table while it shows a tip, hold back a move it isn't teaching, and close the round with its finale.
 */
final class TableSession {

	private static final String PRACTICE_SIGN = "Practice round";

	final TableKind kind;
	private final PracticeGuide guide;
	final GameRecorder recorder;
	final String sign;
	private final GameHost game;
	private final Chapter chapter;
	private final Stage stage;
	private boolean firstPractice, prizesWaiting;
	private Difficulty level;
	private Seating players;
	private TableCast cast;

	TableSession(GameHost game, Chapter chapter, Stage stage, boolean practice) {
		this.game = game;
		this.chapter = chapter;
		this.stage = stage;
		this.kind = TableKind.of(practice, stage);
		this.guide = practice ? new PracticeGuide() : null;
		this.recorder = new GameRecorder(game.records(), kind.campaign());
		this.sign = practice ? PRACTICE_SIGN
				: kind.campaign() ? "Chapter " + chapter.number() + " – " + stage.title : "Custom game – " + game.settings().mode().label;
	}

	void firstPractice() {
		firstPractice = true;
	}

	TableFlow.Listener keeper() {
		if (!kind.campaign()) {
			return recorder;
		}
		return new TableFlow.Listener() {
			@Override
			public void handEnded(Match m) {
				recorder.handEnded(m);
			}

			@Override
			public void gameEnded(Match m) {
				recorder.gameEnded(m);
				if (m.leaders().equals(List.of(Seating.YOU))) {
					win();
				}
			}
		};
	}

	void win() {
		prizesWaiting = kind == TableKind.DUEL && !game.records().campaign().cleared(chapter);
		game.records().campaign().win(chapter, stage);
		game.records().saveCampaign();
	}

	boolean prizesWaiting() {
		return prizesWaiting;
	}

	Seating seatFresh(Random seating) {
		level = game.settings().difficulty();
		players = kind == TableKind.PRACTICE ? PracticeRound.RIVALS : kind.campaign() ? chapter.seating(stage) : Player.draw(level, seating);
		if (kind.saved()) {
			recorder.table(level, players, true);
		}
		cast = new TableCast(players, kind == TableKind.PRACTICE, kind.campaign());
		return players;
	}

	Seating seatSaved(SavedGame saved, Random seating) {
		level = saved.level();
		players = saved.players() != null ? saved.players() : Player.draw(level, seating);
		if (kind.saved()) {
			recorder.table(level, players, false);
		}
		cast = new TableCast(players, kind == TableKind.PRACTICE, kind.campaign());
		return players;
	}

	int championId() {
		return kind.campaign() && stage != Stage.TABLE ? chapter.championId : -1;
	}

	Match newMatch(Random deck) {
		if (guide != null) {
			return PracticeRound.match();
		}
		RuleSet rules = kind.campaign() ? chapter.rules(stage) : game.settings().rules();
		return Match.random(players.players(), deck, rules);
	}

	void save(Match m) {
		if (!kind.saved()) {
			return;
		}
		if (m.phase() == Match.Phase.GAME_OVER) {
			game.records().clearSavedGame();
		} else {
			game.records().saveGame(new SavedGame(m, level, players, chapter, stage));
		}
	}

	Cosmetic duelLook() {
		if (kind != TableKind.DUEL) {
			return null;
		}
		for (Cosmetic c : Cosmetic.values()) {
			if (c.wonBy == chapter) {
				return c;
			}
		}
		return null;
	}

	TableCast cast() {
		return cast;
	}

	boolean allows(Match m, Move move) {
		return guide == null || guide.allows(m, move);
	}

	PracticeCoach.Tip tip() {
		return guide == null ? null : guide.tip();
	}

	boolean finishing() {
		return guide != null && guide.finishing();
	}

	void dismissTip() {
		if (guide != null) {
			guide.dismiss();
		}
	}

	boolean holdsTheTable(TableScene t, float was, float now, Sparks sparks) {
		if (guide == null) {
			return false;
		}
		if (guide.finishing()) {
			if (guide.finaleFlips(was, now)) {
				sparks.burst(t.layout().w / 2, t.layout().h / 2, 120);
			}
			if (guide.finaleEnds(now)) {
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

	void drawFinale(Painter paint, TableScene t, float w, float h) {
		if (finishing()) {
			guide.drawFinale(paint, t.layout(), t.match(), t.time(), w, h);
		}
	}

	String stateTag(TableScene t) {
		PracticeCoach.Tip tip = tip();
		return tip != null ? "tip:" + tip.id() : guide != null ? "practice:" + TableState.describe(t) : TableState.describe(t);
	}

	void leave(float time) {
		if (guide != null && firstPractice) {
			guide.startFinale(time);
		} else if (guide != null) {
			game.back();
		} else if (prizesWaiting) {
			game.showChapterCleared(chapter);
		} else if (kind.campaign()) {
			game.showCampaign();
		} else {
			game.showHallOfFame(recorder.newHighScore());
		}
	}

	void playAgain() {
		if (kind.campaign()) {
			game.playCampaign(chapter, stage);
		} else {
			game.newGame();
		}
	}
}
