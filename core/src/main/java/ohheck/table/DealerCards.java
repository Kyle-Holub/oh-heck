package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.rules.Match;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The high-card draw for the first dealer (timed by DealerPick): a deck gathers out of a glow in the middle and
 * spins a card out to each seat, the cards turn with a lift and a flash, then the dealer's rises in a burst of
 * sparks while the others dim, the dealer's chip flies off it to the placard, and the cards sweep back to the middle.
 */
final class DealerCards {

	private static final float SCALE = 1.1f, SPREAD = 1.3f, SPINS = 1, FLIP_LIFT = 0.18f, FLIGHT_LIFT = 0.25f, DIMMED = 0.45f, RISE = 14,
			RISEN = 0.3f, LABEL_GAP = 14, CHIP = 40, CHIP_X = 40, CHIP_Y = 22, CHIP_SPINS = 3, BURST_REACH = 90;
	private static final int BURST_SPARKS = 18, DECK_CARDS = 12;
	private static final float[] TILTS = { -4, 5, -3, 6 };
	private static final Tween GATHERING = Tween.over(0.35f, Ease.OUT), FLASH = Tween.over(0.3f, Ease.OUT), RISING = Tween.over(0.35f, Ease.OUT),
			BURST = Tween.over(0.7f, Ease.OUT), LABEL = Tween.over(0.3f, Ease.SMOOTH), DECK_GONE = Tween.over(0.2f, Ease.IN);

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;
	private final CardArt art;
	private final Vector2 at = new Vector2();
	private final float cw = Assets.CARD_W * SCALE, ch = Assets.CARD_H * SCALE;
	private float light = 1, shown = 1;
	private String deals = "";
	private Match dealsOf;

	DealerCards(Painter paint, TableScene scene, TableLayout layout, CardArt art) {
		this.paint = paint;
		this.scene = scene;
		this.layout = layout;
		this.art = art;
	}

	void draw(float t, Match match) {
		if (dealsOf != match) {
			dealsOf = match;
			deals = scene.cast().deals(match.dealer());
		}
		DealerPick pick = scene.flow().pick();
		drawDeck(pick, t);
		float sweep = Ease.IN.apply(MathUtils.clamp((t - pick.sweepFrom()) / DealerPick.SWEEP, 0, 1));
		for (int seat = 0; seat < match.players(); seat++) {
			if (seat != pick.dealer()) {
				drawCard(pick, seat, t, sweep);
			}
		}
		drawWinner(pick, t, sweep);
		drawChip(pick, t);
		if (pick.landed(t)) {
			float a = LABEL.progress(t - pick.landedAt()) * (1 - sweep);
			paint.centred(paint.serif(1.6f, Palette.GOLD, a), deals, layout.centreX(), labelY());
		}
	}

	private float labelY() {
		return centreY() - TableLayout.TRICK_DY * SPREAD - ch / 2 - LABEL_GAP;
	}

	private float centreY() {
		return layout.h / 2 + TableLayout.TRICK_RAISE;
	}

	private void drawDeck(DealerPick pick, float t) {
		float lastDealt = pick.dealtBy(), gone = DECK_GONE.progress(t - lastDealt);
		if (gone >= 1) {
			return;
		}
		float in = GATHERING.progress(t - pick.opensAt()), cx = layout.centreX(), cy = centreY(), glow = cw * 3;
		paint.glow(cx - glow / 2, cy - glow / 2, glow, glow, paint.faded(Palette.EMBER, 0.5f * in * (1 - gone)));
		int left = DECK_CARDS - (int) (DECK_CARDS / 2 * MathUtils.clamp((t - pick.gather()) / (lastDealt - pick.gather()), 0, 1));
		float s = (0.3f + 0.7f * in) * (1 - gone);
		paint.batch.setColor(1, 1, 1, in);
		art.sized(cw * s, ch * s).stack(cx, cy, left, 0);
		paint.batch.setColor(Color.WHITE);
	}

	private void drawCard(DealerPick pick, int seat, float t, float sweep) {
		float flight = Ease.OUT.apply(MathUtils.clamp((t - pick.dealtFrom(seat)) / DealerPick.FLIGHT, 0, 1));
		if (flight <= 0) {
			return;
		}
		spot(seat, flight, sweep);
		float turn = MathUtils.clamp((t - pick.turnedFrom(seat)) / DealerPick.FLIP, 0, 1);
		float lift = 1 + FLIGHT_LIFT * MathUtils.sin(MathUtils.PI * flight) + FLIP_LIFT * MathUtils.sin(MathUtils.PI * turn);
		float rot = TILTS[seat % TILTS.length] + (1 - flight) * 360 * SPINS;
		light = pick.landed(t) ? dimming(pick, t) : 1;
		shown = 1 - sweep;
		card(pick, seat, turn, lift * (1 - sweep * 0.6f), rot);
		flash(pick.turnedFrom(seat) + DealerPick.FLIP, t, lift);
	}

	private float dimming(DealerPick pick, float t) {
		return 1 - (1 - DIMMED) * RISING.progress(t - pick.landedAt());
	}

	private void spot(int seat, float flight, float sweep) {
		Vector2 slot = layout.dealSpot(seat);
		float cx = layout.centreX(), cy = centreY();
		float x = cx + (slot.x - cx) * SPREAD, y = cy + (slot.y - cy) * SPREAD;
		float out = flight * (1 - sweep);
		at.set(MathUtils.lerp(cx, x, out), MathUtils.lerp(cy, y, out));
	}

	private void card(DealerPick pick, int seat, float turn, float size, float rot) {
		float w = cw * size, h = ch * size;
		art.sized(w, h).shadow(at.x - w / 2, at.y - h / 2, 4 + 20 * (size - 1), shown);
		paint.batch.setColor(light, light, light, shown);
		art.flip(pick.card(seat), at.x - w / 2, at.y - h / 2, turn, rot);
		paint.batch.setColor(Color.WHITE);
	}

	private void flash(float turnedAt, float t, float lift) {
		float f = FLASH.progress(t - turnedAt);
		if (t < turnedAt || f >= 1) {
			return;
		}
		float g = cw * 2.2f * lift;
		paint.glow(at.x - g / 2, at.y - g / 2, g, g, paint.faded(Palette.GOLD, 0.6f * (1 - f)));
	}

	private void drawWinner(DealerPick pick, float t, float sweep) {
		int seat = pick.dealer();
		float flight = Ease.OUT.apply(MathUtils.clamp((t - pick.dealtFrom(seat)) / DealerPick.FLIGHT, 0, 1));
		if (flight <= 0) {
			return;
		}
		spot(seat, flight, sweep);
		float rise = pick.landed(t) ? RISING.progress(t - pick.landedAt()) * (1 - sweep) : 0;
		at.y += RISE * rise;
		if (rise > 0) {
			float g = cw * 3.4f, pulse = 0.55f + 0.15f * MathUtils.sin(t * 6);
			paint.glow(at.x - g / 2, at.y - g / 2, g, g, paint.faded(Palette.GOLD, pulse * rise));
			burst(t - pick.landedAt());
		}
		float turn = MathUtils.clamp((t - pick.turnedFrom(seat)) / DealerPick.FLIP, 0, 1);
		float lift = 1 + FLIGHT_LIFT * MathUtils.sin(MathUtils.PI * flight) + FLIP_LIFT * MathUtils.sin(MathUtils.PI * turn) + RISEN * rise;
		float rot = (TILTS[seat % TILTS.length] + (1 - flight) * 360 * SPINS) * (1 - rise);
		light = 1;
		shown = 1 - sweep;
		card(pick, seat, turn, lift * (1 - sweep * 0.6f), rot);
		flash(pick.turnedFrom(seat) + DealerPick.FLIP, t, lift);
	}

	private void burst(float since) {
		float b = BURST.progress(since);
		if (b >= 1) {
			return;
		}
		paint.lighting(true);
		for (int i = 0; i < BURST_SPARKS; i++) {
			float angle = i * MathUtils.PI2 / BURST_SPARKS + (i % 3) * 0.2f, r = cw * 0.4f + BURST_REACH * b * (0.7f + 0.3f * (i % 4) / 3f);
			paint.sparkle(at.x + MathUtils.cos(angle) * r, at.y + MathUtils.sin(angle) * r, 8 + (i % 4) * 3, 0.6f + (i % 5) * 0.2f, 1 - b);
		}
		paint.lighting(false);
	}

	private void drawChip(DealerPick pick, float t) {
		float fly = MathUtils.clamp((t - pick.landedAt()) / DealerPick.CHIP_FLIGHT, 0, 1);
		if (!pick.landed(t) || pick.settled(t)) {
			return;
		}
		int dealer = pick.dealer();
		float tx = layout.panelX(dealer) + CHIP_X, ty = layout.panelTop(dealer) - CHIP_Y, eased = Ease.IN.apply(fly);
		float x = MathUtils.lerp(at.x, tx, eased), y = MathUtils.lerp(at.y + ch * 0.3f, ty, eased) + 30 * MathUtils.sin(MathUtils.PI * fly);
		float size = MathUtils.lerp(CHIP, 26, eased), face = size * Math.max(0.05f, Math.abs(MathUtils.cos(CHIP_SPINS * MathUtils.PI * fly)));
		paint.batch.draw(paint.assets.dealerIcon, x - face / 2, y - size / 2, face, size);
	}
}
