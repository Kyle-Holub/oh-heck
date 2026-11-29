package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;

/* The padlock on a locked seal or door, which rattles when it's tapped. */
final class Padlock {

	static final Tween JIGGLE = Tween.over(0.45f, Ease.LINEAR);
	private static final float TURNS = 7, DEGREES = 14, SHIFT = 5;

	private Padlock() {
	}

	static void draw(SpriteBatch batch, Texture lock, float cx, float cy, float size, float alpha, float jiggled) {
		float swing = MathUtils.sin(jiggled * TURNS * MathUtils.PI2) * (1 - jiggled);
		batch.setColor(1, 1, 1, alpha);
		batch.draw(lock, cx - size / 2 + swing * SHIFT, cy - size / 2, size / 2, size, size, size, 1, 1, swing * DEGREES, 0, 0,
				lock.getWidth(), lock.getHeight(), false, false);
		batch.setColor(Color.WHITE);
	}
}
