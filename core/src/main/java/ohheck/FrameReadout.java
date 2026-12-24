package ohheck;

import java.util.function.Supplier;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;

import ohheck.ui.Assets;
import ohheck.ui.BaseScreen;
import ohheck.ui.Palette;
import ohheck.util.FrameTimes;

/*
 * The frame times shown along the top of the screen in Dev mode, over everything else, and the report of them. Turning
 * Dev mode off forgets them.
 */
final class FrameReadout {

	private static final float SIZE = 0.75f, FROM_RIGHT = 100, FROM_TOP = 5, PAD = 4;
	private static final Color BACKING = new Color(0, 0, 0, 0.6f);

	private final Matrix4 world = new Matrix4();
	private final GlyphLayout line = new GlyphLayout();
	private FrameTimes times = new FrameTimes();
	private boolean on;

	void due(boolean devMode, Supplier<String> screen) {
		if (on && !devMode) {
			times = new FrameTimes();
		}
		on = devMode;
		if (on) {
			times.due(System.nanoTime(), screen);
		}
	}

	void starts() {
		if (on) {
			times.starts(System.nanoTime());
		}
	}

	void worked() {
		if (on) {
			times.worked(System.nanoTime());
		}
	}

	void interrupted() {
		times.interrupted();
	}

	void draw(SpriteBatch batch, Assets assets) {
		if (!on) {
			return;
		}
		float h = BaseScreen.WORLD_H, w = h * Gdx.graphics.getWidth() / Gdx.graphics.getHeight();
		BitmapFont font = assets.font;
		font.getData().setScale(Assets.UI_BASE * SIZE);
		font.setColor(Palette.CREAM);
		line.setText(font, times.readout());
		float x = w - FROM_RIGHT - line.width, top = h - FROM_TOP;
		batch.setProjectionMatrix(world.setToOrtho2D(0, 0, w, h));
		batch.begin();
		batch.setColor(BACKING);
		batch.draw(assets.white, x - PAD, top - line.height - PAD, line.width + 2 * PAD, line.height + 2 * PAD);
		batch.setColor(Color.WHITE);
		font.draw(batch, line, x, top);
		batch.end();
	}

	String report(String build, String device) {
		return "Oh Heck! " + build + "\n" + device + ", " + Gdx.gl.glGetString(GL20.GL_RENDERER) + ", " + Gdx.graphics.getBackBufferWidth() + "x"
				+ Gdx.graphics.getBackBufferHeight() + ", " + Gdx.graphics.getDisplayMode().refreshRate + " Hz\n" + times.report();
	}
}
