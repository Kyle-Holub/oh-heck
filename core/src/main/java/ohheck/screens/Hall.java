package ohheck.screens;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Door;

/*
 * The doors of a chapter, to be tapped and gone through: chapter 1's own tavern doors (TavernHall), or the arches the
 * other chapters share (StageHall). A door being opened is door(); update() returns it once you are through.
 */
interface Hall {

	void show(Chapter c, Campaign progress);

	void draw(Campaign progress, float top, float w, float h, float time);

	Door update(float dt, float w);

	void openDoor(Door d);

	Door door();

	float doorFor();

	Door doorAt(float x, float y);

	Rectangle arch(Door d);

	void jiggle(Door d);

	void unlock(Door d);

	boolean unlockSprings(Vector2 at);

	Stamp stamp();
}
