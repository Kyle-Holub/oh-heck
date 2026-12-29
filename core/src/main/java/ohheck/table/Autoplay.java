package ohheck.table;

import java.util.Random;

import com.badlogic.gdx.math.Rectangle;

import ohheck.platform.GameOptions;
import ohheck.players.Bot;
import ohheck.players.Difficulty;
import ohheck.players.Seating;
import ohheck.rules.Card;
import ohheck.rules.Match;
import ohheck.rules.Move;

/* Plays your seat in the screenshot run, through the same taps a person would make. */
final class Autoplay implements TableFlow.Listener {

	private static final float MOVE_DELAY = 1.2f, RESULTS_WAIT = 2.7f, MENU_WAIT = 1.5f;
	private static final int MENU_DEMO_HAND = 6;

	private final TableScene screen;
	private final TableInput input;
	private final OverlayTargets targets;
	private final GameOptions options;
	private final Bot bot = Bot.of(Difficulty.NORMAL, new Random(7));
	private float timer;
	private boolean menuShown;

	Autoplay(TableScene screen, TableInput input, OverlayTargets targets, GameOptions options) {
		this.screen = screen;
		this.input = input;
		this.targets = targets;
		this.options = options;
	}

	@Override
	public void beforeDeal(Match m) {
		while (m.phase() != Match.Phase.HAND_OVER && m.phase() != Match.Phase.GAME_OVER
				&& options.skipHands.contains(m.handIndex() + 1)) {
			while (m.phase() != Match.Phase.HAND_OVER) {
				m.apply(bot.chooseMove(m.view(m.currentSeat())));
			}
			m.nextHand();
		}
	}

	void update(float dt) {
		TableFlow flow = screen.flow();
		if (flow.yourTurnToBid() || flow.yourTurnToPlay() || flow.yourTurnToPick() || flow.yourTurnToSwap() || flow.yourTurnToChoose()) {
			yourTurn(dt);
		} else if (flow.state() == TableState.RESULTS) {
			onResults(flow.stateTime());
		}
	}

	void whilePaused(float dt) {
		timer += dt;
		if (timer > MENU_WAIT) {
			timer = 0;
			tapCentre(targets.menuItem(MenuItem.RESUME));
		}
	}

	private void yourTurn(float dt) {
		Match m = screen.match();
		timer += dt;
		if (!menuShown && m.handIndex() == MENU_DEMO_HAND && m.phase() == Match.Phase.BIDDING) {
			openMenu();
			return;
		}
		boolean waitingForBids = m.phase() == Match.Phase.BIDDING && !screen.flow().handSorted();
		if (timer < MOVE_DELAY || waitingForBids) {
			return;
		}
		timer = 0;
		move(m);
	}

	private void openMenu() {
		menuShown = true;
		timer = 0;
		tapCentre(targets.button(OverlayTargets.Button.MENU));
	}

	private void move(Match m) {
		if (m.choosing()) {
			tapCentre(targets.button(bot.keeps(m.view(Seating.YOU)) ? OverlayTargets.Button.KEEP_CARD : OverlayTargets.Button.TAKE_HIDDEN));
		} else if (m.swapping()) {
			swapWidow(m);
		} else if (m.pickingTrump()) {
			tapCentre(targets.suit(bot.chooseTrump(m.view(Seating.YOU))));
		} else if (m.phase() == Match.Phase.BIDDING) {
			int b = bot.chooseBid(m.view(Seating.YOU));
			tapCentre(targets.bid(b));
		} else {
			playCard(m);
		}
	}

	private void swapWidow(Match m) {
		Move.SwapWidow swap = bot.chooseSwap(m.view(Seating.YOU));
		if (swap.give() == null) {
			tapCentre(targets.button(OverlayTargets.Button.KEEP_HAND));
		} else if (targets.widowChoice() < 0) {
			tapCentre(targets.widowCard(m.widow().indexOf(swap.take())));
		} else {
			tapCentre(screen.layout().handRects.get(screen.layout().handOrder.indexOf(swap.give())));
		}
	}

	private void playCard(Match m) {
		Card c = bot.choosePlay(m.view(Seating.YOU));
		int i = screen.layout().handOrder.indexOf(c);
		tapCentre(i >= 0 ? screen.layout().handRects.get(i) : null);
	}

	private void onResults(float shownFor) {
		if (shownFor >= RESULTS_WAIT && screen.reviewing() == OverlayTargets.REVIEW_CLOSED) {
			input.tap(screen.layout().w / 2, screen.layout().h / 2);
		}
	}

	private void tapCentre(Rectangle r) {
		if (r != null && r.width > 0) {
			input.tap(r.x + Math.min(r.width, 30) / 2, r.y + r.height / 2);
		}
	}
}
