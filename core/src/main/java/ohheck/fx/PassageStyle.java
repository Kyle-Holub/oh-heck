package ohheck.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ohheck.campaign.Chapter;

/*
 * How each chapter's corridor is built: how high its walls stand, how tall the champion's door is, the line of the
 * ceiling across from wall to wall (flat, a round vault or a pointed one), and the colour and reach of its lanterns' light.
 */
enum PassageStyle {
	ROUGH(3.35f, 2.75f, 1, 0, new Color(1f, 0.73f, 0.48f, 1f), 8.5f), PANELLED(3.7f, 2.75f, 1, 0, new Color(1f, 0.87f, 0.72f, 1f), 9),
	VAULTED(2.2f, 2.75f, 10, 1, new Color(1f, 0.79f, 0.58f, 1f), 9.5f), CASTLE(3, 2.86f, 12, 2, new Color(0.84f, 0.68f, 0.5f, 1f), 11.5f);

	final float walls, doorHigh, reach;
	final Color flame;
	final Vector2[] ceiling;

	PassageStyle(float walls, float doorHigh, int facets, int widthsToRadius, Color flame, float reach) {
		this.walls = walls;
		this.doorHigh = doorHigh;
		this.flame = flame;
		this.reach = reach;
		ceiling = new Vector2[facets + 1];
		for (int i = 0; i <= facets; i++) {
			ceiling[i] = spot((float) i / facets, widthsToRadius).add(0, walls);
		}
	}

	private static Vector2 spot(float t, int widthsToRadius) {
		float half = PassageMesh.HALF_W;
		if (widthsToRadius == 0) {
			return new Vector2(half * (2 * t - 1), 0);
		}
		if (widthsToRadius == 1) {
			return new Vector2(-half * MathUtils.cos(t * MathUtils.PI), half * MathUtils.sin(t * MathUtils.PI));
		}
		float side = t < 0.5f ? -1 : 1, turn = 60 * (1 - Math.abs(2 * t - 1));
		return new Vector2(side * (2 * half * MathUtils.cosDeg(turn) - half), 2 * half * MathUtils.sinDeg(turn));
	}

	static PassageStyle of(Chapter c) {
		return values()[c.ordinal()];
	}

	float top() {
		return ceiling[ceiling.length / 2].y;
	}

	boolean wooden() {
		return this == ROUGH || this == PANELLED;
	}
}
