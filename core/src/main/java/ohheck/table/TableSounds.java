package ohheck.table;

import java.util.List;

import ohheck.platform.Audio;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.rules.Suit;

/*
 * The table's sounds and buzzes. A card's sound waits for it to land (heavier for yours, deeper for a trump cutting
 * another suit's lead); the rest come as the table moves on: a knock when your turn comes, cards raked to the
 * winner, a coin for a made bid, the hearth crackling as momentum builds, and the music and every sound muffled,
 * the sounds warbling too, while your bid hangs on the last trick. A bigger bid made pays more coins, and winning every trick of a big hand
 * rings like a medal, as does meeting the challenge. Your bid and a picked trump
 * are pressed home like wax seals, blind bids are turned over with a riffle, a rival's swap with the widow whispers, a card kept or refused is laid down, yours louder,
 * and sudden death opens on a drum. The draw for the first dealer slaps each card down and over, rings out for the
 * high card and chinks as the dealer's chip lands. The score card counts up with coins ticking onto the pile, faster as it goes,
 * and chinks as your points reach your placard and as the crown finds a new leader.
 * Touches answer too: a tick when you touch a card, a thump and a double buzz for a card refused, a tankard knock
 * for a refused bid, paper when the widow is lifted, a tick when the stopwatch comes out, paper when the challenge note does.
 */
final class TableSounds implements TableFlow.Listener {

	private final Audio audio;
	private static final float TICK_SLOW = 0.11f, TICK_FAST = 0.04f, COIN_EVERY = 0.09f, CROWN_COIN = 0.6f;
	private float now, landsAt = -1, nextTick, halfwayWas = -1, pickWas = -1, resultsWas, nextCoin;
	private int coinsDue;
	private boolean landingIsYours, landingCuts, wasYourTurn, wasSweeping, wasTense;

	TableSounds(Audio audio) {
		this.audio = audio;
	}

	void touchedCard() {
		audio.buzz(Audio.Buzz.TICK);
	}

	void stopwatchShown() {
		audio.play(Audio.Effect.TICK);
	}

	void challengeShown() {
		audio.play(Audio.Effect.PAPER);
	}

	void challengeMet() {
		audio.play(Audio.Effect.MEDAL);
	}

	void refusedCard() {
		audio.play(Audio.Effect.THUP);
		audio.buzz(Audio.Buzz.DOUBLE);
	}

	void refusedBid() {
		audio.play(Audio.Effect.TANKARD);
	}

	void liftedWidow() {
		audio.play(Audio.Effect.PAPER);
	}

	@Override
	public void shuffling() {
		audio.play(Audio.Effect.SHUFFLE);
	}

	@Override
	public void played(Match m, int seat, Card c) {
		Suit lead = (m.currentTrick().isEmpty() ? m.lastTrick() : m.currentTrick()).get(0).suit();
		landsAt = now + TrickView.PLAY_FLIGHT;
		landingIsYours = seat == Seating.YOU;
		landingCuts = c.suit() == m.trump() && lead != m.trump();
	}

	@Override
	public void beforeDeal(Match m) {
		if (m.suddenDeath()) {
			audio.play(Audio.Effect.DRUM);
			audio.buzz(Audio.Buzz.HEARTBEAT);
		}
	}

	@Override
	public void changed(Match m) {
		List<Move> moves = m.moves();
		Move last = moves.isEmpty() ? null : moves.get(moves.size() - 1);
		if (last instanceof Move.Bid bid) {
			if (bid.seat() == Seating.YOU) {
				audio.play(Audio.Effect.STAMP);
				audio.buzz(Audio.Buzz.THUD);
			}
			if (m.rules().blindBids && m.phase() == Match.Phase.PLAYING) {
				audio.play(Audio.Effect.RIFFLE);
			}
		} else if (last instanceof Move.PickTrump) {
			audio.play(Audio.Effect.STAMP);
		} else if (last instanceof Move.SwapWidow swap && swap.seat() != Seating.YOU && swap.give() != null) {
			audio.play(Audio.Effect.PAPER);
		} else if (last instanceof Move.Choose choice) {
			audio.play(Audio.Effect.PLAY_CARD, choice.seat() == Seating.YOU ? 0.8f : 0.4f);
		}
	}

	@Override
	public void handEnded(Match m) {
		boolean made = m.madeBid(Seating.YOU);
		if (made) {
			payOff(Payoff.of(m));
		} else {
			audio.play(Audio.Effect.LOSE);
		}
		if (m.rules().momentum && made) {
			audio.play(Audio.Effect.CRACKLE);
			if (m.onMomentum(Seating.YOU)) {
				audio.buzz(Audio.Buzz.THUD);
			}
		}
	}

	private void payOff(Payoff payoff) {
		coinsDue = payoff.coins();
		nextCoin = now;
		if (payoff.everyTrick()) {
			audio.play(Audio.Effect.MEDAL);
		}
	}

	private void payCoins() {
		if (coinsDue > 0 && now >= nextCoin) {
			audio.play(Audio.Effect.COIN);
			coinsDue--;
			nextCoin = now + COIN_EVERY;
		}
	}

	private void resultsSounds(TableFlow flow) {
		if (flow.state() != TableState.RESULTS) {
			resultsWas = 0;
			return;
		}
		float t = flow.stateTime(), home = PointsFlight.landsAt(Seating.YOU), crowned = LeaderCrown.FLY.end();
		if (resultsWas < home && t >= home && flow.match().lastHandPoints(Seating.YOU) != 0) {
			audio.play(Audio.Effect.COIN);
		}
		if (resultsWas < crowned && t >= crowned && LeaderCrown.moves(flow.match())) {
			audio.play(Audio.Effect.COIN, CROWN_COIN);
		}
		resultsWas = t;
	}

	void update(TableFlow flow, float time) {
		now = time;
		if (landsAt >= 0 && now >= landsAt) {
			landsAt = -1;
			land();
		}
		boolean yourTurn = flow.yourTurnToBid() || flow.yourTurnToPlay() || flow.yourTurnToPick() || flow.yourTurnToSwap();
		if (yourTurn && !wasYourTurn) {
			audio.play(Audio.Effect.KNOCK);
		}
		wasYourTurn = yourTurn;
		boolean sweeping = flow.state() == TableState.TRICK && flow.stateTime() >= TrickView.TRICK_PAUSE - TrickView.COLLECT_TIME;
		if (sweeping && !wasSweeping) {
			audio.play(Audio.Effect.SWEEP);
		}
		wasSweeping = sweeping;
		payCoins();
		countTicks(flow);
		resultsSounds(flow);
		halfwaySounds(flow);
		drawSounds(flow);
		boolean tense = flow.lastTrickDecidesYourBid();
		if (tense != wasTense) {
			audio.duck(tense);
		}
		wasTense = tense;
	}

	private void drawSounds(TableFlow flow) {
		DealerPick pick = flow.pick();
		if (flow.state() != TableState.PICK_DEALER || pick.coin()) {
			pickWas = -1;
			return;
		}
		float t = flow.stateTime();
		for (int seat = 0; seat < flow.match().players(); seat++) {
			if (drawReaches(pick.dealtFrom(seat) + DealerPick.FLIGHT, t)) {
				audio.play(Audio.Effect.PLAY_CARD, 0.4f);
			}
			if (drawReaches(pick.turnedFrom(seat), t)) {
				audio.play(Audio.Effect.PLAY_CARD, 0.8f);
			}
		}
		if (drawReaches(pick.landedAt(), t)) {
			audio.play(Audio.Effect.MEDAL);
		}
		if (drawReaches(pick.landedAt() + DealerPick.CHIP_FLIGHT, t)) {
			audio.play(Audio.Effect.COIN);
		}
		pickWas = t;
	}

	private boolean drawReaches(float at, float t) {
		return pickWas < at && t >= at;
	}

	private void halfwaySounds(TableFlow flow) {
		if (flow.state() != TableState.HALFWAY) {
			halfwayWas = -1;
			return;
		}
		float t = flow.stateTime();
		if (halfwayWas < 0) {
			audio.play(Audio.Effect.BELL);
		}
		for (int i = 0; i < HalfwaySlate.rows(flow.match()); i++) {
			float at = HalfwaySlate.ROWS_FROM + i * HalfwaySlate.ROW_EVERY;
			if (halfwayWas < at && t >= at) {
				audio.play(Audio.Effect.CHALK);
			}
		}
		halfwayWas = t;
	}

	private void countTicks(TableFlow flow) {
		if (flow.state() != TableState.RESULTS) {
			nextTick = ScoreCard.COUNT_FROM;
			return;
		}
		float t = flow.stateTime(), p = (t - ScoreCard.COUNT_FROM) / ScoreCard.COUNT_LEN;
		if (p >= 0 && p < 1 && t >= nextTick) {
			audio.play(Audio.Effect.TICK);
			nextTick = t + TICK_SLOW + (TICK_FAST - TICK_SLOW) * p;
		}
	}

	void stop() {
		if (wasTense) {
			audio.duck(false);
			wasTense = false;
		}
	}

	private void land() {
		audio.play(Audio.Effect.PLAY_CARD, landingIsYours ? 1f : 0.7f);
		if (landingCuts) {
			audio.play(Audio.Effect.WHUMP);
		} else if (landingIsYours) {
			audio.play(Audio.Effect.THUMP);
		}
		if (landingIsYours) {
			audio.buzz(Audio.Buzz.TAP);
		}
	}
}
