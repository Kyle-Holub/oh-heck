package ohheck.screens;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Glide;
import ohheck.anim.Tween;
import ohheck.campaign.Cosmetic.Part;
import ohheck.campaign.Cosmetic;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.platform.Settings;
import ohheck.rules.Card;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The looks you've won, tried on a table: a hand in your card faces, the other cards in your card back, and your felt across the
 * whole screen. The slots on the left pick which of the three the tray along the bottom offers; a tap there puts a look on,
 * and one not yet won shakes its padlock. The table is set and cleared by the time it is drawn at (set), its cards tumbling in
 * from loose spots. A deck is read in the background, so the hand changes a moment after the tap.
 */
final class CollectionView {

	static final float SET_BY = 0.9f;
	private static final Cosmetic[] ALL = Cosmetic.values();
	private static final List<Card> HAND = Card.list("KH JH 8H KC QC 9S AD");
	private static final int HIDDEN_CARDS = 5;
	private static final float LOOSE_W = 60, LOOSE_TILT = 150, TUMBLE = 0.6f, FIRST = 0.1f, EACH = 0.03f;
	private static final Tween SLIDE = Tween.over(0.5f, Ease.OUT).after(0.3f);
	private static final float HAND_W = 109, HAND_PITCH = 85, HAND_Y = 219, HAND_TILT = 1.6f, HIDDEN_W = 73, HIDDEN_PITCH = 27, HIDDEN_Y = 361;
	private static final float SLOT_X = 24, SLOT_W = 100, SLOT_H = 83, SLOT_GAP = 8, SLOTS_ROOM = 140, DECK_ROOM = 90;
	private static final float SLOT_CARD = 66, SLOT_FELT = 45;
	private static final float DECK_W = 59, DECK_H = 48, DECK_X = 28, DECK_Y = 152, MINI_W = 8, MINI_H = 12, MINI_GAP = 3;
	private static final int MINI_COLUMNS = 4, MINI_ROWS = 2;
	private static final float TRAY_H = 131, SAMPLE_W = 137, SAMPLE_H = 117, SAMPLE_CARD = 93, SAMPLE_APART = 17, SAMPLE_TILT = 7, SAMPLE_FELT = 82;
	private static final float FELT_SHAPE = 1.45f, CLOTH_LIT = 0.8f, RIM_W = 2, LOCK = 40;
	private static final Color RIM = new Color(0.72f, 0.54f, 0.24f, 1f), LOCKED = new Color(0.38f, 0.35f, 0.34f, 1f), TRAY = new Color(0.04f, 0.024f, 0.016f, 0.78f);
	private static final Tween POP = Tween.over(0.4f, Ease.OUT), SHAKE = Tween.over(0.4f, Ease.LINEAR), FELT_CHANGE = Tween.over(0.55f, Ease.SMOOTH);
	private static final float POP_SIZE = 0.12f, SHAKE_FAR = 7, SHAKE_TURNS = 3, LONG_AGO = -10;
	private static final int SPARKS = 40;

	private final Painter paint;
	private final GameHost game;
	private final List<Slot> slots = new ArrayList<Slot>();
	private final List<Rectangle> samples = new ArrayList<Rectangle>();
	private final List<CardFlight> hand = new ArrayList<CardFlight>(), hidden = new ArrayList<CardFlight>();
	private final Rectangle place = new Rectangle(), tray = new Rectangle(), marker = new Rectangle(), deckButton = new Rectangle();
	private final Glide marked = new Glide(Tween.over(0.3f, Ease.OUT), 0);
	private final Sparks sparks = new Sparks();
	private final Vector2 screen = new Vector2();
	private Slot open;
	private Cosmetic feltBefore = Cosmetic.CLASSIC, feltNow = Cosmetic.CLASSIC;
	private int refused;
	private float clock, changedAt = LONG_AGO, feltChangedAt = LONG_AGO, refusedAt = LONG_AGO;
	private boolean changing;

	private static final class Slot {
		final Part part;
		final Supplier<Cosmetic> worn;
		final Consumer<Cosmetic> wear;
		final Rectangle at = new Rectangle();

		Slot(Part part, Supplier<Cosmetic> worn, Consumer<Cosmetic> wear) {
			this.part = part;
			this.worn = worn;
			this.wear = wear;
		}
	}

	CollectionView(Painter paint, GameHost game) {
		this.paint = paint;
		this.game = game;
		Settings s = game.settings();
		slots.add(new Slot(Part.FACES, s::cardFaces, s::setCardFaces));
		slots.add(new Slot(Part.BACK, s::cardBack, s::setCardBack));
		slots.add(new Slot(Part.FELT, s::felt, s::setFelt));
		open = slots.get(0);
		for (int i = 0; i < ALL.length; i++) {
			samples.add(new Rectangle());
		}
		Random rng = GameOptions.random(game.options().seed, 0xC011L);
		for (int i = 0; i < HAND.size(); i++) {
			hand.add(loose(rng, i));
		}
		for (int i = 0; i < HIDDEN_CARDS; i++) {
			hidden.add(loose(rng, i));
		}
	}

	private static CardFlight loose(Random rng, int i) {
		Vector2 from = new Vector2(rng.nextFloat(), rng.nextFloat());
		return new CardFlight(from, LOOSE_W, (rng.nextFloat() * 2 - 1) * LOOSE_TILT, Tween.over(TUMBLE, Ease.OUT).after(FIRST + i * EACH));
	}

	void show() {
		paint.assets.dress(game.settings());
		feltNow = game.settings().felt();
		feltBefore = feltNow;
		changing = false;
		openSlot(slots.get(0));
	}

	private void openSlot(Slot s) {
		open = s;
		marked.snapTo(s.worn.get().ordinal());
	}

	void unlockAll(boolean on) {
		Settings s = game.settings();
		s.setAllLooks(on);
		if (!on) {
			for (Slot slot : slots) {
				slot.wear.accept(Cosmetic.CLASSIC);
			}
			change();
		}
	}

	private boolean owned(Cosmetic look) {
		return game.settings().allLooks() || look.owned(open.part, game.records().campaign());
	}

	private void change() {
		paint.assets.prepareLook(game.settings().cardFaces());
		marked.send(open.worn.get().ordinal());
		changing = true;
	}

	void update(float dt) {
		clock += dt;
		marked.update(dt);
		sparks.step(dt);
		paint.assets.prepareSamples();
		if (changing && paint.assets.facesReady(game.settings().cardFaces())) {
			changing = false;
			putOn();
		}
	}

	private void putOn() {
		Settings s = game.settings();
		paint.assets.dress(s);
		if (s.felt() == feltNow) {
			changedAt = clock;
		} else {
			feltBefore = feltNow;
			feltNow = s.felt();
			feltChangedAt = clock;
		}
	}

	void drawFelt(float w, float h) {
		paint.batch.draw(paint.assets.feltOf(feltBefore), 0, 0, w, h);
		paint.batch.setColor(1, 1, 1, FELT_CHANGE.progress(clock - feltChangedAt));
		paint.batch.draw(paint.assets.feltOf(feltNow), 0, 0, w, h);
		paint.batch.setColor(Color.WHITE);
	}

	void draw(float w, float h, float set) {
		if (set <= 0) {
			return;
		}
		screen.set(w, h);
		drawTable(set);
		float in = SLIDE.progress(set);
		drawSlots(h, in);
		drawDeckButton(w, in);
		drawTray(w, in);
		sparks.draw(paint.batch, paint.assets.glow);
	}

	private void drawTable(float set) {
		float room = screen.x - SLOTS_ROOM - DECK_ROOM, cx = SLOTS_ROOM + room / 2;
		float pitch = Math.min(HAND_PITCH, (room - HAND_W) / (HAND.size() - 1));
		for (int i = 0; i < hidden.size(); i++) {
			placeCard(cx + (i - (hidden.size() - 1) / 2f) * HIDDEN_PITCH, HIDDEN_Y, HIDDEN_W);
			drawCard(hidden.get(i).towards(place, 0, set, screen), paint.assets.back());
		}
		for (int i = 0; i < hand.size(); i++) {
			float from = i - (hand.size() - 1) / 2f;
			placeCard(cx + from * pitch, HAND_Y, HAND_W);
			drawCard(hand.get(i).towards(place, -from * HAND_TILT, set, screen), paint.assets.face(HAND.get(i)));
		}
	}

	private void placeCard(float cx, float cy, float width) {
		float cw = width * (1 + POP_SIZE * (1 - POP.progress(clock - changedAt))), ch = cw * CardFlight.SHAPE;
		Painter.centred(place, cx, cy - ch / 2, cw, ch);
	}

	private void drawCard(CardFlight flight, TextureRegion card) {
		flight.shadow(paint).draw(paint, card);
	}

	private void drawSlots(float h, float in) {
		float top = h - MenuChrome.HEADER_H;
		for (int i = 0; i < slots.size(); i++) {
			Slot s = slots.get(i);
			s.at.set(SLOT_X - (SLOT_X + SLOT_W) * (1 - in), top - (i + 1) * (SLOT_H + SLOT_GAP), SLOT_W, SLOT_H);
			paint.pressable(s.at);
			paint.frame(paint.assets.buttonAlt, s.at.x, s.at.y, s.at.width, s.at.height);
			if (s == open) {
				paint.highlight(s.at, 1);
			}
			float cx = Painter.midX(s.at), cy = Painter.midY(s.at);
			switch (s.part) {
			case FACES -> drawLook(paint.assets.kingOf(s.worn.get()), cx, cy, SLOT_CARD, 0);
			case BACK -> drawLook(paint.assets.backOf(s.worn.get()), cx, cy, SLOT_CARD, 0);
			case FELT -> drawCloth(s.worn.get(), cx, cy, SLOT_FELT);
			}
		}
	}

	private void drawDeckButton(float w, float in) {
		deckButton.set(w - (DECK_X + DECK_W) * in, DECK_Y, DECK_W, DECK_H);
		paint.pressable(deckButton);
		paint.frame(paint.assets.buttonAlt, deckButton.x, deckButton.y, DECK_W, DECK_H);
		float left = Painter.midX(deckButton) - (MINI_COLUMNS * (MINI_W + MINI_GAP) - MINI_GAP) / 2;
		float bottom = Painter.midY(deckButton) - (MINI_ROWS * (MINI_H + MINI_GAP) - MINI_GAP) / 2;
		for (int i = 0; i < MINI_COLUMNS * MINI_ROWS; i++) {
			int row = i / MINI_COLUMNS, column = i % MINI_COLUMNS;
			paint.rect(left + column * (MINI_W + MINI_GAP), bottom + row * (MINI_H + MINI_GAP), MINI_W, MINI_H, Palette.GOLD);
		}
	}

	private void drawTray(float w, float in) {
		float pitch = w / ALL.length, width = Math.min(SAMPLE_W, pitch - SLOT_GAP);
		tray.set(0, -TRAY_H * (1 - in), w, TRAY_H);
		paint.rect(0, tray.y, w, TRAY_H, TRAY);
		paint.rect(0, tray.y + TRAY_H, w, 1, RIM);
		float y = tray.y + (TRAY_H - SAMPLE_H) / 2;
		for (int i = 0; i < ALL.length; i++) {
			Painter.centred(samples.get(i), (i + 0.5f) * pitch, y, width, SAMPLE_H);
			drawSample(i);
		}
		paint.highlight(Painter.centred(marker, (marked.value() + 0.5f) * pitch, y, width, SAMPLE_H), 1);
	}

	private void drawSample(int i) {
		Rectangle at = samples.get(i);
		boolean has = owned(ALL[i]);
		float cx = Painter.midX(at) + (i == refused ? shaken() : 0), cy = Painter.midY(at);
		paint.batch.setColor(has ? Color.WHITE : LOCKED);
		switch (open.part) {
		case FACES -> {
			drawLook(paint.assets.queenOf(ALL[i]), cx - SAMPLE_APART, cy, SAMPLE_CARD, SAMPLE_TILT);
			drawLook(paint.assets.kingOf(ALL[i]), cx + SAMPLE_APART, cy, SAMPLE_CARD, -SAMPLE_TILT);
		}
		case BACK -> drawLook(paint.assets.backOf(ALL[i]), cx, cy, SAMPLE_CARD, 0);
		case FELT -> drawCloth(ALL[i], cx, cy, SAMPLE_FELT);
		}
		paint.batch.setColor(Color.WHITE);
		if (!has) {
			paint.centred(paint.assets.padlock, cx, cy, LOCK);
		}
	}

	private float shaken() {
		float p = SHAKE.progress(clock - refusedAt);
		return SHAKE_FAR * (1 - p) * MathUtils.sin(p * SHAKE_TURNS * MathUtils.PI2);
	}

	private void drawLook(Texture card, float cx, float cy, float height, float tilt) {
		float cw = height / CardFlight.SHAPE;
		paint.turned(card, Painter.centred(place, cx, cy - height / 2, cw, height), tilt);
	}

	private void drawCloth(Cosmetic look, float cx, float cy, float height) {
		Texture t = paint.assets.feltOf(look);
		float cw = height * FELT_SHAPE, x = cx - cw / 2, y = cy - height / 2;
		float shade = paint.batch.getColor().r;
		paint.rect(x - RIM_W, y - RIM_W, cw + 2 * RIM_W, height + 2 * RIM_W, RIM);
		paint.batch.setColor(shade, shade, shade, 1);
		middleOf(t, place.set(x, y, cw, height));
		paint.lighting(true);
		paint.batch.setColor(shade, shade, shade, CLOTH_LIT);
		middleOf(t, place);
		paint.lighting(false);
	}

	private void middleOf(Texture t, Rectangle area) {
		int srcH = t.getHeight() / 2, srcW = Math.round(srcH * FELT_SHAPE);
		paint.batch.draw(t, area.x, area.y, area.width, area.height, (t.getWidth() - srcW) / 2, (t.getHeight() - srcH) / 2, srcW, srcH, false, false);
	}

	boolean opensDeck(float x, float y) {
		return deckButton.contains(x, y);
	}

	void tap(float x, float y) {
		for (Slot s : slots) {
			if (s.at.contains(x, y)) {
				openSlot(s);
			}
		}
		for (int i = 0; i < ALL.length; i++) {
			if (samples.get(i).contains(x, y)) {
				choose(i);
			}
		}
	}

	private void choose(int i) {
		if (!owned(ALL[i])) {
			refused = i;
			refusedAt = clock;
			game.audio().play(Audio.Effect.TANKARD);
		} else if (open.worn.get() != ALL[i]) {
			open.wear.accept(ALL[i]);
			change();
			sparks.burst(Painter.midX(samples.get(i)), Painter.midY(samples.get(i)), SPARKS);
			game.audio().play(Audio.Effect.MEDAL, 0.6f);
		}
	}
}
