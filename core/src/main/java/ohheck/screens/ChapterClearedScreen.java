package ohheck.screens;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic.Part;
import ohheck.campaign.Cosmetic;
import ohheck.fx.Fireworks;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.screens.PrizeCard.Kind;
import ohheck.screens.PrizeCard.Prize;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The fanfare for clearing a chapter, or for a seal that unlocked part of a chapter's look: fireworks and a title,
 * then each prize is turned over in turn (PrizeCard): whatever parts of the chapter's look the duel's seal unlocked,
 * and the champion's badge. Parts still to win lie beside them. Once all are shown the new parts are put on. A tap
 * hurries the next prize along. Its sparks and fireworks are in the chapter's own colour, whatever felt is on.
 */
public class ChapterClearedScreen extends BaseScreen {

	private static final float INTRO = 1.4f, CARD_GAP = 40, NAME_GAP = 36, CARDS_DROP = 10, BUTTON_W = 190, BUTTON_H = 44, BUTTON_Y = 18;
	private static final float TITLE_SIZE = 2.4f, TITLE_SHRINKS = 1.2f, TITLE_TOP = 34, BEATEN_TOP = 92, LOOK_LINE_TOP = 122;
	private static final Tween TITLE_IN = Tween.over(0.6f, Ease.OUT), BUTTONS_IN = Tween.over(0.4f, Ease.OUT);
	private static final float NO_FLASH = Float.NEGATIVE_INFINITY;
	private static final int FACE_SPARKS = 90;

	private final PrizeCard card = new PrizeCard(paint);
	private final Fireworks fireworks = new Fireworks();
	private final Sparks sparks = new Sparks();
	private final List<Prize> prizes = new ArrayList<Prize>(), stillLocked = new ArrayList<Prize>();
	private final Rectangle continueButton = new Rectangle();
	private Cosmetic look;
	private final Set<Part> unlocked = EnumSet.noneOf(Part.class);
	private String title = "", beaten = "", lookLine = "";
	private float time, pitch;
	private int shown;
	private boolean finale;

	public ChapterClearedScreen(GameHost game) {
		super(game);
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
		if (Cosmetic.upperclassOpensAfter(c)) {
			prizes.add(new Prize(Kind.LOOK, "NEW DECK", Cosmetic.UPPERCLASS.label, assets.kingOf(Cosmetic.UPPERCLASS)));
		}
		prizes.add(new Prize(Kind.BADGE, "NEW BADGE", "Beat " + c.champion().name, assets.championBadge(c)));
		spacePrizes();
		title = "Chapter " + c.numeral() + " cleared!";
		beaten = "You beat " + c.champion().name + ", the " + c.mode.label + " champion";
		lookLine = worn(parts.size());
		if (!stillLocked.isEmpty()) {
			lookLine = progress.seals(c) + " of " + Campaign.maxSeals(c) + " seals won. The next look unlocks at " + nextLookAt(progress) + ".";
		}
	}

	private int nextLookAt(Campaign progress) {
		int at = Integer.MAX_VALUE;
		for (Part part : Part.values()) {
			if (!look.owned(part, progress)) {
				at = Math.min(at, part.seals(look.wonBy));
			}
		}
		return at;
	}

	private static String worn(int looks) {
		return looks == 1 ? "Your custom games wear it now. Change it in the Hall of Fame." : "Your custom games wear them now. Change them in the Hall of Fame.";
	}

	public void openUnlocks(Chapter c, Set<Part> parts) {
		lookPrizes(c, parts);
		title = parts.size() == 1 ? "A new look!" : "New looks!";
		beaten = game.records().campaign().seals(c) + " of " + Campaign.maxSeals(c) + " seals won in Chapter " + c.numeral();
		lookLine = worn(parts.size());
		spacePrizes();
	}

	private void spacePrizes() {
		pitch = PrizeCard.CARD_W + CARD_GAP;
		for (Prize p : allPrizes()) {
			paint.glyphs.setText(paint.serif(PrizeCard.NAME_SIZE), p.name());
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
				stillLocked.add(new Prize(Kind.LOOK, part.label.toUpperCase(Locale.US), "At " + part.seals(c) + " seals", assets.lockedCard));
			}
		}
		if (parts.contains(Part.FELT)) {
			prizes.add(new Prize(Kind.FELT, "NEW TABLE FELT", look.label, assets.feltOf(look)));
		}
		if (parts.contains(Part.BACK)) {
			prizes.add(new Prize(Kind.LOOK, "NEW CARD BACK", look.label, assets.backOf(look)));
		}
		if (parts.contains(Part.FACES)) {
			prizes.add(new Prize(Kind.LOOK, "NEW CARD FACES", look.facesLabel() + "'s deck", assets.kingOf(look)));
		}
		time = 0;
		shown = 0;
		finale = false;
	}

	private float turnBegins(int prize) {
		return INTRO + prize * PrizeCard.LENGTH;
	}

	private int turning() {
		return (int) ((time - INTRO) / PrizeCard.LENGTH);
	}

	private float doneAt() {
		return turnBegins(prizes.size());
	}

	private boolean revealed() {
		return time >= doneAt();
	}

	private float sinceFlash() {
		return time < INTRO || revealed() ? NO_FLASH : time - turnBegins(turning()) - PrizeCard.FLASHES_AT;
	}

	@Override
	public void show() {
		super.show();
		celebrate();
	}

	private void celebrate() {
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
		while (shown < prizes.size() && time >= turnBegins(shown) + PrizeCard.FACE_SEEN_AT) {
			sparks.burst(slotX(shown), slotY(), FACE_SPARKS);
			game.audio().play(prizes.get(shown).kind() == Kind.BADGE ? Audio.Effect.MEDAL : Audio.Effect.PLAY_CARD);
			shown++;
		}
		if (revealed() && !finale) {
			finale = true;
			putOnNewLook();
			celebrate();
		}
	}

	private void putOnNewLook() {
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
	}

	@Override
	public boolean animating() {
		return !revealed() || fireworks.active() || sparks.active() || BUTTONS_IN.active(time - doneAt());
	}

	private float slotX(int i) {
		return w / 2 + (i - (prizes.size() + stillLocked.size() - 1) / 2f) * pitch;
	}

	private float slotY() {
		return h / 2 - CARDS_DROP;
	}

	@Override
	protected void draw() {
		begin(Palette.BG);
		batch.draw(assets.table, 0, 0, w, h);
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		fireworks.draw(batch, assets.glow);
		float titleIn = TITLE_IN.progress(time);
		paint.centred(paint.serif(TITLE_SIZE + (1 - titleIn) * TITLE_SHRINKS, Palette.GOLD_LIGHT, titleIn), title, w / 2, h - TITLE_TOP);
		paint.centred(paint.ui(1.1f, Palette.CREAM, titleIn), beaten, w / 2, h - BEATEN_TOP);
		paint.shade(w, h, Color.BLACK, PrizeCard.roomDim(sinceFlash()));
		for (int i = 0; i < prizes.size(); i++) {
			card.draw(prizes.get(i), slotX(i), slotY(), time - turnBegins(i), time);
		}
		for (int i = 0; i < stillLocked.size(); i++) {
			card.drawLocked(stillLocked.get(i), slotX(prizes.size() + i), slotY(), titleIn);
		}
		sparks.draw(batch, assets.glow);
		card.drawBurst(slotX(turning()), slotY(), sinceFlash());
		drawButtons();
		batch.end();
	}

	private void drawButtons() {
		if (!revealed()) {
			continueButton.set(0, 0, 0, 0);
			paint.text(paint.ui(0.9f, Palette.MUTED), "Tap to hurry", w - 16, 24, false);
			return;
		}
		float a = BUTTONS_IN.progress(time - doneAt());
		paint.centred(paint.ui(0.95f, Palette.MUTED, a), lookLine, w / 2, h - LOOK_LINE_TOP);
		paint.fade(a);
		paint.button(Painter.centred(continueButton, w / 2, BUTTON_Y, BUTTON_W, BUTTON_H), "Continue", assets.button);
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
		if (time < INTRO) {
			time = INTRO;
			return;
		}
		float lands = turnBegins(turning()) + PrizeCard.LANDS_AT, nextLands = lands + PrizeCard.LENGTH;
		time = time < lands ? lands : Math.min(doneAt(), nextLands);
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
