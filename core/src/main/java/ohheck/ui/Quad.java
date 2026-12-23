package ohheck.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/* A picture drawn between any four corners, given one at a time in order round it. Drawing it starts it afresh. */
public final class Quad {

	private static final int CORNERS = 4, NUMBERS_PER_CORNER = 5;

	private final float[] vertices = new float[CORNERS * NUMBERS_PER_CORNER];
	private int next;

	public Quad corner(float x, float y, float colour, float u, float v) {
		vertices[next++] = x;
		vertices[next++] = y;
		vertices[next++] = colour;
		vertices[next++] = u;
		vertices[next++] = v;
		return this;
	}

	public void draw(SpriteBatch batch, Texture texture) {
		batch.draw(texture, vertices, 0, vertices.length);
		next = 0;
	}
}
