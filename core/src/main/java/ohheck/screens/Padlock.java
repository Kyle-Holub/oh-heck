package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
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
		Texture lock = paint.assets.padlock;
		float swing = MathUtils.sin(jiggled * TURNS * MathUtils.PI2) * (1 - jiggled);
		batch.setColor(1, 1, 1, alpha);
		batch.draw(lock, area.x + swing * SHIFT, area.y, area.width / 2, area.height, area.width, area.height, 1, 1, swing * DEGREES, 0, 0,
				lock.getWidth(), lock.getHeight(), false, false);
		batch.setColor(Color.WHITE);
	}
}
