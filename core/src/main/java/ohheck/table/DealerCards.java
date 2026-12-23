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
import ohheck.ui.Pulse;

/*
 * The high-card draw for the first dealer (timed by DealerPick): a deck gathers out of a glow in the middle and
 * spins a card out to each seat, the cards turn with a lift, then the dealer's rises in a burst of
 * sparks while the others dim, the dealer's chip flies off it to the placard, and the cards sweep back to the middle.
 */
final class DealerCards {

	private static final float SCALE = 1.1f, SPREAD = 1.3f, SPINS = 1, FLIP_LIFT = 0.18f, FLIGHT_LIFT = 0.25f, DIMMED = 0.45f,
			SWEPT_SHRINK = 0.6f, CARD_LIFT = 4, LIFT_PER_SIZE = 20;
	private static final float DECK_GLOW = 3, DECK_FROM = 0.3f, DECK_GROWS = 0.7f;
	private static final float RISE = 14, RISEN = 0.3f, WINNER_GLOW = 3.4f, BURST_FROM = 0.4f, BURST_REACH = 90;
	private static final float CHIP = 40, CHIP_LANDED = 26, CHIP_X = 40, CHIP_Y = 22, CHIP_ARC = 30, CHIP_SPINS = 3, CHIP_EDGE = 0.05f;
	private static final float LABEL_GAP = 14;
	private static final Pulse WINNER_GLOWS = new Pulse(0.55f, 0.15f, 6);
	private static final int BURST_SPARKS = 18, DECK_CARDS = 12;
	private static final float[] TILTS = { -4, 5, -3, 6 };
	private static final Tween GATHERING = Tween.over(0.35f, Ease.OUT), RISING = Tween.over(0.35f, Ease.OUT),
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
		float in = GATHERING.progress(t - pick.opensAt()), cx = layout.centreX(), cy = centreY(), glow = cw * DECK_GLOW;
		paint.glowAt(cx, cy, glow, paint.faded(Palette.EMBER, 0.5f * in * (1 - gone)));
		int left = DECK_CARDS - (int) (DECK_CARDS / 2 * MathUtils.clamp((t - pick.gather()) / (lastDealt - pick.gather()), 0, 1));
		float s = (DECK_FROM + DECK_GROWS * in) * (1 - gone);
		paint.batch.setColor(1, 1, 1, in);
		art.sized(cw * s, ch * s).stack(cx, cy, left, 0);
		paint.batch.setColor(Color.WHITE);
	}

	private void drawCard(DealerPick pick, int seat, float t, float sweep) {
		float flight = flight(pick, seat, t);
		if (flight <= 0) {
			return;
		}
		spot(seat, flight, sweep);
		float turn = turn(pick, seat, t);
		float lift = lift(flight, turn);
		float rot = tilt(seat, flight);
		light = pick.landed(t) ? dimming(pick, t) : 1;
		shown = 1 - sweep;
		card(pick, seat, turn, lift * (1 - sweep * SWEPT_SHRINK), rot);
	}

	private float flight(DealerPick pick, int seat, float t) {
		return Ease.OUT.apply(MathUtils.clamp((t - pick.dealtFrom(seat)) / DealerPick.FLIGHT, 0, 1));
	}

	private float turn(DealerPick pick, int seat, float t) {
		return MathUtils.clamp((t - pick.turnedFrom(seat)) / DealerPick.FLIP, 0, 1);
	}

	private float lift(float flight, float turn) {
		return 1 + FLIGHT_LIFT * MathUtils.sin(MathUtils.PI * flight) + FLIP_LIFT * MathUtils.sin(MathUtils.PI * turn);
	}

	private float tilt(int seat, float flight) {
		return TILTS[seat % TILTS.length] + (1 - flight) * 360 * SPINS;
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
		art.sized(w, h).shadow(at.x - w / 2, at.y - h / 2, CARD_LIFT + LIFT_PER_SIZE * (size - 1), shown);
		paint.batch.setColor(light, light, light, shown);
		art.flip(pick.card(seat), at.x - w / 2, at.y - h / 2, turn, rot);
		paint.batch.setColor(Color.WHITE);
	}

	private void drawWinner(DealerPick pick, float t, float sweep) {
		int seat = pick.dealer();
		float flight = flight(pick, seat, t);
		if (flight <= 0) {
			return;
		}
		spot(seat, flight, sweep);
		float rise = pick.landed(t) ? RISING.progress(t - pick.landedAt()) * (1 - sweep) : 0;
		at.y += RISE * rise;
		if (rise > 0) {
			riseInSparks(pick, rise, t);
		}
		float turn = turn(pick, seat, t);
		float lift = lift(flight, turn) + RISEN * rise;
		float rot = tilt(seat, flight) * (1 - rise);
		light = 1;
		shown = 1 - sweep;
		card(pick, seat, turn, lift * (1 - sweep * SWEPT_SHRINK), rot);
	}

	private void riseInSparks(DealerPick pick, float rise, float t) {
		paint.glowAt(at.x, at.y, cw * WINNER_GLOW, paint.faded(Palette.GOLD, WINNER_GLOWS.at(t) * rise));
		burst(t - pick.landedAt());
	}

	private void burst(float since) {
		float b = BURST.progress(since);
		if (b >= 1) {
			return;
		}
		paint.lighting(true);
		for (int i = 0; i < BURST_SPARKS; i++) {
			float angle = i * MathUtils.PI2 / BURST_SPARKS + (i % 3) * 0.2f, r = cw * BURST_FROM + BURST_REACH * b * (0.7f + 0.3f * (i % 4) / 3f);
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
		float x = MathUtils.lerp(at.x, tx, eased), y = MathUtils.lerp(at.y + ch * 0.3f, ty, eased) + CHIP_ARC * MathUtils.sin(MathUtils.PI * fly);
		float size = MathUtils.lerp(CHIP, CHIP_LANDED, eased), face = size * Math.max(CHIP_EDGE, Math.abs(MathUtils.cos(CHIP_SPINS * MathUtils.PI * fly)));
		paint.centred(paint.assets.dealerIcon, x, y, face, size);
	}
}
