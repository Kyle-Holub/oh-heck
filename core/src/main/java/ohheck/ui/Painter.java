package ohheck.ui;

import java.nio.IntBuffer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.BufferUtils;

/* Fonts, text, frames, buttons, clipping to an area and zooming the view in on a point. The two fonts are shared, so each call to ui() or serif() sets their size and colour afresh. Clips nest, up to four deep, each inside the one before. */
public final class Painter {

	public static final float SIDE_ARROW_W = 44, SIDE_ARROW_H = 72, SIDE_ARROW_EDGE = 8, SIDE_ARROW_BECKON = 0.4f;
	private static final float HIGHLIGHT_INSET = 10, AURA_W = 1.5f, AURA_H = 1.3f, AURA_SPARK_RISE = 0.22f, AURA_SPARK_SIZE = 16;
	private static final int AURA_SPARKS = 14;

	public final SpriteBatch batch;
	public final Assets assets;
	public final CardArt art;
	public final GlyphLayout glyphs = new GlyphLayout();
	private final Camera camera;
	private final IntBuffer glViewport = BufferUtils.newIntBuffer(16);
	private final Rectangle[] scissors = { new Rectangle(), new Rectangle(), new Rectangle(), new Rectangle() };
	private int clips;
	private float fade = 1f;
	private final float[] sparkleColour = new float[3];
	private final Color fadedColour = new Color();
	private final Rectangle box = new Rectangle();
	private final Array<Rectangle> pressable = new Array<Rectangle>(false, 32), backs = new Array<Rectangle>(false, 4);

	public Painter(SpriteBatch batch, Assets assets, Camera camera) {
		this.batch = batch;
		this.assets = assets;
		this.art = new CardArt(batch, assets);
		this.camera = camera;
	}

	public static float midX(Rectangle r) {
		return r.x + r.width / 2;
	}

	public static float midY(Rectangle r) {
		return r.y + r.height / 2;
	}

	public static Matrix4 lookInto(Matrix4 into, Vector2 spot, Vector2 screenCentre, float centring, float scale) {
		float x = MathUtils.lerp(spot.x, screenCentre.x, centring), y = MathUtils.lerp(spot.y, screenCentre.y, centring);
		return into.idt().translate(x, y, 0).scale(scale, scale, 1).translate(-spot.x, -spot.y, 0);
	}

	public boolean clipTo(Rectangle area) {
		batch.flush();
		Gdx.gl.glGetIntegerv(GL20.GL_VIEWPORT, glViewport);
		ScissorStack.calculateScissors(camera, glViewport.get(0), glViewport.get(1), glViewport.get(2), glViewport.get(3),
				batch.getTransformMatrix(), area, scissors[clips]);
		if (!ScissorStack.pushScissors(scissors[clips])) {
			return false;
		}
		clips++;
		return true;
	}

	public void unclip() {
		batch.flush();
		ScissorStack.popScissors();
		clips--;
	}

	public float fade() {
		return fade;
	}

	public void fade(float alpha) {
		fade = alpha;
	}

	public BitmapFont ui(float size) {
		return ui(size, Color.WHITE);
	}

	public BitmapFont ui(float size, Color color) {
		return sized(assets.font, size * Assets.UI_BASE, color);
	}

	public BitmapFont ui(float size, Color color, float alpha) {
		return faded(ui(size, color), color, alpha);
	}

	public BitmapFont serif(float size) {
		return serif(size, Color.WHITE);
	}

	public BitmapFont serif(float size, Color color) {
		return sized(assets.serif, size * Assets.SERIF_BASE, color);
	}

	public BitmapFont serif(float size, Color color, float alpha) {
		return faded(serif(size, color), color, alpha);
	}

	private static BitmapFont faded(BitmapFont font, Color color, float alpha) {
		font.setColor(color.r, color.g, color.b, alpha);
		return font;
	}

	private static BitmapFont sized(BitmapFont font, float scale, Color color) {
		font.getData().setScale(scale);
		font.setColor(color);
		return font;
	}

	public void centred(BitmapFont f, String s, float x, float y) {
		glyphs.setText(f, s);
		f.draw(batch, s, x - glyphs.width / 2, y);
	}

	public Rectangle box(float x, float y, float w, float h) {
		return box.set(x, y, w, h);
	}

	public void tint(Color c, float alpha) {
		batch.setColor(c.r, c.g, c.b, alpha);
	}

	public void centred(Texture t, float x, float y, float size) {
		centred(t, x, y, size, size);
	}

	public void centred(Texture t, float x, float y, float w, float h) {
		batch.draw(t, x - w / 2, y - h / 2, w, h);
	}

	public void turned(Texture t, Rectangle area, float angle) {
		turnedAbout(t, area, area.width / 2, area.height / 2, angle);
	}

	public void hanging(Texture t, Rectangle area, float angle) {
		turnedAbout(t, area, area.width / 2, area.height, angle);
	}

	public void turnedAbout(Texture t, Rectangle area, float pivotX, float pivotY, float angle) {
		batch.draw(t, area.x, area.y, pivotX, pivotY, area.width, area.height, 1, 1, angle, 0, 0, t.getWidth(), t.getHeight(), false, false);
	}

	public void line(Vector2 from, Vector2 to, float width) {
		float angle = MathUtils.atan2(to.y - from.y, to.x - from.x) * MathUtils.radDeg;
		turnedAbout(assets.white, box(from.x, from.y - width / 2, from.dst(to), width), 0, width / 2, angle);
	}

	public void textIn(BitmapFont f, String s, Rectangle box) {
		glyphs.setText(f, s);
		f.draw(batch, s, box.x + (box.width - glyphs.width) / 2, box.y + (box.height + glyphs.height) / 2);
	}

	public void text(BitmapFont f, CharSequence s, float x, float y, boolean centre) {
		glyphs.setText(f, s);
		f.draw(batch, s, centre ? x - glyphs.width / 2 : x - glyphs.width, y);
	}

	public void numeral(int n, float cx, float cy, float h, Color c) {
		String s = Numbers.text(n);
		float w = h * Assets.DIGIT_W / Assets.DIGIT_H, step = w * 0.74f;
		float x = cx - (w + step * (s.length() - 1)) / 2;
		batch.setColor(c.r, c.g, c.b, c.a * fade);
		for (int i = 0; i < s.length(); i++) {
			int d = s.charAt(i) - '0';
			batch.draw(assets.digit(d == 0 && s.length() > 1 ? Assets.PLAIN_ZERO : d), x + i * step, cy - h / 2, w, h);
		}
		batch.setColor(Color.WHITE);
	}

	public Color faded(Color c, float alpha) {
		return fadedColour.set(c.r, c.g, c.b, c.a * alpha);
	}

	public void rect(float x, float y, float rw, float rh, Color c) {
		batch.setColor(c.r, c.g, c.b, c.a * fade);
		batch.draw(assets.white, x, y, rw, rh);
		batch.setColor(Color.WHITE);
	}

	public void shade(float w, float h, Color c, float alpha) {
		rect(0, 0, w, h, faded(c, alpha));
	}

	public void flash(float w, float h, float strength) {
		if (strength > 0) {
			shade(w, h, Palette.FLASH, strength);
		}
	}


	public void lighting(boolean on) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, on ? GL20.GL_ONE : GL20.GL_ONE_MINUS_SRC_ALPHA);
		if (!on) {
			batch.setColor(Color.WHITE);
		}
	}

	public void sparkle(float x, float y, float size, float hue, float alpha) {
		Palette.sparkle(hue, 0, sparkleColour);
		batch.setColor(sparkleColour[0], sparkleColour[1], sparkleColour[2], alpha);
		batch.draw(assets.glow, x - size / 2, y - size / 2, size, size);
	}

	public void glow(float x, float y, float w, float h, Color c) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		batch.setColor(c);
		batch.draw(assets.glow, x, y, w, h);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		batch.setColor(Color.WHITE);
	}

	public void glowAt(float x, float y, float size, Color c) {
		glowAt(x, y, size, size, c);
	}

	public void glowAt(float x, float y, float w, float h, Color c) {
		glow(x - w / 2, y - h / 2, w, h, c);
	}

	public void edgeGlow(Color c, float alpha, float w, float h) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		tint(c, alpha);
		batch.draw(assets.glow, -w * 0.35f, -h * 0.2f, w * 0.7f, h * 1.4f);
		batch.draw(assets.glow, w * 0.65f, -h * 0.2f, w * 0.7f, h * 1.4f);
		batch.draw(assets.glow, -w * 0.2f, -h * 0.4f, w * 1.4f, h * 0.8f);
		batch.draw(assets.glow, -w * 0.2f, h * 0.6f, w * 1.4f, h * 0.8f);
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		batch.setColor(Color.WHITE);
	}

	public void aura(Rectangle r, Color c, float time, float alpha) {
		float aw = r.width * AURA_W, ah = r.height * AURA_H, pulse = 0.75f + 0.25f * MathUtils.sin(time * 1.6f);
		glow(r.x + r.width / 2 - aw / 2, r.y + r.height / 2 - ah / 2, aw, ah, faded(c, 0.55f * pulse * alpha));
		for (int k = 0; k < AURA_SPARKS; k++) {
			float phase = (time * AURA_SPARK_RISE + k * 0.618f) % 1f, side = (k * 0.37f) % 1f;
			float sx = r.x - 14 + side * (r.width + 28), sy = r.y + phase * r.height * 1.1f + MathUtils.sin(time * 2 + k) * 4;
			float size = AURA_SPARK_SIZE * (0.6f + 0.4f * ((k * 0.53f) % 1f));
			glow(sx - size / 2, sy - size / 2, size, size, faded(c, alpha * MathUtils.sin(phase * MathUtils.PI)));
		}
	}

	public void highlight(Rectangle r, float alpha) {
		batch.setColor(1f, 1f, 1f, alpha * fade);
		assets.highlight.draw(batch, r.x - HIGHLIGHT_INSET, r.y - HIGHLIGHT_INSET, r.width + 2 * HIGHLIGHT_INSET,
				r.height + 2 * HIGHLIGHT_INSET);
		batch.setColor(Color.WHITE);
	}

	public void frame(NinePatch p, float x, float y, float fw, float fh) {
		batch.setColor(1f, 1f, 1f, fade);
		p.draw(batch, x, y, fw, fh);
		batch.setColor(Color.WHITE);
	}

	public void newFrame() {
		pressable.clear();
		backs.clear();
	}

	public void pressable(Rectangle r) {
		pressable.add(r);
	}

	public void quiet(Rectangle r) {
		pressable.removeValue(r, true);
		backs.removeValue(r, true);
	}

	public void back(Rectangle r) {
		backs.add(r);
	}

	public boolean pressedBack(float x, float y) {
		for (int i = 0; i < backs.size; i++) {
			if (backs.get(i).contains(x, y)) {
				return true;
			}
		}
		return false;
	}

	public boolean pressed(float x, float y) {
		for (int i = 0; i < pressable.size; i++) {
			if (pressable.get(i).contains(x, y)) {
				return true;
			}
		}
		return false;
	}

	public static Rectangle centred(Rectangle area, float cx, float y, float w, float h) {
		return area.set(cx - w / 2, y, w, h);
	}

	public Rectangle sideArrow(Rectangle area, boolean right, float screenW, float midY, float time) {
		float x = right ? screenW - SIDE_ARROW_EDGE - SIDE_ARROW_W / 2 : SIDE_ARROW_EDGE + SIDE_ARROW_W / 2;
		centred(area, x, midY - SIDE_ARROW_H / 2, SIDE_ARROW_W, SIDE_ARROW_H);
		if (right) {
			float beckon = SIDE_ARROW_BECKON * (0.5f + 0.5f * MathUtils.sin(time * 3f));
			glow(area.x - SIDE_ARROW_W, area.y - SIDE_ARROW_W, SIDE_ARROW_W * 3, SIDE_ARROW_H + SIDE_ARROW_W * 2, faded(Palette.EMBER, beckon * fade));
		}
		return button(area, right ? ">" : "<", assets.buttonAlt);
	}

	public Rectangle button(Rectangle area, String label, NinePatch style) {
		if (style != assets.buttonOff) {
			pressable.add(area);
		}
		frame(style, area.x, area.y, area.width, area.height);
		BitmapFont f = serif(1.5f);
		Color c = style == assets.buttonOff ? Palette.MUTED : Palette.CREAM;
		f.setColor(c.r, c.g, c.b, fade);
		glyphs.setText(f, label);
		f.draw(batch, label, area.x + area.width / 2 - glyphs.width / 2, area.y + area.height / 2 + glyphs.height / 2);
		return area;
	}
}
