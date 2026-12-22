package ohheck.table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;

import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.ui.CardArt;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * The end of a game: the game-over panel with every player's
 * place and score (at a final table, "Out" for whoever leaves it), a new best rolling into place (only for a score above
 * 0), at a campaign table whether its dare was met, and the Continue button, with Try again beside it after a lost
 * showdown. Players are ranked by
 * score (ranked), which the hand results use too.
 */
final class GameEndPanels {

	private static final String CONTINUE = "Continue", TRY_AGAIN = "Try again";
	private static final float GAME_OVER_W = 420, GAME_OVER_H = 306, GAME_OVER_ROW = 27, END_BUTTON_W = 170, END_BUTTON_H = 42,
			GAME_OVER_LIFT = 6, GAME_OVER_ART_DROP = 50, GAME_OVER_ART_SCALE = 0.66f, GAME_OVER_RESULT_DROP = 94, GAME_OVER_ROWS_DROP = 130,
			GAME_OVER_PLACE_X = 60, GAME_OVER_NAME_X = 120, GAME_OVER_SCORE_FROM_RIGHT = 140, NEW_BEST_FROM_RIGHT = 128, END_BUTTONS_RISE = 16, END_BUTTON_GAP = 14;

	private static final float CHALLENGE_H = 66, CHALLENGE_RING = 40, CHALLENGE_X = 70, CHALLENGE_TEXT_X = 124, CHALLENGE_RULE = 2;
	private static final String OUT = "Out";

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;
	private final CardArt art;
	private final OverlayTargets targets;
	private final List<Integer> ranked = new ArrayList<Integer>();
	private final Comparator<Integer> byScore = this::higherScoreFirst;

	GameEndPanels(Painter paint, TableScene scene, TableLayout layout, CardArt art, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.layout = layout;
		this.art = art;
		this.targets = targets;
	}

	private int higherScoreFirst(int a, int b) {
		return scene.match().score(b) - scene.match().score(a);
	}

	static final float NEW_BEST_LENGTH = 1.6f;
	private static final float ROLL_FROM = 0.3f, ROLL_STEP = 0.28f, ROLL_SPIN = 28, BEST_FLASH = 0.45f;
	private final StringBuilder rolled = new StringBuilder();

	private final Vector2 bestSpot = new Vector2();
	private static final Color EMBOSS_SHADE = new Color(0.12f, 0.07f, 0.02f, 0.9f), EMBOSS_SHINE = new Color(1f, 0.95f, 0.75f, 0.7f);

	Vector2 bestSpot() {
		return bestSpot;
	}

	float bestLocksAt() {
		return ROLL_FROM + (Numbers.text(scene.match().score(Seating.YOU)).length() - 1) * ROLL_STEP;
	}

	private void emboss(BitmapFont f, CharSequence digits, float x, float y) {
		f.setColor(EMBOSS_SHADE);
		paint.text(f, digits, x + 1, y - 2, false);
		f.setColor(EMBOSS_SHINE);
		paint.text(f, digits, x - 1, y + 1, false);
		f.setColor(Palette.GOLD);
		paint.text(f, digits, x, y, false);
	}

	private CharSequence rolling(int score, float t) {
		String digits = Numbers.text(score);
		rolled.setLength(0);
		for (int i = 0; i < digits.length(); i++) {
			char c = digits.charAt(i);
			boolean locked = t >= ROLL_FROM + i * ROLL_STEP || c < '0' || c > '9';
			rolled.append(locked ? c : (char) ('0' + ((int) (t * ROLL_SPIN) + i * 3) % 10));
		}
		return rolled;
	}

	void drawGameOver(boolean newBest, float since) {
		ChallengeView challenge = scene.challenge();
		float pw = GAME_OVER_W, ph = GAME_OVER_H + (challenge == null ? 0 : CHALLENGE_H);
		float px = (layout.w - pw) / 2, py = layout.h / 2 - GAME_OVER_LIFT - ph / 2;
		paint.frame(paint.assets.panel, px, py, pw, ph);
		art.art(paint.assets.gameOverText, layout.w / 2, py + ph - GAME_OVER_ART_DROP, GAME_OVER_ART_SCALE, 1f);

		String result = winnersLine();
		BitmapFont f = paint.ui(1.5f, Palette.GOLD);
		paint.text(f, result, layout.w / 2, py + ph - GAME_OVER_RESULT_DROP, true);

		BitmapFont t = paint.ui(1.2f);
		float y = py + ph - GAME_OVER_ROWS_DROP;
		for (int s : ranked()) {
			drawPlace(t, s, px + GAME_OVER_PLACE_X, y);
			t.setColor(scene.match().placeOf(s) == 1 ? Palette.GOLD : Palette.CREAM);
			t.draw(paint.batch, scene.cast().name(s), px + GAME_OVER_NAME_X, y);
			float sx = px + pw - GAME_OVER_SCORE_FROM_RIGHT;
			if (s == Seating.YOU && newBest) {
				drawNewBest(t, sx, y, since);
			} else {
				paint.text(t, Numbers.text(scene.match().score(s)), sx, y, false);
			}
			y -= GAME_OVER_ROW;
		}
		float bw = END_BUTTON_W, bh = END_BUTTON_H, by = py + END_BUTTONS_RISE;
		if (challenge != null) {
			drawChallenge(challenge, px, by + bh + 8);
		}
		if (scene.showdownLost()) {
			float step = (bw + END_BUTTON_GAP) / 2;
			paint.button(Painter.centred(targets.button(OverlayTargets.Button.CONTINUE), layout.w / 2 - step, by, bw, bh), CONTINUE, paint.assets.buttonAlt);
			paint.button(Painter.centred(targets.button(OverlayTargets.Button.RETRY), layout.w / 2 + step, by, bw, bh), TRY_AGAIN, paint.assets.button);
		} else {
			paint.button(Painter.centred(targets.button(OverlayTargets.Button.CONTINUE), layout.w / 2, by, bw, bh), CONTINUE, paint.assets.button);
		}
	}

	private void drawNewBest(BitmapFont t, float sx, float y, float since) {
		int score = scene.match().score(Seating.YOU);
		float locked = since - ROLL_FROM - (Numbers.text(score).length() - 1) * ROLL_STEP;
		if (locked >= 0 && locked < BEST_FLASH) {
			paint.glow(sx - 90, y - 50, 120, 80, paint.faded(Palette.SPARKLE, 0.8f * (1 - locked / BEST_FLASH)));
		}
		bestSpot.set(sx - 30, y - 12);
		emboss(t, rolling(score, since), sx, y);
		paint.ui(0.95f, Palette.GOLD_LIGHT).draw(paint.batch, "New best!", sx + GAME_OVER_SCORE_FROM_RIGHT - NEW_BEST_FROM_RIGHT, y - 2);
	}

	private void drawChallenge(ChallengeView c, float px, float y) {
		boolean met = c.met(scene.match());
		paint.rect(px + CHALLENGE_X, y + CHALLENGE_H - 4, GAME_OVER_W - 2 * CHALLENGE_X, CHALLENGE_RULE, paint.faded(Palette.GOLD, 0.35f));
		float cy = y + CHALLENGE_H / 2, r = CHALLENGE_RING;
		paint.batch.setColor(1, 1, 1, met ? 1 : 0.5f);
		paint.batch.draw(paint.assets.emblem(c.chapter.emblem), px + CHALLENGE_X + r / 4, cy - r / 4, r / 2, r / 2);
		paint.batch.draw(paint.assets.giltRing, px + CHALLENGE_X, cy - r / 2, r, r);
		paint.batch.setColor(Color.WHITE);
		paint.ui(0.95f, met ? Palette.GOLD_LIGHT : Palette.MUTED).draw(paint.batch, c.title(scene.match()), px + CHALLENGE_TEXT_X, cy + 20);
		paint.ui(0.8f, Palette.MUTED).draw(paint.batch, c.note(scene.match()), px + CHALLENGE_TEXT_X, cy - 4);
	}

	private void drawPlace(BitmapFont t, int seat, float x, float y) {
		boolean out = seat == scene.leaving();
		t.setColor(out ? Palette.RED : Palette.MUTED);
		t.draw(paint.batch, out ? OUT : Wording.ordinal(scene.match().placeOf(seat)), x, y);
	}

	private String winnersLine() {
		if (winners == null || winnersOf != scene.match()) {
			List<Integer> leaders = scene.match().leaders();
			List<String> names = new ArrayList<String>();
			for (int seat : leaders) {
				names.add(scene.cast().name(seat));
			}
			winners = Wording.winners(names, leaders.size() == 1 && leaders.get(0) == Seating.YOU);
			winnersOf = scene.match();
		}
		return winners;
	}

	private String winners;
	private Match winnersOf;

	List<Integer> ranked() {
		ranked.clear();
		for (int s = 0; s < scene.match().players(); s++) {
			ranked.add(s);
		}
		Collections.sort(ranked, byScore);
		return ranked;
	}
}
