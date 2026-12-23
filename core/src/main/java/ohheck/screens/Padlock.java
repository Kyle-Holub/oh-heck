package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.platform.Audio;
import ohheck.ui.Painter;

/* The padlock on a locked seal or door, which rattles when it's tapped. */
final class Padlock {

	static final Tween JIGGLE = Tween.over(0.45f, Ease.LINEAR);
	private static final float TURNS = 7, DEGREES = 14, SHIFT = 5;

	private Padlock() {
	}

	static void rattle(Audio audio) {
		audio.play(Audio.Effect.TANKARD);
		audio.buzz(Audio.Buzz.DOUBLE);
	}

	static void draw(Painter paint, Rectangle area, float alpha, float jiggled) {
		SpriteBatch batch = paint.batch;
		float swing = MathUtils.sin(jiggled * TURNS * MathUtils.PI2) * (1 - jiggled);
		batch.setColor(1, 1, 1, alpha);
		paint.hanging(paint.assets.padlock, paint.box(area.x + swing * SHIFT, area.y, area.width, area.height), swing * DEGREES);
		batch.setColor(Color.WHITE);
	}
}
