package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.fx.Sparks;
import ohheck.parley.Parley;
import ohheck.rules.Card;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * Draws a parley's sudden death (SuddenDeath) on a cleared, darkened table: three places, a light on whichever card is
 * next, and the deck, with a ghost of a card showing the way across until you take one.
 */
final class SuddenDeathView {

	private static final float MIDDLE = 541, TITLE_Y = 436, NAME_RISE = 26, DRAG_RISE = 38, NEED_Y = 112, ODDS_Y = 78, DARK = 0.72f;
	private static final int DECKED = 12, WIN_SPARKS = 120;
	private static final float SPOT = 460, SPOT_LIGHT = 0.3f, LIFT = 14, RIM = 0.8f, LOST_SHADE = 0.4f;
	private static final Tween SLAMS = Tween.over(0.3f, Ease.IN), DIMS = Tween.over(0.5f, Ease.SMOOTH), READS = Tween.over(0.4f, Ease.OUT),
			GHOST = Tween.over(1.1f, Ease.SMOOTH).after(0.9f);
	private static final float TITLE = 2.4f, SLAMS_FROM = 1.8f, GHOST_EVERY = 2.4f, GHOST_ALPHA = 0.45f, RED_EDGES = 0.6f;

	private final Painter paint;
	private final SpriteBatch batch;
	private final Sparks sparks = new Sparks();
	private SuddenDeath burstFor;
	private float time;

	SuddenDeathView(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
	}

	void update(SuddenDeath d, float dt) {
		time += dt;
		sparks.step(dt);
		if (d != null && d.told() && d.winner == Parley.YOU && burstFor != d) {
			burstFor = d;
			sparks.burst(Painter.midX(SuddenDeath.YOUR_PLACE), Painter.midY(SuddenDeath.YOUR_PLACE), WIN_SPARKS);
		}
	}

	void dim(SuddenDeath d, float w, float h) {
		float in = d.step() == SuddenDeath.Step.HOUSE ? DIMS.progress(d.stepFor()) : 1;
		paint.shade(w, h, Color.BLACK, DARK * in);
		if (d.told() && d.winner == Parley.HIM) {
			paint.edgeGlow(Palette.RED, RED_EDGES * Math.max(0, 1 - d.stepFor()), w, h);
		}
	}

	void draw(SuddenDeath d) {
		title(d);
		spotlight(d);
		place(SuddenDeath.HIS_PLACE, d.rival, d, Parley.HIM);
		place(SuddenDeath.HOUSE_PLACE, "House", d, Parley.NOBODY);
		place(SuddenDeath.YOUR_PLACE, "You", d, Parley.YOU);
		deck(d);
		dealt(d, SuddenDeath.Step.HOUSE, d.house, SuddenDeath.HOUSE_PLACE);
		dealt(d, SuddenDeath.Step.HIS, d.his, SuddenDeath.HIS_PLACE);
		if (d.yoursOnTheMove()) {
			Vector2 at = d.yoursAt();
			card(d, d.yours, paint.box(at.x, at.y, SuddenDeath.DECK.width, SuddenDeath.DECK.height), d.yoursTurned(), d.holding() ? LIFT : 0);
		}
		sparks.draw(batch, paint.assets.glow);
		words(d);
	}

	private void title(SuddenDeath d) {
		float in = d.step() == SuddenDeath.Step.HOUSE ? SLAMS.progress(d.stepFor()) : 1;
		paint.centred(paint.serif(TITLE * Ease.lerp(SLAMS_FROM, 1, in), Palette.GOLD_LIGHT, in), "Sudden death", MIDDLE, TITLE_Y);
	}

	private void spotlight(SuddenDeath d) {
		Rectangle on = switch (d.step()) {
		case HOUSE -> SuddenDeath.HOUSE_PLACE;
		case HIS -> SuddenDeath.HIS_PLACE;
		case YOURS -> d.holding() ? SuddenDeath.YOUR_PLACE : SuddenDeath.DECK;
		case HOLDING, TOLD -> d.told() && d.winner == Parley.HIM ? SuddenDeath.HIS_PLACE : SuddenDeath.YOUR_PLACE;
		};
		paint.glowAt(Painter.midX(on), Painter.midY(on), SPOT, paint.faded(Palette.LAMP, SPOT_LIGHT + 0.05f * MathUtils.sin(time * 5)));
	}

	private void place(Rectangle r, String name, SuddenDeath d, int seat) {
		batch.setColor(1, 1, 1, 0.6f);
		batch.draw(paint.assets.cardSlot, r.x, r.y, r.width, r.height);
		batch.setColor(Color.WHITE);
		boolean won = d.told() && d.winner == seat && seat != Parley.NOBODY;
		paint.centred(paint.ui(1.2f, won ? Palette.GOLD_LIGHT : Palette.MUTED), name, Painter.midX(r), r.y + r.height + NAME_RISE);
		if (seat == Parley.YOU && d.step() == SuddenDeath.Step.YOURS) {
			paint.highlight(r, 0.45f + 0.35f * MathUtils.sin(time * 4));
		}
	}

	private void deck(SuddenDeath d) {
		Rectangle r = SuddenDeath.DECK;
		paint.art.sized(r.width, r.height).stack(Painter.midX(r), Painter.midY(r), DECKED, 0);
		if (d.step() != SuddenDeath.Step.YOURS || d.yoursOnTheMove()) {
			return;
		}
		paint.aura(r, Palette.GOLD, time, 1);
		paint.centred(paint.ui(1.2f, Palette.GOLD_LIGHT), "Drag a card across", Painter.midX(r), r.y + r.height + DRAG_RISE);
		float t = d.stepFor() % GHOST_EVERY, across = GHOST.progress(t);
		batch.setColor(1, 1, 1, GHOST_ALPHA * MathUtils.sin(GHOST.raw(t) * MathUtils.PI));
		paint.art.sized(r.width, r.height).back(Ease.lerp(Painter.midX(r), Painter.midX(SuddenDeath.YOUR_PLACE), across), Painter.midY(r), 0);
		batch.setColor(Color.WHITE);
	}

	private void dealt(SuddenDeath d, SuddenDeath.Step when, Card c, Rectangle to) {
		int since = d.step().compareTo(when);
		if (since < 0 || since == 0 && d.stepFor() < SuddenDeath.COMES.start()) {
			return;
		}
		float t = since == 0 ? d.stepFor() : SuddenDeath.Step.HIS.length, x = SuddenDeath.COMES.value(t, SuddenDeath.DECK.x, to.x);
		card(d, c, paint.box(x, to.y, to.width, to.height), SuddenDeath.TURNS.progress(t), LIFT * (1 - SuddenDeath.COMES.progress(t)));
	}

	private void card(SuddenDeath d, Card c, Rectangle r, float turned, float lift) {
		boolean decided = d.told() && d.winner != Parley.NOBODY, won = decided && c == (d.winner == Parley.YOU ? d.yours : d.his);
		float shade = decided && !won && c != d.house ? LOST_SHADE : 1, x = r.x, y = r.y, w = r.width, h = r.height;
		paint.art.sized(w, h).shadow(x, y, lift);
		if (won) {
			paint.glowAt(x + w / 2, y + h / 2, w * 2, h * 1.7f, paint.faded(Palette.EMBER, 0.6f));
		}
		batch.setColor(shade, shade, shade, 1);
		paint.art.sized(w, h).flip(c, x, y, turned);
		batch.setColor(Color.WHITE);
		if (won) {
			paint.highlight(paint.box(x, y, w, h), RIM);
		}
	}

	private void words(SuddenDeath d) {
		float in = READS.progress(d.stepFor());
		switch (d.step()) {
		case HOUSE, HIS -> line("Follow the house's suit, or have the higher card.", NEED_Y, Palette.CREAM, 1);
		case YOURS, HOLDING -> {
			float read = d.step() == SuddenDeath.Step.YOURS ? in : 1;
			line(d.need, NEED_Y, Palette.GOLD_LIGHT, read);
			line(d.odds, ODDS_Y, Palette.CREAM, read);
		}
		case TOLD -> line(d.outcome, NEED_Y, Palette.GOLD_LIGHT, in);
		}
	}

	private void line(String s, float y, Color c, float alpha) {
		paint.centred(paint.ui(1.5f, c, alpha), s, MIDDLE, y);
	}
}
