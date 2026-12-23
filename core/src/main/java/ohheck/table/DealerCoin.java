package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.Match;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The dealer's coin in a showdown's draw for the first dealer (timed by DealerPick): it gathers out of sparks, spins (the D on
 * one face, the four suits on the other) and flies to the dealer's placard, and the dealer's name appears beneath it.
 */
final class DealerCoin {

	private static final float CHIP = 96, RAISED = 20, SPINS = 8;
	private static final float COIN_FROM = 0.3f, COIN_GROWS = 0.7f, GLOW = 3.2f, GLOW_STRENGTH = 0.5f;
	private static final float CHIP_X = 40, CHIP_Y = 22, CHIP_LANDED = 26, NAME_BELOW = 18;
	private static final float COIN_THICK = 0.12f, EDGE_ON = 0.03f, BRASS_GREEN = 0.78f, BRASS_BLUE = 0.4f;
	private static final int COIN_LAYERS = 12, GATHERING = 28;
	private static final Tween COIN_APPEAR = Tween.over(DealerPick.COIN_APPEAR, Ease.OUT),
			SPARKS_FADE = Tween.over(0.5f, Ease.SMOOTH).after(DealerPick.COIN_APPEAR);

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;
	private String deals = "";
	private Match dealsOf;

	DealerCoin(Painter paint, TableScene scene, TableLayout layout) {
		this.paint = paint;
		this.scene = scene;
		this.layout = layout;
	}

	void draw(float t, Match match) {
		if (dealsOf != match) {
			dealsOf = match;
			deals = scene.cast().deals(match.dealer());
		}
		DealerPick pick = scene.flow().pick();
		if (!pick.settled(t)) {
			drawFlying(pick, match, t);
		}
		if (pick.landed(t)) {
			float cx = layout.w / 2, cy = layout.centreY() + RAISED;
			paint.centred(paint.serif(1.6f, Palette.GOLD, Math.min(1, (t - pick.landedAt()) * 3)), deals, cx, cy - CHIP / 2 - NAME_BELOW);
		}
	}

	private void drawFlying(DealerPick pick, Match match, float t) {
		float cx = layout.w / 2, cy = layout.centreY() + RAISED;
		float fly = Ease.IN.apply(MathUtils.clamp((t - pick.landedAt()) / DealerPick.CHIP_FLIGHT, 0, 1));
		float tx = layout.panelX(match.dealer()) + CHIP_X, ty = layout.panelTop(match.dealer()) - CHIP_Y;
		float appear = COIN_APPEAR.progress(t);
		float x = MathUtils.lerp(cx, tx, fly), y = MathUtils.lerp(cy, ty, fly), size = MathUtils.lerp(CHIP, CHIP_LANDED, fly) * (COIN_FROM + COIN_GROWS * appear);
		float p = MathUtils.clamp((t - DealerPick.COIN_APPEAR) / (pick.landedAt() - DealerPick.COIN_APPEAR), 0, 1);
		float angle = SPINS * MathUtils.PI * (1 - (1 - p) * (1 - p));
		gatheringSparks(cx, cy, t);
		paint.glowAt(x, y, size * GLOW, paint.faded(Palette.EMBER, GLOW_STRENGTH * (1 - fly) * appear));
		coin(x, y, size, angle, appear);
	}

	private void coin(float cx, float cy, float size, float angle, float alpha) {
		float face = size * Math.max(EDGE_ON, Math.abs(MathUtils.cos(angle))), half = size * COIN_THICK / 2 * MathUtils.sin(angle);
		for (int i = 0; i <= COIN_LAYERS; i++) {
			float k = i / (float) COIN_LAYERS, shade = 0.42f + 0.16f * (i % 2) + 0.12f * k;
			paint.batch.setColor(shade, shade * BRASS_GREEN, shade * BRASS_BLUE, alpha);
			paint.centred(paint.assets.dealerIcon, cx - half + 2 * half * k, cy, face, size);
		}
		paint.batch.setColor(1, 1, 1, alpha);
		Texture shown = MathUtils.cos(angle) >= 0 ? paint.assets.dealerIcon : paint.assets.dealerBack;
		paint.centred(shown, cx + half, cy, face, size);
		paint.batch.setColor(Color.WHITE);
	}

	private void gatheringSparks(float cx, float cy, float t) {
		float gather = COIN_APPEAR.progress(t), fade = 1 - SPARKS_FADE.progress(t);
		if (fade <= 0) {
			return;
		}
		paint.lighting(true);
		for (int i = 0; i < GATHERING; i++) {
			float angle = i * MathUtils.PI2 / GATHERING + t * 3 + (1 - gather) * 2, r = CHIP * (0.45f + 1.4f * (1 - gather)) + (i % 3) * 8;
			paint.sparkle(cx + MathUtils.cos(angle) * r, cy + MathUtils.sin(angle) * r, 7 + (i % 4) * 3, 0.6f + (i % 5) * 0.2f,
					fade * Math.min(1, t * 4) * (0.6f + 0.4f * MathUtils.sin(t * 9 + i)));
		}
		paint.lighting(false);
	}
}
