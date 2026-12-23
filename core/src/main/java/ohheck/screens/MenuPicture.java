package ohheck.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;

import ohheck.ui.Palette;
import ohheck.ui.Quad;

/*
 * The menu drawn once and held as one picture, so that it can be tipped away: it turns about its middle as it rises out
 * of view, its top swinging towards the eye as the map's does when it comes in.
 */
final class MenuPicture implements Disposable {

	private static final float FOCAL = 700f;
	private static final int STRIPS = 96;
	private static final float WHITE = Color.WHITE.toFloatBits();

	private final SpriteBatch batch;
	private final Quad quad = new Quad();
	private float tiltCos, tiltSin, middleX, middleY;
	private FrameBuffer snapshot;
	private boolean snapped;

	MenuPicture(SpriteBatch batch) {
		this.batch = batch;
	}

	void forget() {
		snapped = false;
	}

	boolean taken() {
		return snapped;
	}

	void take(Viewport viewport, Runnable menu) {
		int sw = Gdx.graphics.getBackBufferWidth(), sh = Gdx.graphics.getBackBufferHeight();
		if (snapshot == null || snapshot.getWidth() != sw || snapshot.getHeight() != sh) {
			dispose();
			snapshot = new FrameBuffer(Pixmap.Format.RGBA8888, sw, sh, false);
			snapshot.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		}
		snapshot.begin();
		ScreenUtils.clear(Palette.BG);
		batch.setProjectionMatrix(viewport.getCamera().combined);
		batch.begin();
		menu.run();
		batch.end();
		snapshot.end();
		snapped = true;
	}

	void draw(float tilt, float lift, float w, float h) {
		Texture t = snapshot.getColorBufferTexture();
		tiltCos = MathUtils.cosDeg(tilt);
		tiltSin = MathUtils.sinDeg(tilt);
		middleX = w / 2;
		middleY = h / 2 + lift;
		for (int k = 0; k < STRIPS; k++) {
			float y0 = -h / 2 + h * k / STRIPS, y1 = -h / 2 + h * (k + 1) / STRIPS, v0 = (float) k / STRIPS, v1 = (float) (k + 1) / STRIPS;
			corner(-w / 2, y0, 0, v0);
			corner(w / 2, y0, 1, v0);
			corner(w / 2, y1, 1, v1);
			corner(-w / 2, y1, 0, v1);
			quad.draw(batch, t);
		}
	}

	private void corner(float x, float y, float u, float v) {
		float z = FOCAL - y * tiltSin;
		quad.corner(middleX + FOCAL * x / z, middleY + FOCAL * y * tiltCos / z, WHITE, u, v);
	}

	float bottom(float tilt, float lift, float h) {
		return h / 2 + lift - FOCAL * (h / 2) * MathUtils.cosDeg(tilt) / (FOCAL + h / 2 * MathUtils.sinDeg(tilt));
	}

	@Override
	public void dispose() {
		if (snapshot != null) {
			snapshot.dispose();
		}
	}
}
