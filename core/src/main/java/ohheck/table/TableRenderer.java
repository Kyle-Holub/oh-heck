package ohheck.table;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;

/*
 * Everything seen at the table, drawn in layers from the felt (a Flourish's slate board) up: the counters and placards, the cards, the panel
 * for the moment (TableState's overlay), the practice tip, the flourishes, then the menu or a hint, the sign and the
 * light the table arrives through. It keeps the parts that draw: the overlays, the cards, the table's furniture and
 * the effects.
 */
final class TableRenderer {

	final TableOverlays overlays;
	final SigilExit exit;
	final TableEffects effects;
	private final TableScene scene;
	private final TableSession session;
	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final CardArt art;
	private final TableDrawing drawing;
	private final TrumpSpot trump;
	private final MomentumCoins coins;
	private final CardSprites cards;
	private final LeaderCrown crown;

	TableRenderer(GameHost game, Painter paint, TableScene scene, OverlayTargets targets, TableSession session) {
		this.scene = scene;
		this.session = session;
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.art = paint.art;
		this.cards = new CardSprites(paint);
		this.overlays = new TableOverlays(paint, scene, targets);
		this.effects = new TableEffects(paint, scene, game.audio(), overlays.ending, session);
		this.drawing = new TableDrawing(scene, paint, game.settings(), effects.tricks);
		this.crown = new LeaderCrown(paint, scene);
		this.trump = new TrumpSpot(scene, paint, art, game.post());
		this.coins = new MomentumCoins(scene, paint);
		this.exit = new SigilExit(paint);
	}

	void update(float dt) {
		overlays.update(dt);
		effects.update(dt);
		trump.updateMotes(dt, scene.flow().trumpFaceUp() && !gameOver());
	}

	boolean animating() {
		return effects.animating() || cards.moving(scene.time()) || overlays.refusing() || overlays.buttons.flaring();
	}

	void arrange(float w, float h) {
		scene.layout().resize(w, h);
		drawing.layoutHand();
		drawing.noticeBids();
		cards.update(scene, scene.time());
	}

	private boolean onOpenHand() {
		return scene.shot() != null;
	}

	void draw(float w, float h) {
		boolean menu = scene.input().menuOpen();
		batch.draw(onOpenHand() ? assets.openHandBoard.get() : assets.table, 0, 0, w, h);
		effects.drawTension(w, h);
		drawTable();
		effects.drawFireworks();
		if (!menu) {
			overlays.buttons.draw();
			scene.state().drawOverlay(scene, overlays);
			crown.drawFlying();
			if (scene.tip() != null) {
				overlays.drawTip(scene.tip());
			}
			overlays.buttons.drawPopups();
		}
		effects.drawShowerAndSparks();
		if (menu) {
			overlays.menu.draw();
		} else {
			overlays.drawHint();
		}
		effects.drawEdgesAndSign(w, h);
		if (!menu && session.sigil() != null && (scene.resultsShown() || exit.running())) {
			exit.draw(assets.emblem(session.sigil().emblem), w, h);
		}
		session.drawFinale(paint, w, h);
		effects.drawArrival(w, h);
	}

	private void drawTable() {
		TableFlow flow = scene.flow();
		drawing.tally();
		drawing.bidTracker();
		trump.draw(gameOver());
		effects.crack.draw();
		trump.drawWidow();
		for (int seat = 0; seat < scene.match().players(); seat++) {
			drawing.seat(seat);
		}
		crown.drawResting();
		coins.draw();
		effects.drawHitFlash();
		if (flow.state() == TableState.TRICK) {
			TrickView.drawTrickWon(art, assets, scene.layout(), scene.match(), flow.stateTime());
		}
		if (flow.state() == TableState.VERSUS || flow.state() == TableState.PICK_DEALER && !flow.pick().showsDeck(flow.stateTime())) {
			return;
		}
		cards.draw(scene.match(), flow.trumpFaceUp(), scene.time());
		if (flow.beforeCardsDealt()) {
			flow.deal().drawDeck(art, scene.layout());
		}
	}

	private boolean gameOver() {
		return scene.state() == TableState.GAME_OVER;
	}
}
