package ohheck.screens;

import com.badlogic.gdx.graphics.Color;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.fx.Corridor;
import ohheck.fx.TavernPassage;
import ohheck.platform.Audio;
import ohheck.ui.Painter;

/*
 * The walk down the corridor to a duel, chapter 1's through its own TavernPassage and the others' through the Corridor: it fades in from the door's flash, walks the Corridor to the champion's door,
 * and ends in a flash of the champion's light.
 */
final class CorridorWalk {

	private static final float LENGTH = 2.4f, DRUM_AFTER_DOOR = 0.3f;
	private static final float[] STEPS_HEARD = { 0.2f, 2.9f };
	private static final Tween WALK = Tween.over(LENGTH - 0.1f, Ease.SMOOTH).after(0.1f), FADE_IN = Tween.over(0.5f, Ease.OUT),
			FLASH = Tween.over(0.3f, Ease.IN);

	private final Corridor corridor;
	private final TavernPassage passage;
	private final Audio audio;
	private final Color light = new Color(), tint = new Color();
	private float walkFor = -1;
	private boolean inTavern;

	CorridorWalk(Corridor corridor, TavernPassage passage, Audio audio) {
		this.corridor = corridor;
		this.passage = passage;
		this.audio = audio;
	}

	void start(Chapter c) {
		walkFor = 0;
		Color.rgb888ToColor(light, Cosmetic.of(c).sparkle);
		light.a = 1;
		inTavern = c.showdownApart() && passage.ready();
		if (inTavern) {
			passage.enter(light);
			return;
		}
		audio.play(Audio.Effect.FOOTSTEPS);
		corridor.enter(!c.upscale(), light);
		corridor.walk(0);
	}

	private float length() {
		return inTavern ? TavernPassage.LENGTH : LENGTH;
	}

	void dispose() {
		passage.dispose();
	}

	boolean walking() {
		return walkFor >= 0;
	}

	void stop() {
		walkFor = -1;
	}

	boolean update(float dt) {
		float before = walkFor;
		walkFor += dt;
		if (inTavern) {
			passage.walk(walkFor);
			passage.update(dt);
			hear(before);
		} else {
			corridor.update(dt);
			corridor.walk(WALK.progress(walkFor));
		}
		return walkFor >= length();
	}

	private void hear(float before) {
		for (float moment : STEPS_HEARD) {
			hearAt(moment, before, Audio.Effect.FOOTSTEPS);
		}
		hearAt(TavernPassage.DOOR_OPENS, before, Audio.Effect.DOOR);
		hearAt(TavernPassage.DOOR_OPENS + DRUM_AFTER_DOOR, before, Audio.Effect.DRUM);
	}

	private void hearAt(float moment, float before, Audio.Effect sound) {
		if (before < moment && walkFor >= moment) {
			audio.play(sound);
		}
	}

	void draw(Painter paint, float w, float h) {
		if (inTavern) {
			passage.draw(w, h);
		} else {
			corridor.draw(w, h);
		}
		float in = 1 - FADE_IN.progress(walkFor);
		paint.flash(w, h, in * in);
		float out = FLASH.progress(walkFor - length() + FLASH.end());
		if (out > 0) {
			paint.shade(w, h, tint.set(light).lerp(Color.WHITE, out * out * 0.5f), out);
		}
	}
}
