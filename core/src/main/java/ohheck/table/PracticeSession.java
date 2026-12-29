package ohheck.table;

import java.util.Random;

import ohheck.campaign.PracticeCoach;
import ohheck.campaign.PracticeRound;
import ohheck.platform.GameOptions;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;

/*
 * The practice round. Its guide may hold the table while it shows a tip and hold back a move it isn't teaching, and it
 * closes a first round with its finale.
 */
final class PracticeSession extends TableSession {

	private final PracticeGuide guide;
	private final boolean first;

	PracticeSession(GameHost game, boolean first) {
		super(game, TableKind.PRACTICE);
		this.first = first;
		guide = new PracticeGuide(game.assets(), GameOptions.random(game.options().seed, 0xF1A1EL));
	}

	@Override
	String sign() {
		return "Practice round";
	}

	@Override
	Seating players(Random seating) {
		return PracticeRound.RIVALS;
	}

	@Override
	Match match(Random deck) {
		return PracticeRound.match();
	}

	@Override
	void start(TableFlow flow, Match m) {
		flow.useBots(PracticeRound.bots());
		super.start(flow, m);
	}

	@Override
	PracticeCoach.Tip tip() {
		return guide.tip();
	}

	@Override
	void dismissTip() {
		guide.dismiss();
	}

	@Override
	boolean allows(Match m, Move move) {
		return PracticeRound.allowed(m, move);
	}

	@Override
	boolean holdsTheTable(TableScene t, float dt) {
		if (!guide.finishing()) {
			return guide.update(t);
		}
		guide.stepFinale(dt, t.layout().w, t.layout().h);
		if (guide.finaleEnds()) {
			game.finishPractice();
		}
		return true;
	}

	@Override
	boolean holdsBid(TableScene t, int b) {
		return !t.flow().trumpFaceUp() || guide.update(t) || !PracticeRound.allowed(t.match(), new Move.Bid(Seating.YOU, b));
	}

	@Override
	boolean holdsPlay(TableScene t, Card c) {
		return guide.update(t) || !t.playable(c);
	}

	@Override
	boolean finishing() {
		return guide.finishing();
	}

	@Override
	void drawFinale(Painter paint, float w, float h) {
		if (guide.finishing()) {
			guide.drawFinale(paint, w, h);
		}
	}

	@Override
	String stateTag(TableScene t) {
		return guide.tip() != null ? "tip:" + guide.tip().id() : "practice:" + super.stateTag(t);
	}

	@Override
	void leave(float time) {
		if (first) {
			guide.startFinale(time);
		} else {
			game.back();
		}
	}
}
