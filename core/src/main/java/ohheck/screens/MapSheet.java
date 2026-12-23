package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import ohheck.ui.Quad;

/* A map lying flat or tilted, seen through the eye: set where it lies, how it tilts and how it is lit, then draw it. */
final class MapSheet {

	static final float FOCAL = 700f;
	private static final int STRIPS = 16;

	private final SpriteBatch batch;
	private final Quad quad = new Quad();
	private final Color tint = new Color();
	private float mapX, mapY, tiltCos, tiltSin, mapDistance, mapColour;

	MapSheet(SpriteBatch batch) {
		this.batch = batch;
	}

	MapSheet at(float midX, float midY) {
		mapX = midX;
		mapY = midY;
		return this;
	}

	MapSheet tilted(float tilt, float distance) {
		tiltCos = MathUtils.cosDeg(tilt);
		tiltSin = MathUtils.sinDeg(tilt);
		mapDistance = distance;
		return this;
	}

	MapSheet lit(float light) {
		mapColour = tint.set(light, light, light, 1).toFloatBits();
		return this;
	}

	void draw(Texture map, float w, float h) {
		for (int k = 0; k < STRIPS; k++) {
			float y0 = -h / 2 + h * k / STRIPS, y1 = -h / 2 + h * (k + 1) / STRIPS;
			corner(-w / 2, y0, 0, 1 - (float) k / STRIPS);
			corner(w / 2, y0, 1, 1 - (float) k / STRIPS);
			corner(w / 2, y1, 1, 1 - (float) (k + 1) / STRIPS);
			corner(-w / 2, y1, 0, 1 - (float) (k + 1) / STRIPS);
			quad.draw(batch, map);
		}
	}

	private void corner(float x, float y, float u, float v) {
		float z = mapDistance + y * tiltSin;
		quad.corner(mapX + FOCAL * x / z, mapY + FOCAL * y * tiltCos / z, mapColour, u, v);
	}
}
