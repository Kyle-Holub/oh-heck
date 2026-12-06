package ohheck.screens;

import com.badlogic.gdx.graphics.Color;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.fx.Corridor;
import ohheck.ui.Painter;

/*
 * The walk down the corridor to a duel: it fades in from the door's flash, walks the Corridor to the champion's door,
 * and ends in a flash of the champion's light.
 */
final class CorridorWalk {

	static final float LENGTH = 2.4f;
	private static final Tween WALK = Tween.over(LENGTH - 0.1f, Ease.SMOOTH).after(0.1f), FADE_IN = Tween.over(0.5f, Ease.OUT),
			FLASH = Tween.over(0.3f, Ease.IN).after(LENGTH - 0.3f);

	private final Corridor corridor;
	private final Color light = new Color(), tint = new Color();
	private float walkFor = -1;

	CorridorWalk(Corridor corridor) {
		this.corridor = corridor;
	}

	void start(Chapter c) {
		walkFor = 0;
		Color.rgb888ToColor(light, Cosmetic.of(c).sparkle);
		corridor.enter(c.number() <= 2, light);
		corridor.walk(0);
	}

	boolean walking() {
		return walkFor >= 0;
	}

	void stop() {
		walkFor = -1;
	}

	boolean update(float dt) {
		walkFor += dt;
		corridor.update(dt);
		corridor.walk(WALK.progress(walkFor));
		return walkFor >= LENGTH;
	}

	void draw(Painter paint, float w, float h) {
		corridor.draw(paint.batch, w, h);
		float in = 1 - FADE_IN.progress(walkFor);
		paint.flash(w, h, in * in);
		float out = FLASH.progress(walkFor);
		if (out > 0) {
			paint.rect(0, 0, w, h, tint.set(light).lerp(Color.WHITE, out * out * 0.5f), out);
		}
	}
}
