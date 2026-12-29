package ohheck.table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.math.Vector2;

import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.ui.CardArt;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * The end of a game: the game-over panel with every player's place and score (at a final table, "Out" for whoever leaves
 * it), at a campaign table whether its dare was met, and the Continue button, with Try again beside it after a lost
 * showdown. New badges drop onto its edges (BadgeDrop). Players are ranked by score (ranked), which the hand results use too.
 */
final class GameEndPanels {

	private static final String CONTINUE = "Continue", TRY_AGAIN = "Try again", OUT = "Out";
	static final float W = 420;
	private static final float H = 306, LIFT = 6, ART_DROP = 50, ART_SCALE = 0.66f, RESULT_DROP = 94;
	private static final float ROWS_DROP = 130, ROW = 27, PLACE_X = 60, NAME_X = 120, SCORE_FROM_RIGHT = 140, NEW_BEST_FROM_RIGHT = 128;
	private static final float END_BUTTON_W = 170, END_BUTTON_H = 42, END_BUTTONS_RISE = 16, END_BUTTON_GAP = 14;
	private static final float CHALLENGE_H = 66, CHALLENGE_GAP = 8, CHALLENGE_X = 70, CHALLENGE_TEXT_X = 124;
	private static final float CHALLENGE_RULE = 2, RULE_DROP = 4, CHALLENGE_RING = 40, UNMET = 0.5f;
	private static final float CHALLENGE_TITLE_RISE = 20, CHALLENGE_NOTE_DROP = 4;

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;
	private final CardArt art;
	private final OverlayTargets targets;
	private final List<Integer> ranked = new ArrayList<Integer>();
	private final Comparator<Integer> byScore = this::higherScoreFirst;
	private final NewBest best;
	final BadgeDrop badges;
	private String winners;
	private Match winnersOf;

	GameEndPanels(Painter paint, TableScene scene, TableLayout layout, CardArt art, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.layout = layout;
		this.art = art;
		this.targets = targets;
		best = new NewBest(paint, scene);
		badges = new BadgeDrop(paint, scene);
	}

	private int higherScoreFirst(int a, int b) {
		return scene.match().score(b) - scene.match().score(a);
	}

	Vector2 bestSpot() {
		return best.spot();
	}

	float bestLocksAt() {
		return NewBest.locksAt(scene.match().score(Seating.YOU));
	}

	void drawGameOver(boolean newBest, float since) {
		ChallengeView challenge = scene.challenge();
		float pw = W, ph = H + (challenge == null ? 0 : CHALLENGE_H);
		float px = (layout.w - pw) / 2, py = layout.h / 2 - LIFT - ph / 2;
		paint.frame(paint.assets.panel, px, py, pw, ph);
		drawHeading(py + ph);
		drawPlaces(px, py + ph, newBest, since);
		float by = py + END_BUTTONS_RISE;
		if (challenge != null) {
			drawChallenge(challenge, px, by + END_BUTTON_H + CHALLENGE_GAP);
		}
		badges.draw(since);
		drawEndButtons(by);
	}

	private void drawHeading(float top) {
		art.art(paint.assets.gameOverText, layout.w / 2, top - ART_DROP, ART_SCALE, 1f);
		String result = winnersLine();
		BitmapFont f = paint.ui(1.5f, Palette.GOLD);
		paint.text(f, result, layout.w / 2, top - RESULT_DROP, true);
	}

	private void drawPlaces(float px, float top, boolean newBest, float since) {
		float y = top - ROWS_DROP;
		for (int s : ranked()) {
			BitmapFont t = paint.ui(1.2f);
			drawPlace(t, s, px + PLACE_X, y);
			t.setColor(scene.match().placeOf(s) == 1 ? Palette.GOLD : Palette.CREAM);
			t.draw(paint.batch, scene.cast().name(s), px + NAME_X, y);
			float sx = px + W - SCORE_FROM_RIGHT;
			if (s == Seating.YOU && newBest) {
				best.draw(t, sx, y, since, sx + SCORE_FROM_RIGHT - NEW_BEST_FROM_RIGHT);
			} else {
				paint.text(t, Numbers.text(scene.match().score(s)), sx, y, false);
			}
			y -= ROW;
		}
	}

	private void drawEndButtons(float by) {
		if (scene.showdownLost()) {
			float step = (END_BUTTON_W + END_BUTTON_GAP) / 2;
			button(OverlayTargets.Button.CONTINUE, layout.w / 2 - step, by, CONTINUE, paint.assets.buttonAlt);
			button(OverlayTargets.Button.RETRY, layout.w / 2 + step, by, TRY_AGAIN, paint.assets.button);
		} else {
			button(OverlayTargets.Button.CONTINUE, layout.w / 2, by, CONTINUE, paint.assets.button);
		}
	}

	private void button(OverlayTargets.Button which, float cx, float y, String label, NinePatch style) {
		paint.button(Painter.centred(targets.button(which), cx, y, END_BUTTON_W, END_BUTTON_H), label, style);
	}

	private void drawChallenge(ChallengeView c, float px, float y) {
		boolean met = c.met(scene.match());
		paint.rect(px + CHALLENGE_X, y + CHALLENGE_H - RULE_DROP, W - 2 * CHALLENGE_X, CHALLENGE_RULE, paint.faded(Palette.GOLD, 0.35f));
		float cy = y + CHALLENGE_H / 2, r = CHALLENGE_RING;
		paint.batch.setColor(1, 1, 1, met ? 1 : UNMET);
		paint.batch.draw(paint.assets.emblem(c.challenge.chapter.emblem), px + CHALLENGE_X + r / 4, cy - r / 4, r / 2, r / 2);
		paint.batch.draw(paint.assets.giltRing, px + CHALLENGE_X, cy - r / 2, r, r);
		paint.batch.setColor(Color.WHITE);
		paint.ui(0.95f, met ? Palette.GOLD_LIGHT : Palette.MUTED).draw(paint.batch, c.title(scene.match()), px + CHALLENGE_TEXT_X, cy + CHALLENGE_TITLE_RISE);
		paint.ui(0.8f, Palette.MUTED).draw(paint.batch, c.note(scene.match()), px + CHALLENGE_TEXT_X, cy - CHALLENGE_NOTE_DROP);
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

	List<Integer> ranked() {
		ranked.clear();
		for (int s = 0; s < scene.match().players(); s++) {
			ranked.add(s);
		}
		Collections.sort(ranked, byScore);
		return ranked;
	}
}
