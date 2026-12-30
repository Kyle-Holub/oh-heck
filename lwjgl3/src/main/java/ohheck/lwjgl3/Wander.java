package ohheck.lwjgl3;

import java.io.PrintStream;
import java.util.List;
import java.util.Random;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;

import ohheck.OhHeckGame;
import ohheck.campaign.Chapter;
import ohheck.campaign.Door;
import ohheck.campaign.Stage;
import ohheck.campaign.TrickShot;
import ohheck.campaign.TrickShots;
import ohheck.platform.GameOptions;
import ohheck.rules.HandOrder;
import ohheck.rules.RuleSet;

/*
 * Taps, drags and goes back at random, from a seed, so the same seed always does the same things: what the Tour, which
 * never touches the screen, can't show. Every STAY frames it goes somewhere new, so it never gets stuck. It leaves the
 * title by itself, as a tap there may close the game. With an even seed a bot plays your cards as well, so games get
 * further than random taps would take them. Many taps slip a little before the finger lifts, about as far as a tap may.
 */
final class Wander implements Run {

	private static final float STEP = 1 / 15f, SPEED = 1.5f;
	private static final int JUMPS = 12, STAY = 160, TOUCH_EVERY = 4;
	private static final float DRAGS = 0.2f, SLIPS = 0.4f, BACKS = 0.02f;
	private static final int SLIP_FROM = 16, SLIP_RANGE = 5;

	private final OhHeckGame game;
	private final Random random;
	private final PrintStream log;
	private final List<Runnable> places;
	private int frames, jumps;

	Wander(OhHeckGame game, long seed, PrintStream log) {
		this.game = game;
		this.random = new Random(seed);
		this.log = log;
		places = List.of(game::showCampaign, game::showCampaign, this::chapter, this::chapter, this::campaignTable, this::campaignTable, this::trickShot,
				this::trickShot, this::customGame, this::customGame, game::newGame, () -> game.playPractice(false), game::showPlayMenu,
				game::showOptions, game::showGameSetup, () -> game.playParley(Chapter.ONE), () -> game.showHallOfFame(null), () -> game.showChapterCleared(anyChapter()));
	}

	static GameOptions options(long seed, GameOptions.FrameListener listener) {
		GameOptions o = Tour.options(listener);
		o.autoplayHuman = seed % 2 == 0;
		o.skipHands.clear();
		o.fixedStep = STEP;
		o.speed = SPEED;
		return o;
	}

	@Override
	public void onFrame(String state) {
		if (frames++ % STAY == 0) {
			jumps++;
			if (jumps == 1) {
				someProgress();
			}
			int place = random.nextInt(places.size());
			log.println("  goes to place " + place);
			places.get(place).run();
		} else if (state.equals("title") || state.equals("quitting")) {
			game.title().play();
		} else if (frames % TOUCH_EVERY == 0) {
			touch();
		}
	}

	@Override
	public boolean over() {
		return jumps >= JUMPS && frames % STAY == 0;
	}

	private void someProgress() {
		for (Chapter c : Chapter.values()) {
			if (random.nextBoolean()) {
				game.records().campaign().winThrough(c, anyOf(Stage.values()));
			}
			TrickShots.of(c).stream().filter(shot -> random.nextBoolean()).forEach(shot -> game.records().campaign().solve(shot.id));
		}
	}

	private void touch() {
		InputProcessor touches = Gdx.input.getInputProcessor();
		if (touches == null) {
			return;
		}
		int x = random.nextInt(Gdx.graphics.getWidth()), y = random.nextInt(Gdx.graphics.getHeight());
		float kind = random.nextFloat();
		if (kind < BACKS) {
			log.println("  goes back");
			touches.keyDown(Input.Keys.BACK);
			return;
		}
		log.println("  touches " + x + "," + y);
		touches.touchDown(x, y, 0, 0);
		if (kind < BACKS + DRAGS) {
			x = random.nextInt(Gdx.graphics.getWidth());
			y = random.nextInt(Gdx.graphics.getHeight());
			touches.touchDragged(x, y, 0);
		} else if (kind < BACKS + DRAGS + SLIPS) {
			x += SLIP_FROM + random.nextInt(SLIP_RANGE);
			y += random.nextInt(SLIP_RANGE);
		}
		if (Gdx.input.getInputProcessor() == touches) {
			touches.touchUp(x, y, 0, 0);
		}
	}

	private void chapter() {
		game.showCampaign();
		game.campaignScreen().chapter().open(anyChapter());
	}

	private void campaignTable() {
		Chapter chapter = anyChapter();
		Door door = anyOf(chapter.doors().toArray(new Door[0]));
		if (door == Door.PARLEY) {
			game.playParley(chapter);
		} else {
			game.playCampaign(chapter, door.first());
		}
	}

	private void trickShot() {
		game.playTrickShot(anyOf(TrickShots.of(anyChapter()).toArray(new TrickShot[0])));
	}

	private void customGame() {
		game.settings().customize(rules -> {
			RuleSet changed = rules.withOrder(anyOf(HandOrder.values())).withMostCards(1 + random.nextInt(RuleSet.USUAL_CARDS));
			for (RuleSet.Flag flag : RuleSet.Flag.values()) {
				changed = changed.with(flag, flag != RuleSet.Flag.SHORT && flag != RuleSet.Flag.KEEP && random.nextInt(3) == 0);
			}
			return changed;
		});
		game.newGame();
	}

	private Chapter anyChapter() {
		return anyOf(Chapter.values());
	}

	private <T> T anyOf(T[] choices) {
		return choices[random.nextInt(choices.length)];
	}
}
