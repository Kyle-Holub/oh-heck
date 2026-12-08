package ohheck.table;

import java.util.Random;

import com.badlogic.gdx.graphics.Color;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.PracticeCoach.Moment;
import ohheck.campaign.PracticeCoach.Tip;
import ohheck.campaign.PracticeCoach;
import ohheck.campaign.PracticeRound;
import ohheck.fx.FallingCards;
import ohheck.rules.Match;
import ohheck.rules.Move;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The practice round at the table: reads which moment the table is at, asks the coach for a tip, and holds
 * the table still while a tip is up, until it is tapped away. A first practice round ends with a finale: the
 * table darkens and the eye dives through sparkles and mist, as the title's Play does, into a flash of light.
 */
final class PracticeGuide {

	private final PracticeCoach coach = new PracticeCoach();
	private Tip tip;
	private static final float FINALE_LENGTH = 1.3f, DEPTH = 2500f;
	private static final Tween DARKEN = Tween.over(0.35f, Ease.SMOOTH), FLY = Tween.over(FINALE_LENGTH, Ease.IN),
			FLASH = Tween.over(0.25f, Ease.IN).after(FINALE_LENGTH - 0.25f);
	private final FallingCards haze;
	private float finaleAt = -1, finaleFor;
	private boolean finaleDone;

	PracticeGuide(Assets assets, Random rng) {
		haze = new FallingCards(assets, rng, true);
		haze.setFalling(false);
	}

	void startFinale(float now) {
		if (finaleAt < 0) {
			finaleAt = now;
			finaleFor = 0;
			haze.fly(0, 0);
		}
	}

	boolean finishing() {
		return finaleAt >= 0;
	}

	void stepFinale(float dt, float w, float h) {
		finaleFor += dt;
		float camera = FLY.progress(finaleFor) * DEPTH;
		haze.fly(camera, camera - FLY.progress(finaleFor - FallingCards.STREAK_STEP) * DEPTH);
		haze.update(dt, w, h);
	}

	boolean finaleEnds() {
		if (finaleDone || finaleFor < FINALE_LENGTH) {
			return false;
		}
		finaleDone = true;
		return true;
	}

	void drawFinale(Painter paint, float w, float h) {
		paint.shade(w, h, Color.BLACK, DARKEN.progress(finaleFor));
		haze.drawMist(paint.batch, w / 2, h / 2);
		haze.draw(paint.batch, w / 2, h / 2);
		float fly = FLY.progress(finaleFor), light = FLASH.progress(finaleFor), size = w * (0.2f + fly * 1.3f);
		paint.glow(w / 2 - size / 2, h / 2 - size * 0.35f, size, size * 0.7f, paint.faded(Palette.LAMP, 0.5f * fly * (1 - light)));
		paint.flash(w, h, light);
	}

	boolean update(TableScene s) {
		if (tip == null && s.reviewing() == OverlayTargets.REVIEW_CLOSED) {
			for (Moment moment : Moment.values()) {
				if (at(moment, s)) {
					tip = coach.next(moment, s.match());
					if (tip != null) {
						break;
					}
				}
			}
		}
		return tip != null;
	}

	Tip tip() {
		return tip;
	}

	void dismiss() {
		if (tip != null) {
			coach.done(tip);
			tip = null;
		}
	}

	boolean allows(Match m, Move move) {
		return PracticeRound.allowed(m, move);
	}

	private static boolean at(Moment moment, TableScene s) {
		TableFlow f = s.flow();
		Match m = s.match();
		TableState state = f.state();
		switch (moment) {
		case SAT_DOWN:
			return state == TableState.PICK_DEALER;
		case DEALER_PICKED:
			return state == TableState.PICK_DEALER && DealerPick.settled(f.stateTime())
					|| m.handIndex() == 0 && (state == TableState.SHUFFLE || state == TableState.DEAL);
		case HAND_DEALT:
			return state == TableState.TURN && f.trumpFaceUp();
		case YOUR_BID:
			return f.yourTurnToBid() && f.handSorted();
		case BIDS_IN:
			return state == TableState.TURN && m.phase() == Match.Phase.PLAYING && m.currentTrick().isEmpty()
					&& m.lastTrick().isEmpty();
		case YOUR_PLAY:
			return f.yourTurnToPlay();
		case HAND_SCORED:
			return state == TableState.RESULTS && f.stateTime() >= ScoreCard.LENGTH;
		case FINISHED:
			return state == TableState.GAME_OVER && s.resultsShown();
		default:
			return false;
		}
	}
}
