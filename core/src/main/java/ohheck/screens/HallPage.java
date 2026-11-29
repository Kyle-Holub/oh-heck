package ohheck.screens;

import com.badlogic.gdx.math.Rectangle;

/*
 * One tab of the Hall of Fame. A page may put a row of choices along the top of its panel (choices, giving the room it
 * took); below that its rows scroll, drawn from the top of the panel's scrolling part.
 */
interface HallPage {

	String name();

	String tag();

	default void show() {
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
