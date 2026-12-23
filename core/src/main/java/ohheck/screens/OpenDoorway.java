package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.fx.FallingCards;
import ohheck.ui.Painter;

/* A door swung apart on a dark doorway of mist and sparkles, and the camera panning to it and diving through. */
final class OpenDoorway {

	static final float DOOR_LENGTH = 1.0f;
	static final Tween DIVE = Tween.over(0.6f, Ease.IN).after(DOOR_LENGTH - 0.6f), DOOR_FLASH = Tween.over(0.2f, Ease.IN).after(DOOR_LENGTH - 0.2f);
	private static final float DIVE_SCALE = 9f, DIVE_AT = 0.45f, DOOR_SWING = 80f, LEAF_SHADE = 0.45f, FACE_FADES = 3;
	private static final Tween DOORS = Tween.over(0.5f, Ease.SMOOTH), PAN = Tween.over(0.7f, Ease.SMOOTH).after(0.2f);
	private static final float DOORWAY_DEPTH = 2000f, DOORWAY_FILL = 0.9f, DOORWAY_INSET = 12, DOORWAY_ARCH = 55, DOORWAY_SOFT = 46;
	private static final Color DOORWAY_DARK = new Color(0.05f, 0.04f, 0.04f, 1f);

	private final Painter paint;
	private final SpriteBatch batch;
	private final FallingCards doorway;
	private final Rectangle opening = new Rectangle();
	private final Matrix4 zoom = new Matrix4(), doorwayFit = new Matrix4();
	private final Vector2 zoomSpot = new Vector2(), screenCentre = new Vector2();
	private int door = -1;
	private float doorFor;

	OpenDoorway(Painter paint, FallingCards doorway) {
		this.paint = paint;
		this.batch = paint.batch;
		this.doorway = doorway;
	}

	void open(int step) {
		door = step;
		doorFor = 0;
		doorway.fly(0, 0);
	}

	void close() {
		door = -1;
	}

	int door() {
		return door;
	}

	float doorFor() {
		return doorFor;
	}

	float faceShown() {
		return Math.max(0, 1 - FACE_FADES * DOORS.progress(doorFor));
	}

	int update(float dt, float w) {
		if (door < 0) {
			return -1;
		}
		doorFor += dt;
		float depth = DIVE.progress(doorFor) * DOORWAY_DEPTH;
		doorway.fly(depth, depth - DIVE.progress(doorFor - FallingCards.STREAK_STEP) * DOORWAY_DEPTH);
		doorway.update(dt, w, w * StageHall.PLAQUE_H / StageHall.PLAQUE_W);
		if (doorFor < DOOR_LENGTH) {
			return -1;
		}
		int through = door;
		door = -1;
		return through;
	}

	void zoomTo(Rectangle arch, float w, float h) {
		float pan = PAN.progress(doorFor), scale = 1 + (DIVE_SCALE - 1) * DIVE.progress(doorFor);
		zoomSpot.set(arch.x + arch.width / 2, arch.y + arch.height * DIVE_AT);
		screenCentre.set(w / 2, h / 2);
		batch.setTransformMatrix(Painter.lookInto(zoom, zoomSpot, screenCentre, pan, scale));
	}

	void drawOpeningDoors(Texture leaves, float x, float y, float alpha, float w) {
		float open = DOORS.progress(doorFor), leaf = StageHall.PLAQUE_W / 2 * MathUtils.cosDeg(open * DOOR_SWING);
		int tw = leaves.getWidth(), th = leaves.getHeight();
		batch.setColor(DOORWAY_DARK.r, DOORWAY_DARK.g, DOORWAY_DARK.b, alpha);
		batch.draw(leaves, x, y, StageHall.PLAQUE_W, StageHall.PLAQUE_H);
		float fit = StageHall.PLAQUE_W * DOORWAY_FILL / w;
		boolean clipped = paint.clipTo(opening.set(x + DOORWAY_INSET, y + DOORWAY_INSET, StageHall.PLAQUE_W - 2 * DOORWAY_INSET,
				StageHall.PLAQUE_H - DOORWAY_INSET - DOORWAY_ARCH));
		doorwayFit.set(batch.getTransformMatrix()).translate(x + StageHall.PLAQUE_W / 2, y + StageHall.PLAQUE_H / 2, 0).scale(fit, fit, 1);
		batch.setTransformMatrix(doorwayFit);
		doorway.drawMist(batch, 0, 0);
		doorway.draw(batch, 0, 0);
		batch.setTransformMatrix(zoom);
		softenEdges(opening, alpha);
		if (clipped) {
			paint.unclip();
		}
		float shade = 1 - LEAF_SHADE * open;
		batch.setColor(shade, shade, shade, alpha);
		batch.draw(leaves, x, y, leaf, StageHall.PLAQUE_H, 0, 0, tw / 2, th, false, false);
		batch.draw(leaves, x + StageHall.PLAQUE_W - leaf, y, leaf, StageHall.PLAQUE_H, tw / 2, 0, tw / 2, th, false, false);
		batch.setColor(Color.WHITE);
	}

	private void softenEdges(Rectangle r, float alpha) {
		paint.tint(DOORWAY_DARK, alpha);
		batch.draw(paint.assets.fadeDown, r.x, r.y + r.height - DOORWAY_SOFT, r.width, DOORWAY_SOFT);
		paint.turnedAbout(paint.assets.fadeDown, paint.box(r.x + DOORWAY_SOFT, r.y, r.height, DOORWAY_SOFT), 0, 0, 90);
		paint.turnedAbout(paint.assets.fadeDown, paint.box(r.x + r.width - DOORWAY_SOFT, r.y + r.height, r.height, DOORWAY_SOFT), 0, 0, -90);
		batch.setColor(Color.WHITE);
	}
}
