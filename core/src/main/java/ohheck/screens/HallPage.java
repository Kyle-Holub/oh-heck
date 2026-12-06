package ohheck.screens;

import com.badlogic.gdx.math.Rectangle;

/*
 * One tab of the Hall of Fame. A page may put a row of choices along the top of its panel (choices, giving the room it
 * took); below that its rows scroll, drawn from the top of the panel's scrolling part. A page may also draw the
 * screen's backdrop itself (drawBackdrop, true when it did) and go without the panel's frame (framed).
 */
interface HallPage {

	String name();

	String tag();

	default void show() {
	}

	default void update(float dt) {
	}

	default boolean drawBackdrop(float w, float h) {
		return false;
	}

	default boolean framed() {
		return true;
	}

	default float choices(Rectangle page) {
		return 0;
	}

	float height(Rectangle page);

	void draw(Rectangle page, float top, float time);

	default boolean tap(float x, float y) {
		return false;
	}
}
