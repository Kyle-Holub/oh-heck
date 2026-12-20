package ohheck.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;

/*
 * A tavern's sigil: its emblem set in a brass medallion. SIZE is the size it is handed over at, from the table's
 * game over to the whirl into the chapter, so the two meet without a jump.
 */
public final class Sigil {

	public static final float SIZE = 104, EMBLEM = 0.45f;

	private Sigil() {
	}

	public static void draw(Painter paint, Texture emblem, float cx, float cy, float size) {
		float e = size * EMBLEM;
		paint.batch.draw(paint.assets.medallion, cx - size / 2, cy - size / 2, size, size);
		paint.batch.draw(emblem, cx - e / 2, cy - e / 2, e, e);
		paint.batch.setColor(Color.WHITE);
	}
}
