package ohheck.campaign;

import java.util.Random;

import ohheck.players.Bot;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.rules.Move;

/*
 * One attempt at a trick shot: the deal, your moves, and the others' replies as they come. The written bids are
 * placed in turn; every other move of the others is their own player's habit at a Normal player's strength, dealt
 * fresh on each restart so a line always meets the same replies.
 */
public final class TrickShotPlay {

	private final TrickShot shot;
	private final Bot[] bots = new Bot[Seating.SEATS];
	private Match match;

	public TrickShotPlay(TrickShot shot) {
		this.shot = shot;
		restart();
	}

	public TrickShot shot() {
		return shot;
	}

	public Match match() {
		return match;
	}

	public void restart() {
		match = shot.deal();
		for (int seat = 1; seat < Seating.SEATS; seat++) {
			bots[seat] = shot.player(seat).habitBot(new Random(seat));
		}
	}

	private boolean written() {
		return match.phase() == Match.Phase.BIDDING && shot.bid(match.currentSeat()) >= 0;
	}

	public boolean yourTurn() {
		return !over() && match.currentSeat() == Seating.YOU && !written();
	}

	public boolean othersToMove() {
		return !over() && !yourTurn();
	}

	public boolean over() {
		return match.phase() == Match.Phase.HAND_OVER || match.phase() == Match.Phase.GAME_OVER;
	}

	public boolean solved() {
		return over() && shot.reached(match);
	}

	public void move(Move m) {
		if (!yourTurn()) {
			throw new IllegalStateException("Not your turn");
		}
		match.apply(m);
	}

	public void stepOthers() {
		if (!othersToMove()) {
			return;
		}
		int seat = match.currentSeat();
		match.apply(written() ? new Move.Bid(seat, shot.bid(seat)) : bots[seat].chooseMove(match.view(seat)));
	}

	public void finishOthers() {
		while (othersToMove()) {
			stepOthers();
		}
	}
}
