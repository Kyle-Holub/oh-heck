package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.PracticeRound;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The dealer's coin in the draw for the first dealer (timed by DealerPick): it gathers out of sparks, spins (the D on
 * one face, the four suits on the other) and flies to the dealer's placard, and the dealer's name appears beneath it.
 */
final class DealerCoin {

	private static final float DEALER_CHIP = 96, DEALER_SPINS = 8, DEALER_CHIP_X = 40, DEALER_CHIP_Y = 22, COIN_THICK = 0.12f;
	private static final int COIN_LAYERS = 12, GATHERING = 28;
	private static final Tween COIN_APPEAR = Tween.over(DealerPick.APPEAR, Ease.OUT),
			SPARKS_FADE = Tween.over(0.5f, Ease.SMOOTH).after(DealerPick.APPEAR);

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
			String who = scene.cast().practice() ? PracticeRound.position(match.dealer()) : scene.cast().name(match.dealer());
			deals = match.dealer() == Seating.YOU ? "You deal" : Character.toUpperCase(who.charAt(0)) + who.substring(1) + " deals";
		}
		float cx = layout.w / 2, cy = layout.centreY() + 20;
		if (!DealerPick.settled(t)) {
			float fly = Ease.IN.apply(MathUtils.clamp((t - DealerPick.LANDED) / DealerPick.FLIGHT, 0, 1));
			float tx = layout.panelX(match.dealer()) + DEALER_CHIP_X, ty = layout.panelTop(match.dealer()) - DEALER_CHIP_Y;
			float appear = COIN_APPEAR.progress(t);
			float x = MathUtils.lerp(cx, tx, fly), y = MathUtils.lerp(cy, ty, fly), size = MathUtils.lerp(DEALER_CHIP, 26, fly) * (0.3f + 0.7f * appear);
			float p = MathUtils.clamp((t - DealerPick.APPEAR) / (DealerPick.LANDED - DealerPick.APPEAR), 0, 1);
			float angle = DEALER_SPINS * MathUtils.PI * (1 - (1 - p) * (1 - p));
			gatheringSparks(cx, cy, t);
			paint.glow(x - size * 1.6f, y - size * 1.6f, size * 3.2f, size * 3.2f, paint.faded(Palette.EMBER, 0.5f * (1 - fly) * appear));
			coin(x, y, size, angle, appear);
		}
		if (DealerPick.landed(t)) {
			paint.centred(paint.serif(1.6f, Palette.GOLD, Math.min(1, (t - DealerPick.LANDED) * 3)), deals, cx, cy - DEALER_CHIP / 2 - 18);
		}
	}

	private void coin(float cx, float cy, float size, float angle, float alpha) {
		float face = size * Math.max(0.03f, Math.abs(MathUtils.cos(angle))), half = size * COIN_THICK / 2 * MathUtils.sin(angle);
		for (int i = 0; i <= COIN_LAYERS; i++) {
			float k = i / (float) COIN_LAYERS, shade = 0.42f + 0.16f * (i % 2) + 0.12f * k;
			paint.batch.setColor(shade, shade * 0.78f, shade * 0.4f, alpha);
			paint.batch.draw(paint.assets.dealerIcon, cx - half + 2 * half * k - face / 2, cy - size / 2, face, size);
		}
		paint.batch.setColor(1, 1, 1, alpha);
		Texture shown = MathUtils.cos(angle) >= 0 ? paint.assets.dealerIcon : paint.assets.dealerBack;
		paint.batch.draw(shown, cx + half - face / 2, cy - size / 2, face, size);
		paint.batch.setColor(Color.WHITE);
	}

	private void gatheringSparks(float cx, float cy, float t) {
		float gather = COIN_APPEAR.progress(t), fade = 1 - SPARKS_FADE.progress(t);
		if (fade <= 0) {
			return;
		}
		paint.lighting(true);
		for (int i = 0; i < GATHERING; i++) {
			float angle = i * MathUtils.PI2 / GATHERING + t * 3 + (1 - gather) * 2, r = DEALER_CHIP * (0.45f + 1.4f * (1 - gather)) + (i % 3) * 8;
			paint.sparkle(cx + MathUtils.cos(angle) * r, cy + MathUtils.sin(angle) * r, 7 + (i % 4) * 3, 0.6f + (i % 5) * 0.2f,
					fade * Math.min(1, t * 4) * (0.6f + 0.4f * MathUtils.sin(t * 9 + i)));
		}
		paint.lighting(false);
	}
}
