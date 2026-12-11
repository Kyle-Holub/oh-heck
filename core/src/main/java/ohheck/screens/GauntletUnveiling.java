package ohheck.screens;

import java.util.function.Consumer;

import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Chapter;

/*
 * The Gauntlet's entrance, played once on the map when the last chapter is cleared: the fourth tavern flares, the road
 * lays itself on past it with a spark at its tip as the view follows it to the right, the Gauntlet's medallion slams down
 * onto the second map and shakes the table, the four chapters' emblems fly in to it one by one, and its name comes up.
 * Once it has played, every part reads as finished.
 */
final class GauntletUnveiling {

	enum Moment {
		OPENS, ROAD, FOLLOW, EMBER, LANDS, EMBLEM, NAMED, DONE
	}

	private static final float WAIT = 0.9f, EMBER_EVERY = 0.06f, GATHER_AT = 3.2f, STAGGER = 0.18f, END = 5.2f, SHAKE_PX = 9,
			SHAKE_RATE = 55;
	private static final Tween FLARE = Tween.over(0.8f, Ease.OUT), ROAD = Tween.over(2.2f, Ease.SMOOTH).after(0.4f),
			FOLLOW = Tween.over(1.8f, Ease.SMOOTH).after(0.9f), LAND = Tween.over(0.35f, Ease.IN).after(2.7f),
			SHAKE = Tween.over(0.5f, Ease.OUT).after(LAND.end()), FLIGHT = Tween.over(0.6f, Ease.SMOOTH),
			TITLE = Tween.over(0.8f, Ease.SMOOTH).after(4.2f);

	private final float[] gathered = new float[Chapter.values().length];
	private float t = END, sinceEmber;

	void start() {
		t = -WAIT;
		sinceEmber = 0;
	}

	boolean running() {
		return t < END;
	}

	void finish() {
		t = END - 0.001f;
	}

	void update(float dt, Consumer<Moment> on) {
		if (!running()) {
			return;
		}
		float was = t;
		t += dt;
		announce(was, on);
		if (ROAD.active(t)) {
			sinceEmber += dt;
			if (sinceEmber >= EMBER_EVERY) {
				sinceEmber = 0;
				on.accept(Moment.EMBER);
			}
		}
	}

	private void announce(float was, Consumer<Moment> on) {
		at(was, 0, Moment.OPENS, on);
		at(was, ROAD.start(), Moment.ROAD, on);
		at(was, FOLLOW.start(), Moment.FOLLOW, on);
		at(was, LAND.end(), Moment.LANDS, on);
		for (int i = 0; i < gathered.length; i++) {
			at(was, GATHER_AT + i * STAGGER + FLIGHT.end(), Moment.EMBLEM, on);
		}
		at(was, TITLE.start(), Moment.NAMED, on);
		at(was, END, Moment.DONE, on);
	}

	private void at(float was, float when, Moment m, Consumer<Moment> on) {
		if (was < when && t >= when) {
			on.accept(m);
		}
	}

	float flare() {
		return MathUtils.sin(FLARE.progress(t) * MathUtils.PI);
	}

	float road() {
		return ROAD.progress(t);
	}

	float follow() {
		return FOLLOW.progress(t);
	}

	float landed() {
		return LAND.progress(t);
	}

	float named() {
		return TITLE.progress(t);
	}

	float shakeX() {
		return shake() * MathUtils.sin(t * SHAKE_RATE);
	}

	float shakeY() {
		return shake() * MathUtils.cos(t * SHAKE_RATE * 0.83f);
	}

	private float shake() {
		return SHAKE_PX * impact();
	}

	float impact() {
		return LAND.done(t) ? 1 - SHAKE.progress(t) : 0;
	}

	float[] gathered() {
		for (int i = 0; i < gathered.length; i++) {
			gathered[i] = FLIGHT.progress(t - GATHER_AT - i * STAGGER);
		}
		return gathered;
	}
}
