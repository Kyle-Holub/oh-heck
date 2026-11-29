package ohheck.table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.players.Seating;
import ohheck.rules.Match;
import ohheck.ui.CardArt;
import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Wording;

/*
 * The end of a game: the podium, its top three rising one by one, and the game-over panel with every player's
 * place and score, a new best rolling into place, and the Continue and Main menu buttons. Players are ranked by
 * score (ranked), which the hand results use too.
 */
final class GameEndPanels {

	private static final float GAME_OVER_W = 420, GAME_OVER_H = 306, GAME_OVER_ROW = 27, END_BUTTON_W = 170, END_BUTTON_H = 42,
			GAME_OVER_LIFT = 6, GAME_OVER_ART_DROP = 50, GAME_OVER_ART_SCALE = 0.66f, GAME_OVER_RESULT_DROP = 94, GAME_OVER_ROWS_DROP = 130,
			GAME_OVER_PLACE_X = 60, GAME_OVER_NAME_X = 120, GAME_OVER_SCORE_FROM_RIGHT = 140, NEW_BEST_FROM_RIGHT = 128, END_BUTTONS_RISE = 16,
			END_BUTTONS_GAP = 16;
	private static final String TAP_NOTE = "Tap to continue";

	private final Painter paint;
	private final TableScene scene;
	private final TableLayout layout;
	private final CardArt art;
	private final OverlayTargets targets;
	private final List<Integer> ranked = new ArrayList<Integer>();
	private Match match;
	private final Comparator<Integer> byScore = (a, b) -> match.score(b) - match.score(a);

	GameEndPanels(Painter paint, TableScene scene, TableLayout layout, CardArt art, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.layout = layout;
		this.art = art;
		this.targets = targets;
	}

	void setMatch(Match match) {
		this.match = match;
	}

	static final float NEW_BEST_LENGTH = 1.6f;
	private static final int PODIUM_PLACES = 3;
	private static final float PODIUM_W = 150, PODIUM_STEP_X = 200, PODIUM_BASE = 0.2f,
			ROLL_FROM = 0.3f,
			ROLL_STEP = 0.28f, ROLL_SPIN = 28, BEST_FLASH = 0.45f;
	private static final String[] PLACE_CAPS = { "", "FIRST", "SECOND", "THIRD", "FOURTH" };
	private static final String WINNER_IS = "And the winner is\u2026";
	private static final Tween PODIUM_UP = Tween.over(GameEnd.RISE, Ease.OUT);
	private final StringBuilder rolled = new StringBuilder();

	void drawPodium(float t) {
		int n = match.players();
		paint.fade(Math.min(1, t * 3));
		paint.rect(0, 0, layout.w, layout.h, Palette.BACKDROP);
		paint.fade(1f);
		List<Integer> order = ranked();
		int shown = Math.min(PODIUM_PLACES, order.size());
		float span = (shown - 1) * PODIUM_STEP_X, base = layout.h * PODIUM_BASE, cw = PODIUM_W, ch = cw * 98 / 73;
		for (int i = 0; i < shown; i++) {
			float k = PODIUM_UP.progress(t - GameEnd.risesAt(i + 1, n));
			if (k <= 0) {
				continue;
			}
			int s = order.get(i);
			float cx = layout.w / 2 - span / 2 + i * PODIUM_STEP_X, y = base - (1 - k) * (layout.h * 0.8f);
			podiumCard(s, match.placeOf(s), cx - cw / 2, y, cw, ch, t);
		}
		float waiting = t - GameEnd.risesAt(2, n) - GameEnd.RISE;
		if (waiting > 0 && t < GameEnd.risesAt(1, n)) {
			paint.text(paint.serif(1.6f, Palette.GOLD, Math.min(1, waiting * 4)), WINNER_IS, layout.w / 2, layout.h * 0.86f, true);
		}
		if (scene.podiumDone()) {
			paint.text(paint.ui(1.1f, Palette.GOLD), TAP_NOTE, layout.w / 2, layout.h * 0.07f, true);
		}
	}

	private void podiumCard(int seat, int place, float x, float y, float cw, float ch, float t) {
		boolean first = place == 1;
		if (first) {
			paint.glow(x - cw * 0.6f, y - ch * 0.35f, cw * 2.2f, ch * 1.7f, Palette.EMBER, 0.45f + 0.15f * MathUtils.sin(t * 3));
		}
		art.shadow(x, y, cw, ch, 6);
		paint.batch.draw(paint.assets.campaignFace, x, y, cw, ch);
		float cx = x + cw / 2;
		paint.text(paint.ui(0.85f, Palette.GOLD), PLACE_CAPS[place], cx, y + ch - 16, true);
		paint.numeral(place, cx, y + ch * 0.6f, cw * 0.3f, first ? Palette.GOLD_LIGHT : Palette.GOLD);
		paint.text(paint.serif(1.3f, Palette.GOLD_LIGHT), scene.cast().name(seat), cx, y + ch * 0.34f, true);
		paint.text(paint.ui(1.0f, Palette.CREAM), Numbers.text(match.score(seat)), cx, y + ch * 0.2f, true);
	}

	private final Vector2 bestSpot = new Vector2();
	private static final Color EMBOSS_SHADE = new Color(0.12f, 0.07f, 0.02f, 0.9f), EMBOSS_SHINE = new Color(1f, 0.95f, 0.75f, 0.7f);

	Vector2 bestSpot() {
		return bestSpot;
	}

	float bestLocksAt() {
		return ROLL_FROM + (Numbers.text(match.score(Seating.YOU)).length() - 1) * ROLL_STEP;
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

	void drawGameOver(int newHighScore, float since) {
		float pw = GAME_OVER_W, ph = GAME_OVER_H;
		float px = (layout.w - pw) / 2, py = layout.h / 2 - GAME_OVER_LIFT - ph / 2;
		paint.frame(paint.assets.panel, px, py, pw, ph);
		art.art(paint.assets.gameOverText, layout.w / 2, py + ph - GAME_OVER_ART_DROP, GAME_OVER_ART_SCALE, 1f);

		String result = winnersLine();
		BitmapFont f = paint.ui(1.5f, Palette.GOLD);
		paint.text(f, result, layout.w / 2, py + ph - GAME_OVER_RESULT_DROP, true);

		BitmapFont t = paint.ui(1.2f);
		float y = py + ph - GAME_OVER_ROWS_DROP;
		for (int s : ranked()) {
			t.setColor(Palette.MUTED);
			t.draw(paint.batch, Wording.ordinal(match.placeOf(s)), px + GAME_OVER_PLACE_X, y);
			t.setColor(match.placeOf(s) == 1 ? Palette.GOLD : Palette.CREAM);
			t.draw(paint.batch, scene.cast().name(s), px + GAME_OVER_NAME_X, y);
			boolean best = s == Seating.YOU && newHighScore == 0;
			float sx = px + pw - GAME_OVER_SCORE_FROM_RIGHT;
			if (best) {
				float locked = since - ROLL_FROM - (Numbers.text(match.score(s)).length() - 1) * ROLL_STEP;
				if (locked >= 0 && locked < BEST_FLASH) {
					paint.glow(sx - 90, y - 50, 120, 80, Palette.SPARKLE, 0.8f * (1 - locked / BEST_FLASH));
				}
			}
			if (best) {
				bestSpot.set(sx - 30, y - 12);
				emboss(t, rolling(match.score(s), since), sx, y);
			} else {
				paint.text(t, Numbers.text(match.score(s)), sx, y, false);
			}
			if (best) {
				BitmapFont n = paint.ui(0.95f, Palette.GOLD_LIGHT);
				n.draw(paint.batch, "New best!", px + pw - NEW_BEST_FROM_RIGHT, y - 2);
			}
			y -= GAME_OVER_ROW;
		}
		float bw = END_BUTTON_W, bh = END_BUTTON_H, by = py + END_BUTTONS_RISE;
		paint.button(targets.button(OverlayTargets.Button.CONTINUE), "Continue", layout.w / 2 - bw / 2 - END_BUTTONS_GAP / 2, by, bw, bh,
				paint.assets.button);
		paint.button(targets.button(OverlayTargets.Button.MAIN_MENU), "Main menu", layout.w / 2 + bw / 2 + END_BUTTONS_GAP / 2, by, bw, bh,
				paint.assets.buttonAlt);
	}

	private String winnersLine() {
		if (winners == null || winnersOf != match) {
			List<Integer> leaders = match.leaders();
			List<String> names = new ArrayList<String>();
			for (int seat : leaders) {
				names.add(scene.cast().name(seat));
			}
			winners = Wording.winners(names, leaders.size() == 1 && leaders.get(0) == Seating.YOU);
			winnersOf = match;
		}
		return winners;
	}

	private String winners;
	private Match winnersOf;

	List<Integer> ranked() {
		ranked.clear();
		for (int s = 0; s < match.players(); s++) {
			ranked.add(s);
		}
		Collections.sort(ranked, byScore);
		return ranked;
	}
}
