package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.Match;
import ohheck.ui.Assets;
import ohheck.ui.Painter;

/*
 * Trumps breaking: the crack across the trump card, with a flash and falling shards as it happens.
 */
final class TrumpCrack {

	private static final float LONG_AGO = -99;
	private static final Tween CRACK_FLASH = Tween.over(0.7f, Ease.OUT);
	private static final float[] CRACK = { 0.12f, 0.96f, 0.4f, 0.64f, 0.33f, 0.5f, 0.6f, 0.31f, 0.86f, 0.04f };
	private static final float CRACK_LINE = 1.6f, CRACK_GLOW = 4f;
	private static final Color CRACK_DARK = new Color(0.12f, 0.08f, 0.06f, 0.85f), CRACK_LIT = new Color(1f, 0.92f, 0.7f, 1f);
	private static final float SHARD = 5f, SHARD_FLAT = SHARD * 0.6f, SHARD_FALL = 160f, SHARD_SPREAD = 14, SHARD_SPIN = 240;

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final TableScene scene;
	private final Vector2 crackFrom = new Vector2(), crackTo = new Vector2();
	private float brokeAt = LONG_AGO;
	private boolean wasBroken;

	TrumpCrack(Painter paint, TableScene scene) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.scene = scene;
	}

	void mend() {
		wasBroken = false;
	}

	boolean watch(Match m) {
		if (m.rules().brokenTrumps && !wasBroken && m.trumpsBroken()) {
			wasBroken = true;
			brokeAt = scene.time();
			return true;
		}
		return false;
	}

	boolean flashing(float now) {
		return !CRACK_FLASH.done(now - brokeAt);
	}

	void draw() {
		Match m = scene.flow().match();
		if (!m.rules().brokenTrumps || !m.trumpsBroken() || !scene.flow().trumpFaceUp()) {
			return;
		}
		TableLayout l = scene.layout();
		float x = l.trumpX(), y = l.trumpY(), cw = l.trumpW(), ch = l.trumpH(), flash = 1 - CRACK_FLASH.progress(scene.time() - brokeAt);
		batch.setColor(CRACK_DARK);
		crackLine(x, y, cw, ch, CRACK_LINE);
		if (flash > 0) {
			drawFlash(x, y, cw, ch, flash);
		}
		batch.setColor(Color.WHITE);
	}

	private void drawFlash(float x, float y, float cw, float ch, float flash) {
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
		paint.tint(CRACK_LIT, flash);
		crackLine(x, y, cw, ch, CRACK_GLOW * flash + 1);
		float fall = (1 - flash) * (1 - flash) * SHARD_FALL;
		for (int i = 0; i < CRACK.length / 2; i++) {
			float sx = x + CRACK[2 * i] * cw + (i % 2 == 0 ? -1 : 1) * (1 - flash) * SHARD_SPREAD, sy = y + CRACK[2 * i + 1] * ch - fall;
			paint.turnedAbout(assets.white, paint.box(sx, sy, SHARD, SHARD_FLAT), SHARD / 2, SHARD / 2, 35 + i * 50 + (1 - flash) * SHARD_SPIN);
		}
		batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
	}

	private void crackLine(float x, float y, float cw, float ch, float thick) {
		for (int i = 0; i + 3 < CRACK.length; i += 2) {
			crackFrom.set(x + CRACK[i] * cw, y + CRACK[i + 1] * ch);
			crackTo.set(x + CRACK[i + 2] * cw, y + CRACK[i + 3] * ch);
			paint.line(crackFrom, crackTo, thick);
		}
	}
}
