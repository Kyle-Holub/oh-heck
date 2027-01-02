package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Tween;
import ohheck.ui.Assets;
import ohheck.ui.Painter;

/*
 * A card's way from a loose spot, given as shares of the screen's size, to its place on the table, turning and growing as
 * it goes. Wound back, it leaves the table again.
 */
final class CardFlight {

	static final float SHAPE = Assets.CARD_H / (float) Assets.CARD_W;
	private static final float SHOWS_IN = 0.15f, LIFT = 6;

	private final Vector2 loose;
	private final float looseW, looseTilt;
	private final Tween way;
	private final Rectangle at = new Rectangle();
	private float tilt, alpha;

	CardFlight(Vector2 loose, float looseW, float looseTilt, Tween way) {
		this.loose = loose;
		this.looseW = looseW;
		this.looseTilt = looseTilt;
		this.way = way;
	}

	CardFlight towards(Rectangle place, float placeTilt, float time, Vector2 screen) {
		float p = way.progress(time), cw = MathUtils.lerp(looseW, place.width, p), ch = cw * SHAPE;
		float cx = MathUtils.lerp(loose.x * screen.x, Painter.midX(place), p), cy = MathUtils.lerp(loose.y * screen.y, Painter.midY(place), p);
		at.set(cx - cw / 2, cy - ch / 2, cw, ch);
		tilt = MathUtils.lerp(looseTilt, placeTilt, p);
		alpha = Math.min(1, time / SHOWS_IN);
		return this;
	}

	CardFlight shadow(Painter paint) {
		paint.art.sized(at.width, at.height).shadow(at.x, at.y, LIFT, alpha);
		return this;
	}

	void draw(Painter paint, TextureRegion card) {
		paint.batch.setColor(1, 1, 1, alpha);
		paint.batch.draw(card, at.x, at.y, at.width / 2, at.height / 2, at.width, at.height, 1, 1, tilt);
		paint.batch.setColor(Color.WHITE);
	}
}
