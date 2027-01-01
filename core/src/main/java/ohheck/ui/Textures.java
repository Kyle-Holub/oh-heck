package ohheck.ui;

import java.nio.ByteOrder;
import java.nio.IntBuffer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.FileTextureData;

import ohheck.util.Blur;

/*
 * How the game's textures are loaded and filtered. The caller owns, and disposes of, what it is given.
 */
final class Textures {

	private static final int RGB = 3, RGBA = 4;

	private Textures() {
	}

	static Texture loose(String path) {
		return smooth(new Texture(Gdx.files.internal(path), true));
	}

	static Texture loose(Pixmap p) {
		return smooth(new Texture(p, true));
	}

	static Texture loose(String path, Pixmap decoded) {
		return smooth(new Texture(new FileTextureData(Gdx.files.internal(path), decoded, null, true)));
	}

	static Texture smooth(Texture t) {
		t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		return t;
	}

	static Texture linear(Texture t) {
		t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		return t;
	}

	static Pixmap rgba(String path) {
		Pixmap p = new Pixmap(Gdx.files.internal(path));
		if (p.getFormat() == Pixmap.Format.RGBA8888) {
			return p;
		}
		Pixmap converted = new Pixmap(p.getWidth(), p.getHeight(), Pixmap.Format.RGBA8888);
		converted.setBlending(Pixmap.Blending.None);
		converted.drawPixmap(p, 0, 0);
		p.dispose();
		return converted;
	}

	static Pixmap cutOut(String colours, String outline) {
		Pixmap painted = new Pixmap(Gdx.files.internal(colours)), shown = new Pixmap(Gdx.files.internal(outline));
		int pixels = painted.getWidth() * painted.getHeight();
		byte[] from = new byte[pixels * RGB], mask = new byte[pixels * RGB], to = new byte[pixels * RGBA];
		painted.getPixels().duplicate().get(from);
		shown.getPixels().duplicate().get(mask);
		Pixmap out = new Pixmap(painted.getWidth(), painted.getHeight(), Pixmap.Format.RGBA8888);
		for (int i = 0; i < pixels; i++) {
			System.arraycopy(from, i * RGB, to, i * RGBA, RGB);
			to[i * RGBA + RGB] = mask[i * RGB];
		}
		out.getPixels().duplicate().put(to);
		painted.dispose();
		shown.dispose();
		return out;
	}

	static Pixmap blurred(Pixmap art, int cols, int rows) {
		IntBuffer pixels = art.getPixels().duplicate().order(ByteOrder.BIG_ENDIAN).asIntBuffer();
		int[] soft = Blur.sheet(pixels, art.getWidth(), art.getHeight(), cols, rows);
		int cardW = art.getWidth() / cols, cardH = art.getHeight() / rows;
		Pixmap out = new Pixmap(Blur.cellWidth(cardW) * cols, Blur.cellHeight(cardW, cardH) * rows, Pixmap.Format.RGBA8888);
		out.getPixels().duplicate().order(ByteOrder.BIG_ENDIAN).asIntBuffer().put(soft);
		return out;
	}
}
