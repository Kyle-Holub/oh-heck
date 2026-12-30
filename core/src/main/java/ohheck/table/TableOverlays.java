package ohheck.table;

import java.util.function.IntPredicate;

import com.badlogic.gdx.graphics.g2d.BitmapFont;

import ohheck.campaign.PracticeCoach;
import ohheck.players.Seating;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* The panels drawn over the table, each a part of its own that a TableState shows, and the passing hint. */
final class TableOverlays {

	private static final float HINT_TIME = 2.2f, HINT_H = 40, HINT_PAD = 16;

	final TableButtons buttons;
	final PauseMenu menu;
	final VersusBanner versus;
	private VersusBanner.Sides duel;
	final TrumpPicker trump;
	final WidowPanel widow;
	final ChoicePanel choice;
	final HandResults results;
	final TrickReview review;
	final ShotPanel shot;
	final GameEndPanels ending;
	private final Painter paint;
	private final TableScene scene;
	private final OverlayTargets targets;
	private final BidPopup bidPopup;
	private final TipBubble tipBubble;
	private final DealerCoin dealerCoin;
	private final DealerCards dealerCards;
	private final HalfwaySlate halfway;
	private final IntPredicate legalBid = this::bidOk;
	private String hint = "";
	private float hintTime;

	TableOverlays(Painter paint, TableScene scene, OverlayTargets targets) {
		this.paint = paint;
		this.scene = scene;
		this.targets = targets;
		buttons = new TableButtons(paint, scene, targets);
		menu = new PauseMenu(paint, scene, targets);
		versus = new VersusBanner(paint);
		trump = new TrumpPicker(paint, scene, targets);
		widow = new WidowPanel(paint, scene, targets);
		choice = new ChoicePanel(paint, scene, targets);
		ending = new GameEndPanels(paint, scene, targets);
		results = new HandResults(paint, scene, targets, ending);
		review = new TrickReview(paint, scene, targets);
		shot = new ShotPanel(paint, scene, targets);
		bidPopup = new BidPopup(paint);
		tipBubble = new TipBubble(paint, scene, targets);
		dealerCoin = new DealerCoin(paint, scene);
		dealerCards = new DealerCards(paint, scene);
		halfway = new HalfwaySlate(paint, scene);
	}

	void drawVersus(TableScene s) {
		if (duel == null) {
			duel = new VersusBanner.Sides(s.cast().name(1), "Champion", s.cast().name(Seating.YOU), "Challenger", "VS");
		}
		versus.in(Palette.SPARKLE);
		versus.draw(duel, s.stateTime(), s.layout().w, s.layout().h);
	}

	void hint(String s) {
		hint = s;
		hintTime = HINT_TIME;
	}

	void update(float dt) {
		hintTime -= dt;
		bidPopup.step(dt);
	}

	void drawHint() {
		if (hintTime <= 0) {
			return;
		}
		BitmapFont f = paint.ui(1.15f);
		paint.glyphs.setText(f, hint);
		float pw = paint.glyphs.width + 2 * HINT_PAD, ph = HINT_H;
		float px = (scene.layout().w - pw) / 2, py = scene.layout().hintY();
		paint.frame(paint.assets.panel, px, py, pw, ph);
		f.setColor(Palette.GOLD);
		paint.textIn(f, hint, paint.box(px, py, pw, ph));
	}

	private boolean bidOk(int b) {
		return scene.match().isLegalBid(b) && scene.bidAllowed(b);
	}

	void refuseBid(int b) {
		bidPopup.refuse(b);
	}

	boolean refusing() {
		return bidPopup.refusing();
	}

	void drawBidPanel() {
		bidPopup.draw(scene.layout().w / 2, scene.layout().centreY(), scene.match().handSize(), legalBid, targets.bids());
	}

	void drawTip(PracticeCoach.Tip tip) {
		tipBubble.draw(tip, scene.match(), ending.ranked());
	}

	void drawDealerPick(float t) {
		if (scene.flow().pick().coin()) {
			dealerCoin.draw(t, scene.match());
		} else {
			dealerCards.draw(t, scene.match());
		}
	}

	void drawHalfway(float t) {
		halfway.draw(scene.match(), ending.ranked(), t);
	}
}
