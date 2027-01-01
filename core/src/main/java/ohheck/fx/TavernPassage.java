package ohheck.fx;

import java.util.Arrays;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;

import ohheck.anim.Ease;
import ohheck.campaign.Chapter;
import ohheck.ui.HallArt;
import ohheck.ui.Painter;
import ohheck.util.Log;

/*
 * The walk to a champion's door, in true 3D, from a tavern's beams and barrels to a castle's gilded vault (PassageStyle),
 * by lanterns that catch as you come near. His light grows at the far end until his door swings open. The
 * corridor itself is a PassageMesh lit by the PassageShader; flames, mist and sparks are laid over it. Made for a
 * chapter's first walk and kept until another's. If a device can't run the shader, ready() says so and the plain Corridor is walked instead.
 */
public final class TavernPassage {

	public static final float LENGTH = 6, DOOR_OPENS = LENGTH - 1.5f;
	private static final float EYE = 1.62f, VIEW = 48, NEAR = 0.05f, FAR = 60, STARTS = 1.4f, WALKS = PassageMesh.LONG - 3.1f, LAST_STEPS = 2.6f, STRIDES = 13;
	private static final float SETS_OFF = 0.12f, CATCHES_AT = 9.5f, CATCHES = 5, LANTERN_BRIGHT = 1.45f, DOOR_REACH = 14;
	private static final int MOTES = 90, MIST = 14;
	private static final Color HALO = new Color(1f, 0.55f, 0.22f, 1f), CORE = new Color(1f, 0.74f, 0.38f, 1f),
			WARM_WHITE = new Color(1f, 0.95f, 0.8f, 1f);

	private final Painter paint;
	private final SpriteBatch batch;
	private final PerspectiveCamera camera = new PerspectiveCamera(VIEW, 1, 1);
	private final Matrix4 place = new Matrix4(), still = new Matrix4();
	private final Vector3 spot = new Vector3(), at = new Vector3();
	private final Color champion = new Color(Color.WHITE), shaded = new Color();
	private final float[] lit = new float[PassageMesh.LANTERNS.length], flames = new float[PassageShader.LIGHTS], lights = new float[PassageShader.LIGHTS * 4],
			colours = new float[PassageShader.LIGHTS * 3];
	private PassageStyle style, built;
	private HallArt art;
	private ShaderProgram shader;
	private Mesh corridor;
	private Mesh[] leaves;
	private boolean broken;
	private float walked, open, time, w, h, focal;

	public TavernPassage(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
	}

	public boolean ready() {
		if (shader == null && !broken) {
			shader = new ShaderProgram(PassageShader.VERTEX, PassageShader.FRAGMENT);
			broken = !shader.isCompiled();
			if (broken) {
				Log.warn("TavernPassage", "Walking the plain corridor: " + shader.getLog(), null);
			}
		}
		return !broken;
	}

	public void dispose() {
		tearDown();
		if (shader != null) {
			shader.dispose();
		}
	}

	private void tearDown() {
		if (corridor != null) {
			corridor.dispose();
			leaves[0].dispose();
			leaves[1].dispose();
			corridor = null;
		}
	}

	public void enter(Chapter c, Color light) {
		style = PassageStyle.of(c);
		art = paint.assets.hall(c);
		if (built != style || corridor == null) {
			tearDown();
			corridor = PassageMesh.corridor(style);
			leaves = new Mesh[] { PassageMesh.leaf(style, -1), PassageMesh.leaf(style, 1) };
			built = style;
		}
		champion.set(light);
		Arrays.fill(lit, 0);
		walk(0);
	}

	public void walk(float since) {
		float p = MathUtils.clamp(since / (LENGTH - 0.7f), 0, 1);
		walked = 0.45f * Ease.SMOOTH.apply(p) + 0.55f * p;
		float last = Ease.SMOOTH.apply(MathUtils.clamp((since - (LENGTH - 0.9f)) / 0.9f, 0, 1));
		float sway = MathUtils.sin(walked * MathUtils.PI * STRIDES / 2), step = Math.abs(MathUtils.sin(walked * MathUtils.PI * STRIDES));
		camera.position.set(sway * 0.045f, EYE + step * 0.05f * Math.min(1, p / SETS_OFF), STARTS - walked * WALKS - last * LAST_STEPS);
		float look = 0.12f * MathUtils.sin(walked * 7.2f) * (1 - walked), down = -0.015f + 0.02f * (1 - walked);
		camera.direction.set(MathUtils.sin(look), down, -MathUtils.cos(look)).nor();
		camera.up.set(-sway * 0.004f, 1, 0).nor();
		open = Ease.SMOOTH.apply(MathUtils.clamp((since - DOOR_OPENS) / 1.5f, 0, 1));
	}

	public void update(float dt) {
		time += dt;
		for (int i = 0; i < lit.length; i++) {
			float near = camera.position.z - PassageMesh.LANTERNS[i] < CATCHES_AT ? 1 : 0;
			lit[i] += (near - lit[i]) * Math.min(1, dt * CATCHES);
		}
	}

	private float flicker(int i) {
		return 0.9f + 0.07f * MathUtils.sin(time * 11 + i * 3) + 0.05f * MathUtils.sin(time * 23 + i);
	}

	public void draw(float width, float height) {
		w = width;
		h = height;
		camera.viewportWidth = w;
		camera.viewportHeight = h;
		camera.near = NEAR;
		camera.far = FAR;
		camera.update();
		focal = h / 2 / MathUtils.tanDeg(VIEW / 2);
		setLights();
		paint.rect(0, 0, w, h, Color.BLACK);
		theLightBehindTheDoor();
		batch.end();
		drawSolid();
		batch.begin();
		paint.lighting(true);
		drawFlames();
		drawChampionsLight();
		drawMist();
		drawMotes();
		paint.lighting(false);
	}

	private void setLights() {
		for (int i = 0; i < lit.length; i++) {
			flames[i] = lit[i];
			light(i, spot.set(PassageMesh.lanternSide(i) * (PassageMesh.HALF_W - 0.62f), PassageMesh.LANTERN_Y, PassageMesh.LANTERNS[i]), style.reach, style.flame,
					LANTERN_BRIGHT * lit[i] * flicker(i));
		}
		flames[lit.length] = 0.5f;
		light(lit.length, spot.set(0, 1.2f, -PassageMesh.LONG + 0.9f), DOOR_REACH, champion, 0.4f + 0.3f * walked + 0.5f * open);
	}

	private void light(int i, Vector3 at, float reach, Color c, float strength) {
		lights[i * 4] = at.x;
		lights[i * 4 + 1] = at.y;
		lights[i * 4 + 2] = at.z;
		lights[i * 4 + 3] = reach;
		colours[i * 3] = c.r * c.r * strength;
		colours[i * 3 + 1] = c.g * c.g * strength;
		colours[i * 3 + 2] = c.b * c.b * strength;
	}

	private void theLightBehindTheDoor() {
		float half = PassageMesh.DOOR_HALF, back = -PassageMesh.LONG - 0.1f;
		float size = scaleAt(spot.set(0, style.doorHigh / 2, back));
		if (size <= 0) {
			return;
		}
		project(spot);
		paint.rect(spot.x - half * size, spot.y - style.doorHigh / 2 * size, 2 * half * size, style.doorHigh * size,
				tint(0.16f + 0.4f * open, 1));
	}

	private Color tint(float shade, float alpha) {
		return shaded.set(champion.r * shade, champion.g * shade, champion.b * shade, alpha);
	}

	private void drawSolid() {
		GL20 gl = Gdx.gl20;
		Texture sheet = art.passage.get();
		sheet.bind(0);
		gl.glEnable(GL20.GL_CULL_FACE);
		gl.glEnable(GL20.GL_BLEND);
		gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		shader.bind();
		shader.setUniformi("u_texture", 0);
		shader.setUniformMatrix("u_view", camera.combined);
		shader.setUniformf("u_eye", camera.position);
		shader.setUniformf("u_time", time);
		shader.setUniform1fv("u_flames", flames, 0, flames.length);
		shader.setUniform4fv("u_lights", lights, 0, lights.length);
		shader.setUniform3fv("u_colours", colours, 0, colours.length);
		for (int side = -1; side <= 1; side += 2) {
			float swung = 0.07f + 0.09f * walked + 1.25f * open;
			place.setToTranslation(side * PassageMesh.DOOR_HALF, 0, -PassageMesh.LONG + 0.05f).rotateRad(Vector3.Y, -side * swung);
			shader.setUniformMatrix("u_place", place);
			leaves[side < 0 ? 0 : 1].render(shader, GL20.GL_TRIANGLES);
		}
		shader.setUniformMatrix("u_place", still);
		corridor.render(shader, GL20.GL_TRIANGLES);
		gl.glDisable(GL20.GL_CULL_FACE);
	}

	private float scaleAt(Vector3 at) {
		float depth = (at.x - camera.position.x) * camera.direction.x + (at.y - camera.position.y) * camera.direction.y
				+ (at.z - camera.position.z) * camera.direction.z;
		return depth > NEAR * 4 ? focal / depth : 0;
	}

	private void project(Vector3 at) {
		at.prj(camera.combined);
		at.set((at.x + 1) * w / 2, (at.y + 1) * h / 2, 0);
	}

	private void glow(Vector3 at, float across, float up, Color c, float alpha) {
		float size = scaleAt(spot.set(at));
		if (size > 0 && alpha > 0) {
			project(spot);
			paint.tint(c, Math.min(1, alpha));
			paint.centred(paint.assets.glow, spot.x, spot.y, across * size, up * size);
		}
	}

	private void drawFlames() {
		for (int i = 0; i < lit.length; i++) {
			float x = PassageMesh.lanternSide(i) * PassageMesh.LANTERN_OUT, z = PassageMesh.LANTERNS[i], f = flicker(i);
			glow(at.set(x, PassageMesh.LANTERN_Y, z), 2.3f, 2.3f, HALO, 0.55f * lit[i] * f);
			glow(at.set(x, PassageMesh.LANTERN_Y, z), 0.5f, 0.6f, CORE, 0.6f * lit[i]);
		}
		glow(at.set(PassageMesh.STAND_X, 0.86f, PassageMesh.STAND_Z), 0.5f, 0.5f, HALO, 0.9f);
	}

	private void drawChampionsLight() {
		float z = -PassageMesh.LONG + 0.4f, swell = (0.7f + 0.35f * walked + 0.55f * open) * (1 + 0.04f * MathUtils.sin(time * 5)), bright = 0.6f + 0.45f * walked + 0.3f * open;
		glow(at.set(0, 1.3f, z), 3.2f * swell, 3.2f * swell, champion, 0.34f * bright);
		glow(at.set(0, 1.2f, z), 5.5f * swell, 5.5f * swell, champion, 0.15f * bright);
		float slit = 0.4f + 0.7f * open;
		glow(at.set(0, 1.35f, z), 0.55f * slit * swell, 2f * swell, WARM_WHITE, 0.5f * bright);
		glow(at.set(0, 0.05f, z + 1.2f), 3.4f, 0.8f, champion, 0.3f + 0.35f * walked);
	}

	private void drawMist() {
		for (int i = 0; i < MIST; i++) {
			float out = (i * 1.35f + time * 0.5f) % 19, x = 0.9f * MathUtils.sin(time * 0.35f + i * 2);
			glow(at.set(x, 0.25f, -PassageMesh.LONG + 1 + out), 3.4f, 1.6f, champion, 0.1f * (1 - out / 19));
		}
	}

	private void drawMotes() {
		for (int i = 0; i < MOTES; i++) {
			float x = (scatter(i, 0.618f) - 0.5f) * 3.6f, y = scatter(i, 0.381f) * 3.2f + 0.1f * MathUtils.sin(time * 0.3f + i), z = -scatter(i, 0.755f) * PassageMesh.LONG;
			boolean his = scatter(i, 0.27f) > 0.62f;
			glow(at.set(x, y, z), 0.045f, 0.045f, his ? champion : HALO, 0.8f);
		}
	}

	private static float scatter(int i, float step) {
		return (i * step) % 1f;
	}
}
