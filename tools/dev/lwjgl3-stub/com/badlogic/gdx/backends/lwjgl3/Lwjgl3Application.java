package com.badlogic.gdx.backends.lwjgl3;

import com.badlogic.gdx.ApplicationListener;

/* What the screenshot run compiles against when the real backend can't be fetched (see tools/dev/env.sh). */
public class Lwjgl3Application {

	public Lwjgl3Application(ApplicationListener listener, Lwjgl3ApplicationConfiguration config) {
		throw new UnsupportedOperationException("This is only a stand-in for libGDX's desktop backend");
	}
}
