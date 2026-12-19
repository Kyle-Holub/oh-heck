package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.ui.Painter;
import ohheck.ui.Sigil;

/*
 * The way from a campaign table's game over back into its chapter: the tavern's sigil sits at the top of the screen
 * above the game-over panel; on Continue everything else fades to black as the sigil moves to the centre, where the
 * chapter's whirl takes it over.
 */
final class SigilExit {

	static final float LENGTH = 0.9f;
	private static final Tween DARKEN = Tween.over(0.5f, Ease.SMOOTH), TO_CENTRE = Tween.over(0.7f, Ease.SMOOTH).after(0.2f);
	private static final float TOP_SIZE = 48, TOP_DROP = 30;

	private final Painter paint;
	private float exitFor = -1;

	SigilExit(Painter paint) {
		this.paint = paint;
	}

	void start() {
		exitFor = 0;
	}

	boolean running() {
		return exitFor >= 0;
	}

	boolean update(float dt) {
		float was = exitFor;
		exitFor += dt;
		return was < LENGTH && exitFor >= LENGTH;
	}

	void draw(Texture emblem, float w, float h) {
		float dark = running() ? DARKEN.progress(exitFor) : 0, move = running() ? TO_CENTRE.progress(exitFor) : 0;
		if (dark > 0) {
			paint.shade(w, h, Color.BLACK, dark);
		}
		float y = MathUtils.lerp(h - TOP_DROP, h / 2, move), size = MathUtils.lerp(TOP_SIZE, Sigil.SIZE, move);
		Sigil.draw(paint, emblem, w / 2, y, size);
	}
}
