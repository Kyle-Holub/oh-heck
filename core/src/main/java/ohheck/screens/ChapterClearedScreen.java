package ohheck.screens;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Phases;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic.Part;
import ohheck.campaign.Cosmetic;
import ohheck.fx.Fireworks;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.ui.BaseScreen;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The fanfare for clearing a chapter, or for a seal that unlocked part of a chapter's look: fireworks and a title, then each prize lies face down and
 * is turned over in turn, shaking as the room dims, bursting into light and flipping to show what was won: whatever parts of the chapter's look
 * the duel's seal unlocked, and the champion's badge. Parts still to win lie face down beside them, dimmed, with the
 * seals each needs. Once all are shown the new parts are put on. A tap hurries the
 * next prize along. Its sparks and fireworks are in the chapter's own colour, whatever felt is on.
 */
public class ChapterClearedScreen extends BaseScreen {

	private static final float INTRO = 1.4f, CARD_W = 130, CARD_H = CARD_W * 98 / 73, CARD_GAP = 40, NAME_GAP = 36, NAME_SIZE = 1.3f, POP = 0.22f;
	private static final float BUTTON_W = 190, BUTTON_H = 44;
	private static final float SHAKE_LEN = 0.9f, FLASH_LEN = 0.15f, FLIP_LEN = 0.35f, HOLD_LEN = 0.9f, FLIP_AT = SHAKE_LEN + FLASH_LEN;
	private static final float BADGE_TURNS = 5, GLINT_LEN = 0.5f;
	private static final Phases PRIZE = new Phases(SHAKE_LEN, FLASH_LEN, FLIP_LEN, HOLD_LEN);
	private static final int WAITING = -1, SHAKE = 0, FLASH = 1, FLIP = 2;
	private static final float LIT_FROM = 0.4f, LIT_RISE = 0.6f, LIT_FADE = 0.6f, POP_SETTLE = 0.3f, LABEL_IN = 0.3f;
	private static final float WOBBLE = 7f, WOBBLE_SPEED = 38f, WOBBLE_TILT = -0.6f, MIN_EDGE = 0.02f;
	private static final Tween TITLE_IN = Tween.over(0.6f, Ease.OUT), BUTTONS_IN = Tween.over(0.4f, Ease.OUT);
	private static final Color GLOW = new Color(1f, 0.8f, 0.4f, 0.36f), LIGHT = new Color(1f, 0.95f, 0.84f, 1f);
	private static final float LIGHT_LEN = 0.55f, DIM_PEAK = 0.5f, DIM_RELEASE = 0.3f, RAYS = 7, RAY_SPIN = 28, LOCKED_LIGHT = 0.6f;

	private record Prize(String kind, String name, Texture face, boolean felt) {
	}

	private final CardArt art;
	private final Fireworks fireworks = new Fireworks();
	private final Sparks sparks = new Sparks();
	private final List<Prize> prizes = new ArrayList<Prize>(), stillLocked = new ArrayList<Prize>();
	private final Rectangle continueButton = new Rectangle();
	private Cosmetic look;
	private Texture badge;
	private final Set<Part> unlocked = EnumSet.noneOf(Part.class);
	private String title = "", beaten = "", lookLine = "";
	private final Reveal reveal = new Reveal();
	private float time, pitch;
	private int flipped;
	private boolean finale;

	public ChapterClearedScreen(GameHost game) {
		super(game);
		art = paint.art;
	}

	public void open(Chapter c) {
		Campaign progress = game.records().campaign();
		Set<Part> parts = EnumSet.noneOf(Part.class);
		for (Part part : Part.values()) {
			if (Cosmetic.of(c).owned(part, progress)) {
				parts.add(part);
			}
		}
		lookPrizes(c, parts);
		badge = assets.championBadge(c);
		prizes.add(new Prize("NEW BADGE", "Beat " + c.champion().name, badge, false));
		spacePrizes();
		title = "Chapter " + c.numeral() + " cleared!";
		beaten = "You beat " + c.champion().name + ", the " + c.mode.label + " champion";
		lookLine = worn(parts.size());
		if (!stillLocked.isEmpty()) {
			lookLine = progress.seals(c) + " of " + progress.maxSeals(c) + " seals won. The next look unlocks at " + nextLookAt(progress) + ".";
		}
	}

	private int nextLookAt(Campaign progress) {
		int at = Integer.MAX_VALUE;
		for (Part part : Part.values()) {
			if (!look.owned(part, progress)) {
				at = Math.min(at, part.seals);
			}
		}
		return at;
	}

	private static String worn(int looks) {
		return looks == 1 ? "Your new look is on. Change it in the Hall of Fame." : "Your new looks are on. Change them in the Hall of Fame.";
	}

	public void openUnlocks(Chapter c, Set<Part> parts) {
		lookPrizes(c, parts);
		title = parts.size() == 1 ? "A new look!" : "New looks!";
		beaten = game.records().campaign().seals(c) + " of " + game.records().campaign().maxSeals(c) + " seals won in Chapter " + c.numeral();
		lookLine = worn(parts.size());
		spacePrizes();
	}

	private void spacePrizes() {
		pitch = CARD_W + CARD_GAP;
		for (Prize p : allPrizes()) {
			paint.glyphs.setText(paint.serif(NAME_SIZE), p.name);
			pitch = Math.max(pitch, paint.glyphs.width + NAME_GAP);
		}
	}

	private List<Prize> allPrizes() {
		List<Prize> all = new ArrayList<Prize>(prizes);
		all.addAll(stillLocked);
		return all;
	}

	private void lookPrizes(Chapter c, Set<Part> parts) {
		look = Cosmetic.of(c);
		unlocked.clear();
		unlocked.addAll(parts);
		prizes.clear();
		stillLocked.clear();
		Campaign progress = game.records().campaign();
		for (Part part : Part.values()) {
			if (!look.owned(part, progress)) {
				stillLocked.add(new Prize(part.label.toUpperCase(Locale.US), "At " + part.seals + " seals", assets.lockedCard, false));
			}
		}
		if (parts.contains(Part.FELT)) {
			prizes.add(new Prize("NEW TABLE FELT", look.label, assets.feltOf(look), true));
		}
		if (parts.contains(Part.BACK)) {
			prizes.add(new Prize("NEW CARD BACK", look.label, assets.backOf(look), false));
		}
		if (parts.contains(Part.FACES)) {
			prizes.add(new Prize("NEW CARD FACES", look.facesLabel() + "'s deck", assets.kingOf(look), false));
		}
		time = 0;
		flipped = 0;
		finale = false;
	}

	private float revealT() {
		return time - INTRO;
	}

	private float doneAt() {
		return INTRO + prizes.size() * PRIZE.length();
	}

	private boolean revealed() {
		return time >= doneAt();
	}

	@Override
	public void show() {
		super.show();
		Color.rgb888ToColor(Palette.SPARKLE, look.sparkle);
		fireworks.show(w, h);
		game.audio().play(Audio.Effect.WIN);
	}

	@Override
	public void hide() {
		super.hide();
		game.assets().dress(game.settings());
	}

	@Override
	protected void update(float dt) {
		shownFor += dt;
		time += dt;
		fireworks.update(dt);
		sparks.step(dt);
		while (flipped < prizes.size() && revealT() >= flipped * PRIZE.length() + FLIP_AT + FLIP_LEN / 2) {
			sparks.burst(slotX(flipped), cardY() + CARD_H / 2, 90);
			game.audio().play(prizes.get(flipped).face == badge ? Audio.Effect.MEDAL : Audio.Effect.PLAY_CARD);
			flipped++;
		}
		if (revealed() && !finale) {
			finale = true;
			if (unlocked.contains(Part.BACK)) {
				game.settings().setCardBack(look);
			}
			if (unlocked.contains(Part.FACES)) {
				game.settings().setCardFaces(look);
			}
			if (unlocked.contains(Part.FELT)) {
				game.settings().setFelt(look);
			}
			game.assets().dress(game.settings());
			Color.rgb888ToColor(Palette.SPARKLE, look.sparkle);
			fireworks.show(w, h);
			game.audio().play(Audio.Effect.WIN);
		}
	}

	@Override
	public boolean animating() {
		return !revealed() || fireworks.active() || sparks.active() || BUTTONS_IN.active(time - doneAt());
	}

	private float slotX(int i) {
		return w / 2 + (i - (prizes.size() + stillLocked.size() - 1) / 2f) * pitch;
	}

	private float cardY() {
		return h / 2 - 10 - CARD_H / 2;
	}

	@Override
	protected void draw() {
		begin(Palette.BG);
		batch.draw(assets.table, 0, 0, w, h);
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		fireworks.draw(batch, assets.glow);
		float a = TITLE_IN.progress(time);
		paint.centred(paint.serif(2.4f + (1 - a) * 1.2f, Palette.GOLD_LIGHT, a), title, w / 2, h - 34);
		paint.centred(paint.ui(1.1f, Palette.CREAM, a), beaten, w / 2, h - 92);
		drawDim();
		for (int i = 0; i < prizes.size(); i++) {
			drawPrize(i);
		}
		for (int i = 0; i < stillLocked.size(); i++) {
			drawLocked(stillLocked.get(i), slotX(prizes.size() + i), a);
		}
		sparks.draw(batch, assets.glow);
		drawLight();
		drawButtons();
		batch.end();
	}

	private void drawPrize(int i) {
		Prize p = prizes.get(i);
		Reveal r = reveal.at(revealT() - i * PRIZE.length());
		float cx = slotX(i), y = cardY(), cy = y + CARD_H / 2;
		float cw = CARD_W * (1 + r.pop), ch = CARD_H * (1 + r.pop);
		if (r.lit > 0) {
			glow(cx, cy, cw, ch, r.lit);
		}
		art.sized(cw, ch).shadow(cx - cw / 2, cy - ch / 2, 6);
		boolean isBadge = p.face == badge;
		float turns = isBadge ? BADGE_TURNS : 1, fw = cw * Math.max(MIN_EDGE, Math.abs(MathUtils.cos(r.flip * turns * MathUtils.PI)));
		if (r.flip < 0.5f / turns) {
			batch.draw(assets.back(), cx - fw / 2 + r.wobble, cy - ch / 2, fw / 2, ch / 2, fw, ch, 1, 1, r.wobble * WOBBLE_TILT);
		} else {
			drawFace(p, cx - fw / 2, cy - ch / 2, fw, ch);
		}
		if (isBadge && r.turned() && r.into < GLINT_LEN) {
			glint(cx, cy, cw, ch, r.into / GLINT_LEN);
		}
		if (r.flip >= 1) {
			float la = Math.min(1, r.into / LABEL_IN + (r.turned() ? 1 : 0));
			paint.centred(paint.ui(0.85f, Palette.GOLD, la), p.kind, cx, y - 14);
			paint.centred(paint.serif(NAME_SIZE, Palette.GOLD_LIGHT, la), p.name, cx, y - 40);
		}
	}

	private void drawLocked(Prize p, float cx, float alpha) {
		float y = cardY();
		art.sized(CARD_W, CARD_H).shadow(cx - CARD_W / 2, y, 6);
		batch.setColor(LOCKED_LIGHT, LOCKED_LIGHT, LOCKED_LIGHT, alpha);
		batch.draw(p.face, cx - CARD_W / 2, y, CARD_W, CARD_H);
		batch.setColor(Color.WHITE);
		paint.centred(paint.ui(0.85f, Palette.MUTED, alpha), p.kind, cx, y - 14);
		paint.centred(paint.serif(NAME_SIZE, Palette.GOLD, alpha), p.name, cx, y - 40);
	}

	private static final class Reveal {
		private int phase;
		private float into, flip, pop, lit, wobble;

		Reveal at(float t) {
			phase = t < 0 ? WAITING : PRIZE.at(t);
			into = t < 0 ? 0 : PRIZE.into(t);
			flip = 0;
			pop = 0;
			lit = 0;
			wobble = 0;
			switch (phase) {
			case WAITING -> {
			}
			case SHAKE -> shaking();
			case FLASH -> {
				pop = POP;
				lit = 1;
			}
			case FLIP -> {
				flip = Ease.SMOOTH.apply(into / FLIP_LEN);
				pop = POP * (1 - flip * 0.5f);
				lit = LIT_FROM;
			}
			default -> {
				flip = 1;
				pop = POP * 0.5f * (1 - Math.min(1, into / POP_SETTLE));
				lit = Math.max(0, 1 - into / LIT_FADE);
			}
			}
			return this;
		}

		private void shaking() {
			float shake = into / SHAKE_LEN;
			pop = shake * POP;
			lit = LIT_FROM + shake * LIT_RISE;
			wobble = MathUtils.sin(into * WOBBLE_SPEED) * WOBBLE * shake;
		}

		boolean turned() {
			return phase > FLIP;
		}
	}

	private void drawFace(Prize p, float x, float y, float fw, float fh) {
		if (p.felt) {
			batch.draw(assets.campaignFace, x, y, fw, fh);
			float in = fw * 0.08f;
			x += in;
			y += in;
			fw -= 2 * in;
			fh -= 2 * in;
			int sw = p.face.getWidth() / 3, sh = sw * 98 / 73;
			batch.draw(p.face, x, y, fw, fh, (p.face.getWidth() - sw) / 2, (p.face.getHeight() - sh) / 2, sw, sh, false, false);
		} else if (p.face == badge) {
			batch.draw(assets.campaignFace, x, y, fw, fh);
			float s = Math.min(fw, fh) * 0.62f;
			batch.draw(badge, x + fw / 2 - s / 2, y + fh / 2 - s / 2, s, s);
		} else {
			batch.draw(p.face, x, y, fw, fh);
		}
	}

	private void glint(float cx, float cy, float cw, float ch, float p) {
		float gx = cx - cw / 2 + cw * p, gw = cw * 0.35f;
		paint.glow(gx - gw / 2, cy - ch / 2, gw, ch, paint.faded(Palette.LAMP, 0.7f * MathUtils.sin(p * MathUtils.PI)));
	}

	private void glow(float cx, float cy, float cw, float ch, float alpha) {
		float gw = cw * 2.2f, gh = ch * 1.8f, pulse = 0.85f + 0.15f * MathUtils.sin(time * 9f);
		paint.glow(cx - gw / 2, cy - gh / 2, gw, gh, paint.faded(GLOW, alpha * pulse));
	}

	private float sinceFlash() {
		float t = revealT();
		return t < 0 || revealed() ? -SHAKE_LEN - 1 : t % PRIZE.length() - SHAKE_LEN;
	}

	private void drawDim() {
		float s = sinceFlash();
		if (s < -SHAKE_LEN || s >= DIM_RELEASE) {
			return;
		}
		float k = s < 0 ? 1 + s / SHAKE_LEN : 1 - s / DIM_RELEASE;
		paint.shade(w, h, Color.BLACK, DIM_PEAK * k * k);
	}

	private void drawLight() {
		float s = sinceFlash();
		if (s < 0 || s >= LIGHT_LEN) {
			return;
		}
		float k = s / LIGHT_LEN, out = 1 - k, grow = Ease.OUT.apply(k);
		float cx = slotX((int) (revealT() / PRIZE.length())), cy = cardY() + CARD_H / 2;
		float bloom = CARD_H * (0.9f + 2.6f * grow);
		paint.glow(cx - bloom / 2, cy - bloom / 2, bloom, bloom, paint.faded(LIGHT, 0.95f * out * out));
		paint.lighting(true);
		batch.setColor(LIGHT.r, LIGHT.g, LIGHT.b, 0.9f * out * out);
		float length = CARD_H * (1.4f + 3f * grow), width = CARD_W * 0.24f * (1 - 0.5f * k);
		int tw = assets.glow.getWidth(), th = assets.glow.getHeight();
		for (int r = 0; r < RAYS; r++) {
			float angle = r * 360f / RAYS + 12 + k * RAY_SPIN;
			batch.draw(assets.glow, cx - width / 2, cy, width / 2, 0, width, length, 1, 1, angle, 0, 0, tw, th, false, false);
		}
		paint.lighting(false);
	}

	private void drawButtons() {
		if (!revealed()) {
			continueButton.set(0, 0, 0, 0);
			paint.text(paint.ui(0.9f, Palette.MUTED), "Tap to hurry", w - 16, 24, false);
			return;
		}
		float a = BUTTONS_IN.progress(time - doneAt());
		paint.centred(paint.ui(0.95f, Palette.MUTED, a), lookLine, w / 2, h - 122);
		paint.fade(a);
		paint.button(Painter.centred(continueButton, w / 2, 18, BUTTON_W, BUTTON_H), "Continue", assets.button);
		paint.fade(1f);
	}

	@Override
	protected void tap(float x, float y) {
		if (!revealed()) {
			hurry();
		} else if (continueButton.contains(x, y)) {
			back();
		}
	}

	private void hurry() {
		float t = revealT();
		if (t < 0) {
			time = INTRO;
			return;
		}
		int i = (int) (t / PRIZE.length());
		float landed = i * PRIZE.length() + FLIP_AT + FLIP_LEN;
		time = INTRO + (t < landed ? landed : Math.min(prizes.size() * PRIZE.length(), landed + PRIZE.length()));
	}

	@Override
	protected void back() {
		if (!revealed()) {
			time = doneAt();
		} else {
			game.back();
		}
	}

	@Override
	public String stateTag() {
		return revealed() ? "cleared" : "clearing";
	}
}
