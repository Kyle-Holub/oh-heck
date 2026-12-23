package ohheck.ui;

import com.badlogic.gdx.math.MathUtils;

/* A strength that swells and fades for ever, such as a glow's: how far it swings either side of its middle, and how fast. */
public record Pulse(float middle, float swing, float rate) {

	public float at(float time) {
		return middle + swing * MathUtils.sin(time * rate);
	}

	public float at(float time, float offset) {
		return middle + swing * MathUtils.sin(time * rate + offset);
	}
}
