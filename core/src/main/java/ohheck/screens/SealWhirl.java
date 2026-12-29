package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Chapter;
import ohheck.fx.FallingCards;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Pulse;
import ohheck.ui.Quad;
import ohheck.ui.Sigil;

/*
 * The way from the map into a chapter: the tavern's medallion draws the eye in as everything else goes dark, sparkles
 * gather and spread round it, then it twists away into itself like a whirlpool (the middle winding faster than the
 * rim), the sparkles turning with it and flung wider as it spins, and becomes a fog that thins as the chapter fades
 * in at OPENS. Coming back from a table it starts in the dark, the sigil already in the middle.
 */
final class SealWhirl {

	static final float LENGTH = 2.6f, OPENS = 1.75f;
	private static final Tween DARKEN = Tween.over(0.6f, Ease.SMOOTH).after(0.1f), FADING = Tween.over(0.85f, Ease.SMOOTH).after(OPENS);

	private static final Tween ZOOM_IN = Tween.over(0.7f, Ease.SMOOTH);
	private static final float ZOOM_SCALE = 2.6f, SEAL = Sigil.SIZE, EMBLEM = Sigil.EMBLEM;

	static final Tween TWIST = Tween.over(0.95f, Ease.IN).after(0.85f);
	private static final float TURN = 900f, SPIN = 0.35f, SHRINK = 0.75f;
	private static final int GRID = 12;

	private static final Tween FOG_IN = Tween.over(0.7f, Ease.SMOOTH).after(1.2f);
	private static final float FOG_FROM = 0.3f, FOG_TO = 1.4f;

	private static final float HALO = 0.55f, GLOW_STRENGTH = 0.35f;
	private static final int GLOW_W = 2;

	private static final int SWIRLERS = 72;
	private static final Tween SPREAD = Tween.over(0.9f, Ease.OUT).after(0.35f);
	private static final float SWIRL_SPEED = 1.5f, SPIN_SPREAD = 1.4f, SPARKLES_TURN = 0.8f, FLUNG = 1.6f;
	private static final Pulse TWINKLE = new Pulse(0.55f, 0.45f, 7);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Quad quad = new Quad();
	private final Matrix4 grown = new Matrix4(), still = new Matrix4();
	private final Color shade = new Color();
	private final FallingCards fog;
	private float cx, cy, twist;
	private Chapter chapter;
	private float was, t;
	private boolean fromTable, gold;

	SealWhirl(Painter paint, FallingCards fog) {
		this.paint = paint;
		this.batch = paint.batch;
		this.fog = fog;
	}

	void enter(Chapter c, boolean complete) {
		gold = complete;
		start(c, false);
	}

	void enterFromTable(Chapter c) {
		gold = false;
		start(c, true);
	}

	private void start(Chapter c, boolean table) {
		chapter = c;
		fromTable = table;
		t = 0;
		fog.fly(0, 0);
		paint.assets.prepareBoard(c.ordinal());
	}

	void stop() {
		chapter = null;
	}

	boolean running() {
		return chapter != null;
	}

	Chapter chapter() {
		return chapter;
	}

	boolean hidesAll() {
		return running() && fromTable && t < OPENS;
	}

	boolean fromTable() {
		return fromTable;
	}

	void update(float dt) {
		was = t;
		t += dt;
	}

	boolean passes(float moment) {
		return was < moment && t >= moment;
	}

	float zoomedIn() {
		return ZOOM_IN.progress(t);
	}

	float scale() {
		return 1 + (ZOOM_SCALE - 1) * zoomedIn();
	}

	void draw(Rectangle from, float w, float h) {
		float fromX = Painter.midX(from), fromY = Painter.midY(from);
		float zoomIn = zoomedIn();
		twist = TWIST.progress(t);
		darken(w, h);
		cx = MathUtils.lerp(fromX, w / 2, zoomIn);
		cy = MathUtils.lerp(fromY, h / 2, zoomIn);
		float size = SEAL * scale();
		drawSeal(size);
		drawFog();
		drawGlow(size);
		swirl(size);
	}

	private void darken(float w, float h) {
		float dark = t < OPENS ? darkening() : 1 - FADING.progress(t);
		paint.shade(w, h, Color.BLACK, dark);
	}

	private float darkening() {
		return fromTable ? 1 : DARKEN.progress(t);
	}

	private void drawSeal(float size) {
		float shrunk = size * (1 - SHRINK * twist);
		if (twist < 1) {
			float alpha = 1 - twist * twist;
			twirl(gold ? paint.assets.medallionGold : paint.assets.medallion, shrunk, Color.WHITE, alpha);
			twirl(paint.assets.emblem(chapter.emblem), shrunk * EMBLEM, gold ? ChapterMap.PRESSED : Color.WHITE, alpha);
		}
	}

	private void drawFog() {
		float fogIn = FOG_IN.progress(t), fogA = fogIn * (1 - FADING.progress(t));
		if (fogA > 0) {
			float grow = MathUtils.lerp(FOG_FROM, FOG_TO, fogIn);
			batch.setTransformMatrix(grown.idt().translate(cx, cy, 0).scale(grow, grow, 1).translate(-cx, -cy, 0));
			fog.drawMist(batch, cx, cy, fogA);
			batch.setTransformMatrix(still);
		}
	}

	private void drawGlow(float size) {
		float glow = Math.max(HALO, twist) * (1 - FADING.progress(t)), glowSize = size * (1 + twist);
		paint.glowAt(cx, cy, glowSize * GLOW_W, paint.faded(Palette.LAMP, GLOW_STRENGTH * glow));
	}

	private void twirl(Texture texture, float size, Color tint, float alpha) {
		float colour = shade.set(tint.r, tint.g, tint.b, alpha).toFloatBits();
		for (int j = 0; j < GRID; j++) {
			for (int i = 0; i < GRID; i++) {
				corner(i, j, size, colour);
				corner(i + 1, j, size, colour);
				corner(i + 1, j + 1, size, colour);
				corner(i, j + 1, size, colour);
				quad.draw(batch, texture);
			}
		}
	}

	private void corner(int i, int j, float size, float colour) {
		float u = (float) i / GRID, v = (float) j / GRID, px = (u - 0.5f) * size, py = (v - 0.5f) * size;
		float r = Math.min(1, (float) Math.hypot(px, py) / (size / 2)), inner = 1 - r;
		float turn = (twist * TURN * inner * inner + twist * TURN * SPIN) * MathUtils.degRad;
		float cos = MathUtils.cos(turn), sin = MathUtils.sin(turn);
		quad.corner(cx + px * cos - py * sin, cy + px * sin + py * cos, colour, u, 1 - v);
	}

	private void swirl(float size) {
		float spread = SPREAD.progress(t), out = FADING.progress(t), a = spread * (1 - out);
		if (a <= 0) {
			return;
		}
		float whirl = twist * TURN * MathUtils.degRad * SPARKLES_TURN;
		paint.lighting(true);
		for (int i = 0; i < SWIRLERS; i++) {
			float lane = lane(i, spread);
			float angle = angle(i, lane, whirl);
			float r = size * lane * (1 + SPIN_SPREAD * twist) + out * size * FLUNG;
			paint.sparkle(cx + MathUtils.cos(angle) * r, cy + MathUtils.sin(angle) * r, 8 + (i % 4) * 4, 0.6f + (i % 5) * 0.2f,
					a * TWINKLE.at(t, i));
		}
		paint.lighting(false);
	}

	private float lane(int i, float spread) {
		return 0.5f + 0.9f * spread * (0.6f + 0.4f * ((i * 7) % 10) / 10f);
	}

	private float angle(int i, float lane, float whirl) {
		return i * MathUtils.PI2 / SWIRLERS + t * SWIRL_SPEED * (1 + (i % 3) * 0.15f) + whirl * (1.3f - lane * 0.4f);
	}
}
