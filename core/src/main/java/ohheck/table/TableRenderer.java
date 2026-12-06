package ohheck.table;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.Painter;

/*
 * Everything seen at the table, drawn in layers from the felt up: the counters and placards, the cards, the panel
 * for the moment (TableState's overlay), the practice tip, the flourishes, then the menu or a hint, the sign and the
 * light the table arrives through. It keeps the parts that draw: the overlays, the cards, the table's furniture and
 * the effects.
 */
final class TableRenderer {

	final TableOverlays overlays;
	final TableEffects effects;
	private final TableScene scene;
	private final TableSession session;
	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final CardArt art;
	private final TableDrawing drawing;
	private final CardSprites cards = new CardSprites();

	TableRenderer(GameHost game, Painter paint, TableScene scene, OverlayTargets targets, TableSession session) {
		this.scene = scene;
		this.session = session;
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.art = new CardArt(batch, assets);
		this.overlays = new TableOverlays(paint, scene, scene.layout(), art, targets);
		this.effects = new TableEffects(paint, art, scene, game.audio(), overlays.ending(), session.kind, session.sign,
				!game.options().autoplayHuman);
		this.drawing = new TableDrawing(scene, paint, art, game.post(), game.settings());
	}

	void update(float dt) {
		overlays.update(dt);
		effects.update(dt, session.recorder.newHighScore());
		drawing.updateMotes(dt, scene.flow().trumpFaceUp() && !gameOver());
	}

	boolean animating() {
		return effects.animating() || cards.moving(scene.time()) || overlays.refusing();
	}

	void arrange(float w, float h) {
		scene.layout().resize(w, h);
		drawing.layoutHand();
		drawing.noticeBids();
		cards.update(scene, scene.time());
	}

	void draw(float w, float h) {
		boolean menu = scene.input().menuOpen();
		batch.draw(assets.table, 0, 0, w, h);
		effects.drawTension(w, h);
		drawTable();
		effects.drawFireworks();
		if (!menu) {
			overlays.drawMenuButton();
			scene.state().drawOverlay(scene, overlays, session.recorder.newHighScore());
			if (scene.tip() != null) {
				overlays.drawTip(scene.tip());
			}
		}
		effects.drawShowerAndSparks();
		if (menu) {
			overlays.drawMenu();
		} else {
			overlays.drawHint();
		}
		effects.drawEdgesAndSign(w, h);
		session.drawFinale(paint, w, h);
		effects.drawArrival(w, h);
	}

	private void drawTable() {
		TableFlow flow = scene.flow();
		drawing.tally();
		drawing.bidTracker();
		drawing.trump(gameOver());
		effects.drawCrack();
		drawing.widow();
		for (int seat = 0; seat < scene.match().players(); seat++) {
			drawing.seat(seat);
		}
		drawing.momentum();
		effects.drawHitFlash();
		if (flow.state() == TableState.TRICK) {
			TrickView.drawTrickWon(art, assets, scene.layout(), scene.match(), flow.stateTime());
		}
		if (flow.state() == TableState.VERSUS || flow.state() == TableState.PICK_DEALER && !DealerPick.landed(flow.stateTime())) {
			return;
		}
		cards.draw(batch, assets, art, scene.match(), flow.trumpFaceUp(), scene.time(), paint.fade());
		if (flow.isDealing()) {
			flow.deal().drawDeck(batch, assets, art, scene.layout());
		}
	}

	private boolean gameOver() {
		return scene.state() == TableState.GAME_OVER;
	}
}
