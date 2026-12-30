package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.ui.Painter;
import ohheck.ui.Quad;

/*
 * The dark over a room, worn thin wherever a light reaches. Drawn as a grid of patches shaded corner by corner, so a
 * light can flicker, grow or go out without a picture of its own.
 */
public final class Darkness {

	private static final int COLUMNS = 64, ROWS = 28, MOST_LIGHTS = 16;
	private static final float RED = 0.031f, GREEN = 0.016f, BLUE = 0.008f;
	private static final float NEAR = 0.25f, NEAR_LIGHT = 0.5f, FAR = 0.55f, FAR_LIGHT = 0.14f;

	private final Rectangle[] reach = new Rectangle[MOST_LIGHTS];
	private final float[] strength = new float[MOST_LIGHTS];
	private final float[][] shades = new float[ROWS + 1][COLUMNS + 1];
	private final Quad patch = new Quad();
	private final Vector2 scale = new Vector2();
	private int lights;
	private float depth;

	public Darkness() {
		for (int i = 0; i < reach.length; i++) {
			reach[i] = new Rectangle();
		}
	}

	public void fall(float howDark) {
		depth = howDark;
		lights = 0;
	}

	public void light(float x, float y, float w, float h, float bright) {
		if (bright > 0) {
			reach[lights].set(x, y, w / 2, h / 2);
			strength[lights++] = bright;
		}
	}

	public void draw(Painter paint, Rectangle area) {
		scale.set(area.width / COLUMNS, area.height / ROWS);
		for (int row = 0; row <= ROWS; row++) {
			for (int col = 0; col <= COLUMNS; col++) {
				shades[row][col] = Color.toFloatBits(RED, GREEN, BLUE, shadeAt(area.x + col * scale.x, area.y + row * scale.y));
			}
		}
		for (int row = 0; row < ROWS; row++) {
			for (int col = 0; col < COLUMNS; col++) {
				drawPatch(paint, area, row, col);
			}
		}
	}

	private void drawPatch(Painter paint, Rectangle area, int row, int col) {
		float x = area.x + col * scale.x, y = area.y + row * scale.y;
		patch.corner(x, y, shades[row][col], 0, 0).corner(x, y + scale.y, shades[row + 1][col], 0, 1)
				.corner(x + scale.x, y + scale.y, shades[row + 1][col + 1], 1, 1).corner(x + scale.x, y, shades[row][col + 1], 1, 0)
				.draw(paint.batch, paint.assets.white);
	}

	private float shadeAt(float x, float y) {
		float dark = depth;
		for (int i = 0; i < lights; i++) {
			float dx = (x - reach[i].x) / reach[i].width, dy = (y - reach[i].y) / reach[i].height, far2 = dx * dx + dy * dy;
			if (far2 < 1) {
				dark *= 1 - Math.min(1, strength[i] * brightness((float) Math.sqrt(far2)));
			}
		}
		return dark;
	}

	private static float brightness(float far) {
		if (far < NEAR) {
			return 1 - (1 - NEAR_LIGHT) * far / NEAR;
		}
		if (far < FAR) {
			return NEAR_LIGHT - (NEAR_LIGHT - FAR_LIGHT) * (far - NEAR) / (FAR - NEAR);
		}
		return FAR_LIGHT * (1 - far) / (1 - FAR);
	}
}
