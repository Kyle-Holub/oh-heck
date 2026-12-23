package ohheck.lwjgl3;

/* What drives a recorded game: told each frame's state, it does what comes next, until it is over. */
interface Run {

	void onFrame(String state);

	boolean over();
}
