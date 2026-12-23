package ohheck.table;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Kick;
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
 * glow on a trick's winner, red edges when you're set, the room dimming while a bid hangs on the last trick, sparks
 * when you make your bid or set a new best, the deck shower or fireworks at the end, and the light or card wipe the
 * table arrives through.
 */
final class TableEffects implements TableFlow.Listener {

	private static final float LONG_AGO = -99;
	private static final float ARRIVAL_LIGHT = 2.2f;
	private static final float VERSUS_SHAKE = 9, SET_SHAKE = 7, SET_EDGES = 0.7f, SET_GLOW = 0.55f;
	private static final float HIT_SHAKE = 5, HIT_FLASH = 0.35f, HIT_GLOW = 0.9f;
	private static final float HIT_GLOW_W = Assets.CARD_W * 2.4f, HIT_GLOW_H = Assets.CARD_H * 2f;
	private static final float TENSION_DIM = 0.3f, TENSION_EASE = 0.4f;
	private static final int MADE_SPARKS = 110, BEST_SPARKS = 70, VERSUS_SPARKS = 120, ENDING_SPARKS = 160;
	private static final float ENDING_SPARKS_RISE = 100;

	final Kick kick = new Kick();
	final Sparks sparks = new Sparks();
	final GameEnd end = new GameEnd();
	final TrumpCrack crack;
	final DroppedSign sign;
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
	private float tension, bestFrom = -1, setAt = LONG_AGO, hitAt = LONG_AGO;
	private boolean hitShown, slammed;
	private TableState lastState;

	TableEffects(Painter paint, TableScene scene, Audio audio, GameEndPanels ending, TableSession session) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.art = paint.art;
		this.scene = scene;
		this.audio = audio;
		this.ending = ending;
		this.kind = session.kind;
		this.crack = new TrumpCrack(paint, scene);
		this.sign = new DroppedSign(paint, scene, session);
	}

	void skipEnd(float stateTime) {
		end.tap(stateTime);
		shower.clear();
	}

	@Override
	public void beforeDeal(Match m) {
		crack.mend();
	}

	@Override
	public void played(Match m, int seat, Card c) {
		if (crack.watch(m)) {
			audio.play(Audio.Effect.CRACK);
		}
	}

	@Override
	public void handEnded(Match m) {
		if (m.madeBid(Seating.YOU)) {
			sparks.burst(scene.layout().centreX(), scene.layout().centreY(), MADE_SPARKS);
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
				|| crack.flashing(time) || sign.showing(time);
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
		paint.glowAt(at.x + Assets.CARD_W / 2, at.y + Assets.CARD_H / 2, HIT_GLOW_W, HIT_GLOW_H,
				paint.faded(Palette.LAMP, HIT_GLOW * (1 - t / HIT_FLASH)));
	}

	void drawFireworks() {
		fireworks.draw(batch, assets.glow);
	}

	void drawShowerAndSparks() {
		TableLayout layout = scene.layout();
		shower.draw(batch, assets, art, layout.w, layout.h);
		sparks.draw(batch, assets.glow);
	}

	void drawEdgesAndSign(float w, float h) {
		float t = scene.time() - setAt;
		if (t < SET_EDGES) {
			paint.edgeGlow(Palette.RED, SET_GLOW * (1 - t / SET_EDGES), w, h);
		}
		sign.draw(scene.time(), h);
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
