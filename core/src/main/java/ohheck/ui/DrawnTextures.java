package ohheck.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

/*
 * Small textures worked out pixel by pixel instead of loaded from files. The caller disposes of what it is given.
 */
final class DrawnTextures {

	private DrawnTextures() {
	}

	static Texture fadeDown() {
		Pixmap p = new Pixmap(1, 64, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);
		for (int y = 0; y < 64; y++) {
			float a = 1 - y / 63f;
			p.setColor(1, 1, 1, a * a);
			p.drawPixel(0, y);
		}
		Texture t = new Texture(p);
		p.dispose();
		return Textures.linear(t);
	}

	static Texture whitePixel() {
		Pixmap p = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
		p.setColor(Color.WHITE);
		p.fill();
		Texture t = new Texture(p);
		p.dispose();
		return t;
	}

	static Texture ring(int size) {
		Pixmap p = new Pixmap(size, size, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);
		float middle = size / 2f, band = size * 0.05f, radius = middle - band;
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				float px = x + 0.5f - middle, py = y + 0.5f - middle;
				float a = Math.max(0f, 1 - Math.abs((float) Math.sqrt(px * px + py * py) - radius) / band);
				p.drawPixel(x, y, Color.rgba8888(1f, 1f, 1f, a * a));
			}
		}
		Texture t = Textures.smooth(new Texture(p, true));
		p.dispose();
		return t;
	}

	static Texture stroke(int w, int h) {
		Pixmap p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);
		float r = w / 2f - 2f;
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				float px = x + 0.5f - w / 2f, py = y + 0.5f;
				float cy = Math.max(r + 2f, Math.min(h - r - 2f, py));
				float d = (float) Math.sqrt(px * px + (py - cy) * (py - cy));
				float a = Math.max(0f, Math.min(1f, r - d + 0.5f));
				p.drawPixel(x, y, Color.rgba8888(1f, 1f, 1f, a));
			}
		}
		Texture t = Textures.smooth(new Texture(p, true));
		p.dispose();
		return t;
	}
}
