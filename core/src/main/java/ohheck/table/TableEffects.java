package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Kick;
import ohheck.anim.Tween;
import ohheck.fx.Fireworks;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.CardWipe;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The table's flourishes around the cards: the camera kick on a won trick, a missed bid and the duel's slam, the
 * glow on a trick's winner, red edges when you're set, the room dimming while a bid hangs on the last trick, the
 * sign that drops in, sparks when you make your bid or set a new best, the deck shower or fireworks at the end, and
 * the light or card wipe the table arrives through.
 */
final class TableEffects implements TableFlow.Listener {

	private static final float SIGN_BESIDE = 14, SIGN_TOP = 10, SIGN_H = 44, SIGN_PAD = 18, SIGN_LENGTH = 2.8f, ARRIVAL_LIGHT = 2.2f;
	private static final float VERSUS_SHAKE = 9, SET_SHAKE = 7, SET_EDGES = 0.7f, HIT_SHAKE = 5, HIT_FLASH = 0.35f;
	private static final float TENSION_DIM = 0.3f, TENSION_EASE = 0.4f;
	private static final int BEST_SPARKS = 70, VERSUS_SPARKS = 120, ENDING_SPARKS = 160;
	private static final float ENDING_SPARKS_RISE = 100;
	private static final Tween SIGN_IN = Tween.over(0.35f, Ease.OUT), SIGN_OUT = Tween.over(0.35f, Ease.IN),
			CRACK_FLASH = Tween.over(0.7f, Ease.OUT);
	private static final float[] CRACK = { 0.12f, 0.96f, 0.4f, 0.64f, 0.33f, 0.5f, 0.6f, 0.31f, 0.86f, 0.04f };
	private static final float CRACK_LINE = 1.6f, CRACK_GLOW = 4f, SHARD = 5f, SHARD_FALL = 160f;

	final Kick kick = new Kick();
	final Sparks sparks = new Sparks();
	final GameEnd end = new GameEnd();
	private final Fireworks fireworks = new Fireworks();
	private final DeckShower shower = new DeckShower();
	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final CardArt art;
	private final TableScene scene;
	private final Audio audio;
	private final GameEndPanels ending;
	private final TableKind kind;
	private final String sign;
	private float tension, bestFrom = -1, setAt = -99, hitAt = -99;
	private boolean hitShown, slammed;
	private TableState lastState;
	private float signAt, brokeAt = -99;
	private boolean wasBroken;

	TableEffects(Painter paint, TableScene scene, Audio audio, GameEndPanels ending, TableSession session) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.art = paint.art;
		this.scene = scene;
		this.audio = audio;
		this.ending = ending;
		this.kind = session.kind;
		this.sign = session.sign;
		this.signAt = kind.signFrom;
	}

	void reset() {
		shower.clear();
		end.reset();
		slammed = false;
	}

	void skipEnd(float stateTime) {
		end.tap(stateTime);
		shower.clear();
	}

	@Override
	public void beforeDeal(Match m) {
		wasBroken = false;
	}

	@Override
	public void played(Match m, int seat, Card c) {
		if (m.rules().brokenTrumps && !wasBroken && m.trumpsBroken()) {
			wasBroken = true;
			brokeAt = scene.time();
			audio.play(Audio.Effect.CRACK);
		}
	}

	void drawCrack() {
		Match m = scene.flow().match();
		if (!m.rules().brokenTrumps || !m.trumpsBroken() || !scene.flow().trumpFaceUp()) {
			return;
		}
		TableLayout l = scene.layout();
		float x = l.trumpX(), y = l.trumpY(), cw = l.trumpW(), ch = l.trumpH(), flash = 1 - CRACK_FLASH.progress(scene.time() - brokeAt);
		batch.setColor(0.12f, 0.08f, 0.06f, 0.85f);
		crackLine(x, y, cw, ch, CRACK_LINE);
		if (flash > 0) {
			batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
			batch.setColor(1f, 0.92f, 0.7f, flash);
			crackLine(x, y, cw, ch, CRACK_GLOW * flash + 1);
			float fall = (1 - flash) * (1 - flash) * SHARD_FALL;
			for (int i = 0; i < CRACK.length / 2; i++) {
				float sx = x + CRACK[2 * i] * cw + (i % 2 == 0 ? -1 : 1) * (1 - flash) * 14, sy = y + CRACK[2 * i + 1] * ch - fall;
				batch.draw(assets.white, sx, sy, SHARD / 2, SHARD / 2, SHARD, SHARD * 0.6f, 1, 1, 35 + i * 50 + (1 - flash) * 240, 0, 0, 1, 1,
						false, false);
			}
			batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
		}
		batch.setColor(Color.WHITE);
	}

	private void crackLine(float x, float y, float cw, float ch, float thick) {
		for (int i = 0; i + 3 < CRACK.length; i += 2) {
			float ax = x + CRACK[i] * cw, ay = y + CRACK[i + 1] * ch, bx = x + CRACK[i + 2] * cw, by = y + CRACK[i + 3] * ch;
			float len = (float) Math.hypot(bx - ax, by - ay), angle = MathUtils.atan2(by - ay, bx - ax) * MathUtils.radiansToDegrees;
			batch.draw(assets.white, ax, ay - thick / 2, 0, thick / 2, len, thick, 1, 1, angle, 0, 0, 1, 1, false, false);
		}
	}

	@Override
	public void handEnded(Match m) {
		if (m.madeBid(Seating.YOU)) {
			sparks.burst(scene.layout().centreX(), scene.layout().centreY(), 110);
		}
	}

	@Override
	public void gameEnded(Match m) {
		boolean won = m.leaders().contains(Seating.YOU);
		if (!won) {
			shower.start(finalScoresSeed(m));
		}
		end.start(won);
	}

	private static long finalScoresSeed(Match m) {
		long seed = 0;
		for (int s = 0; s < m.players(); s++) {
			seed = seed * 31 + m.score(s);
		}
		return seed;
	}

	void update(float dt) {
		TableFlow flow = scene.flow();
		float time = scene.time();
		if (flow.state() == TableState.GAME_OVER && scene.newBest()) {
			celebrateBestHand(flow);
		}
		tension = MathUtils.clamp(tension + (flow.lastTrickDecidesYourBid() ? dt : -dt) / TENSION_EASE, 0, 1);
		shakeOnHitStop(flow, time);
		shakeOnSet(flow, time);
		slamVersus(flow, time);
		stepEnding(dt, flow);
	}

	private void celebrateBestHand(TableFlow flow) {
		float since = end.sinceResults(flow.stateTime()), locks = ending.bestLocksAt();
		if (since >= locks && bestFrom < locks) {
			sparks.burst(ending.bestSpot().x, ending.bestSpot().y, BEST_SPARKS);
			audio.play(Audio.Effect.COIN);
		}
		bestFrom = since;
	}

	private void shakeOnHitStop(TableFlow flow, float time) {
		if (flow.inHitStop() && !hitShown) {
			kick.shake(time, HIT_SHAKE);
			hitAt = time;
		}
		hitShown = flow.inHitStop();
	}

	private void shakeOnSet(TableFlow flow, float time) {
		if (flow.state() == lastState) {
			return;
		}
		lastState = flow.state();
		if (lastState == TableState.HAND_END && !flow.match().madeBid(Seating.YOU)) {
			kick.shake(time, SET_SHAKE);
			setAt = time;
		}
	}

	private void slamVersus(TableFlow flow, float time) {
		if (flow.state() == TableState.VERSUS && !slammed && flow.stateTime() >= VersusBanner.SLAM) {
			slammed = true;
			kick.shake(time, VERSUS_SHAKE);
			sparks.burst(scene.layout().w / 2, scene.layout().h / 2, VERSUS_SPARKS);
			audio.play(Audio.Effect.THUMP);
		}
	}

	private void stepEnding(float dt, TableFlow flow) {
		TableLayout layout = scene.layout();
		sparks.step(dt);
		fireworks.update(dt);
		if (shower.update(dt, layout.w, layout.h)) {
			audio.play(Audio.Effect.RIFFLE);
		}
		if (end.update(flow.stateTime(), !shower.active())) {
			sparks.burst(layout.w / 2, layout.h / 2 + ENDING_SPARKS_RISE, ENDING_SPARKS);
			fireworks.show(layout.w, layout.h);
		}
	}

	boolean animating() {
		float time = scene.time();
		return sparks.active() || fireworks.active() || shower.active() || kick.active(time) || time - setAt < SET_EDGES
				|| !CRACK_FLASH.done(time - brokeAt)
				|| signAt >= 0 && time < signAt + SIGN_LENGTH;
	}

	void drawTension(float w, float h) {
		if (tension > 0) {
			paint.shade(w, h, Color.BLACK, TENSION_DIM * tension);
		}
	}

	void drawHitFlash() {
		float t = scene.time() - hitAt;
		Match m = scene.flow().match();
		if (t >= HIT_FLASH || m.lastTrickWinner() == Match.NO_SEAT) {
			return;
		}
		Vector2 at = scene.layout().trickSlot(m.lastTrickWinner());
		float gw = Assets.CARD_W * 2.4f, gh = Assets.CARD_H * 2f;
		paint.glow(at.x + Assets.CARD_W / 2 - gw / 2, at.y + Assets.CARD_H / 2 - gh / 2, gw, gh, paint.faded(Palette.LAMP, 0.9f * (1 - t / HIT_FLASH)));
	}

	void drawFireworks() {
		fireworks.draw(batch, assets.glow);
	}

	void drawShowerAndSparks() {
		TableLayout layout = scene.layout();
		shower.draw(batch, assets, art, layout.w, layout.h);
		sparks.draw(batch, assets.glow);
	}

	void dropSign(float now) {
		if (signAt < 0) {
			signAt = now;
		}
	}

	void drawEdgesAndSign(float w, float h) {
		float t = scene.time() - setAt;
		if (t < SET_EDGES) {
			paint.edgeGlow(Palette.RED, 0.55f * (1 - t / SET_EDGES), w, h);
		}
		drawSign(h);
	}

	private void drawSign(float h) {
		float t = scene.time() - signAt;
		if (signAt < 0 || t < 0 || t > SIGN_LENGTH) {
			return;
		}
		float drop = Math.min(SIGN_IN.progress(t), 1 - SIGN_OUT.progress(t - SIGN_LENGTH + SIGN_OUT.end()));
		BitmapFont f = paint.serif(1.3f, Palette.GOLD_LIGHT);
		paint.glyphs.setText(f, sign);
		float sw = paint.glyphs.width + 2 * SIGN_PAD, y = h - drop * (SIGN_H + SIGN_TOP), x = scene.layout().trumpX() - SIGN_BESIDE - sw;
		paint.frame(assets.panelTurn, x, y, sw, SIGN_H);
		f.draw(batch, sign, x + SIGN_PAD, y + SIGN_H / 2 + paint.glyphs.height / 2);
	}

	void drawArrival(float w, float h) {
		float time = scene.time();
		if (kind == TableKind.CAMPAIGN) {
			float fade = 1 - Math.min(1, time / TableKind.CAMPAIGN.signFrom);
			paint.flash(w, h, ARRIVAL_LIGHT * fade * fade);
		} else if (kind == TableKind.CUSTOM) {
			CardWipe.draw(batch, assets.back(), w, h, time);
		}
	}
}
