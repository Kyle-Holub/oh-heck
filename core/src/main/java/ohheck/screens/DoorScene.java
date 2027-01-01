package ohheck.screens;

import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;

/* How a champion's doorway looks, as far along as its ShowdownDoor has got: a room with a barred door, or the castle's portal in chains. */
interface DoorScene {

	void show(Chapter c);

	void draw(ShowdownDoor door, float top, float w, float time);

	Rectangle at();
}
