package ohheck.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;

import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;

/*
 * The table of the game in progress, loaded from the save and drawn once, both sharp and out of focus. It is drawn as
 * a backdrop, dimmed and blurred, and comes up sharp and bright as it is brought into focus.
 */
final class BlurredTable implements Disposable {

	private static final float DIM = 0.6f;
	private static final int DOWNSCALE = 4, BLUR_PASSES = 2;

	private final GameHost game;
	private final SpriteBatch batch;
	private FrameBuffer sharp, blurred, spare;
	private boolean captured;

	BlurredTable(GameHost game, SpriteBatch batch) {
		this.game = game;
		this.batch = batch;
	}

	void forget() {
		captured = false;
	}

	void capture() {
		if (captured) {
			return;
		}
		BaseScreen table = game.tableInProgress();
		int bw = Gdx.graphics.getBackBufferWidth(), bh = Gdx.graphics.getBackBufferHeight();
		if (table == null || bw <= 0 || bh <= 0) {
			return;
		}
		allocate(bw, bh);
		table.resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		game.drawOffscreen(table, sharp);
		game.post().blur(sharp.getColorBufferTexture(), blurred, spare, BLUR_PASSES);
		captured = true;
	}

	private void allocate(int bw, int bh) {
		if (sharp != null && sharp.getWidth() == bw && sharp.getHeight() == bh) {
			return;
		}
		dispose();
		sharp = buffer(bw, bh);
		blurred = buffer(Math.max(1, bw / DOWNSCALE), Math.max(1, bh / DOWNSCALE));
		spare = buffer(blurred.getWidth(), blurred.getHeight());
	}

	private static FrameBuffer buffer(int bw, int bh) {
		FrameBuffer f = new FrameBuffer(Pixmap.Format.RGBA8888, bw, bh, false);
		f.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		return f;
	}

	void draw(float in, float focus, float w, float h) {
		if (!captured) {
			return;
		}
		float light = MathUtils.lerp(DIM, 1, focus);
		batch.setColor(light, light, light, in);
		whole(blurred.getColorBufferTexture(), w, h);
		if (focus > 0) {
			batch.setColor(light, light, light, focus);
			whole(sharp.getColorBufferTexture(), w, h);
		}
		batch.setColor(Color.WHITE);
	}

	private void whole(Texture t, float w, float h) {
		batch.draw(t, 0, 0, w, h, 0, 0, t.getWidth(), t.getHeight(), false, true);
	}

	@Override
	public void dispose() {
		for (FrameBuffer f : new FrameBuffer[] { sharp, blurred, spare }) {
			if (f != null) {
				f.dispose();
			}
		}
		sharp = blurred = spare = null;
		captured = false;
	}
}
