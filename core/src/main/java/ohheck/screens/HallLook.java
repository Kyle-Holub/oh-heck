package ohheck.screens;

import com.badlogic.gdx.graphics.Color;

import ohheck.campaign.Chapter;

/*
 * How each chapter's hall differs besides its pictures (HallArt): how dark it lies, whether its bars and notes hang
 * crooked, and what its chains and brackets are made of.
 */
enum HallLook {
	RUNDOWN(0.56f, true, new Color(0.54f, 0.525f, 0.49f, 1f), new Color(0.114f, 0.1f, 0.08f, 1f)),
	POLISHED(0.5f, false, new Color(0.78f, 0.6f, 0.28f, 1f), new Color(0.55f, 0.4f, 0.16f, 1f)),
	STONE(0.46f, false, new Color(0.42f, 0.42f, 0.46f, 1f), new Color(0.16f, 0.16f, 0.19f, 1f)),
	CASTLE(0.42f, false, new Color(0.9f, 0.71f, 0.35f, 1f), new Color(0.62f, 0.45f, 0.18f, 1f));

	final float shade;
	final boolean crooked;
	final Color chain, metal;

	HallLook(float shade, boolean crooked, Color chain, Color metal) {
		this.shade = shade;
		this.crooked = crooked;
		this.chain = chain;
		this.metal = metal;
	}

	static HallLook of(Chapter c) {
		return values()[c.ordinal()];
	}

	float lean(float degrees, boolean leftwards) {
		float leans = leftwards ? degrees : -degrees;
		return crooked ? leans : 0;
	}
}
