package ohheck.table;

import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.parley.Parley;
import ohheck.platform.Audio;
import ohheck.rules.Card;
import ohheck.rules.Rank;

/*
 * One draw of a parley's sudden death, taken slowly: the house's card turns over, then the other player's, and you are
 * told what beats it. Then it waits for you to drag a card from the deck to your place, where it lies face down for a few
 * heartbeats before it turns. The heart beats faster while you hold the card. What is drawn is settled from the start
 * (Parley.suddenDeath), so leaving and coming back changes nothing.
 */
final class SuddenDeath {

	enum Step {
		HOUSE(2.7f), HIS(3.1f), YOURS(Float.MAX_VALUE), HOLDING(4.3f), TOLD(2.6f);

		final float length;

		Step(float length) {
			this.length = length;
		}
	}

	static final Tween COMES = Tween.over(0.45f, Ease.OUT).after(0.8f), TURNS = Tween.over(0.6f, Ease.SMOOTH).after(1.7f), LANDS = Tween.over(0.25f, Ease.OUT),
			YOURS_TURNS = Tween.over(1.2f, Ease.IN).after(2.9f);
	static final Rectangle HIS_PLACE = new Rectangle(130, 150, 132, 177), HOUSE_PLACE = new Rectangle(310, 150, 132, 177),
			YOUR_PLACE = new Rectangle(490, 150, 132, 177), DECK = new Rectangle(800, 150, 132, 177);
	private static final float[] BEATS = { 0.4f, 1.2f, 1.9f, 2.5f, 3f, 3.4f };
	private static final float WAITING_BEAT = 1.5f, HOLDING_BEAT = 0.8f, GRAB_ROOM = 24, REACH = (YOUR_PLACE.x + DECK.x) / 2;

	final Card house, yours, his;
	final int winner;
	final String rival, need, odds, outcome;
	private final Audio audio;
	private final Vector2 held = new Vector2(), grabbedAt = new Vector2(), letGoAt = new Vector2();
	private Step step = Step.HOUSE;
	private float stepFor, letGoFor = LANDS.end(), beatIn;
	private boolean holding;

	SuddenDeath(Parley p, String rival, Audio audio) {
		List<Card> drawn = p.suddenDeath();
		house = drawn.get(0);
		yours = drawn.get(1);
		his = drawn.get(2);
		winner = p.winner();
		this.rival = rival;
		this.audio = audio;
		need = need();
		odds = p.winningCards() + " of the " + p.cardsLeft() + " cards left would win.";
		outcome = switch (winner) {
		case Parley.YOU -> "You take it!";
		case Parley.HIM -> rival + " takes it.";
		default -> "Dead even. Draw again.";
		};
		audio.play(Audio.Effect.THUMP);
		audio.buzz(Audio.Buzz.THUD);
	}

	private String need() {
		String suit = house.suit().name().toLowerCase(Locale.US), aSuit = suit.substring(0, suit.length() - 1);
		boolean ace = his.rank() == Rank.ACE;
		if (his.suit() == house.suit()) {
			return ace ? "Nothing beats that." : "You need a " + aSuit + " above the " + rank(his) + ".";
		}
		return ace ? "You need any " + aSuit + "." : "You need any " + aSuit + ", or a card above the " + rank(his) + ".";
	}

	private static String rank(Card c) {
		return c.rank().strength() > Rank.TEN.strength() ? c.rank().name().toLowerCase(Locale.US) : c.code().substring(0, c.code().length() - 1);
	}

	Step step() {
		return step;
	}

	float stepFor() {
		return stepFor;
	}

	boolean told() {
		return step == Step.TOLD;
	}

	boolean holding() {
		return holding;
	}

	boolean update(float dt) {
		float before = stepFor;
		stepFor += dt;
		letGoFor += dt;
		sound(before);
		if (stepFor < step.length) {
			return false;
		}
		if (told()) {
			return true;
		}
		enter(Step.values()[step.ordinal() + 1]);
		return false;
	}

	private void enter(Step next) {
		step = next;
		stepFor = 0;
		beatIn = 0;
		if (next == Step.TOLD) {
			tell();
		}
	}

	private void tell() {
		switch (winner) {
		case Parley.YOU -> audio.play(Audio.Effect.BELL);
		case Parley.HIM -> audio.play(Audio.Effect.THUMP);
		default -> audio.play(Audio.Effect.KNOCK);
		}
		audio.buzz(Audio.Buzz.DOUBLE);
	}

	private boolean passes(float before, float moment) {
		return before < moment && stepFor >= moment;
	}

	private void sound(float before) {
		switch (step) {
		case HOUSE, HIS -> {
			if (passes(before, COMES.start())) {
				audio.play(Audio.Effect.SWEEP);
			}
			if (passes(before, TURNS.start())) {
				audio.play(Audio.Effect.PLAY_CARD);
			}
		}
		case YOURS -> {
			beatIn -= stepFor - before;
			if (beatIn <= 0) {
				beat();
				beatIn = holding ? HOLDING_BEAT : WAITING_BEAT;
			}
		}
		case HOLDING -> {
			for (float at : BEATS) {
				if (passes(before, at)) {
					beat();
				}
			}
		}
		case TOLD -> {
		}
		}
	}

	private void beat() {
		audio.play(Audio.Effect.DRUM);
		audio.buzz(Audio.Buzz.HEARTBEAT);
	}

	void touch(Vector2 at) {
		boolean onDeck = at.x > DECK.x - GRAB_ROOM && at.x < DECK.x + DECK.width + GRAB_ROOM && at.y > DECK.y - GRAB_ROOM && at.y < DECK.y + DECK.height + GRAB_ROOM;
		if (step == Step.YOURS && onDeck) {
			holding = true;
			grabbedAt.set(at);
			held.set(DECK.x, DECK.y);
			beatIn = Math.min(beatIn, HOLDING_BEAT / 2);
			audio.play(Audio.Effect.TICK);
			audio.buzz(Audio.Buzz.TICK);
		}
	}

	void drag(Vector2 at) {
		if (holding) {
			held.set(DECK.x + at.x - grabbedAt.x, DECK.y + at.y - grabbedAt.y);
		}
	}

	void letGo() {
		if (!holding) {
			return;
		}
		holding = false;
		letGoFor = 0;
		letGoAt.set(held);
		if (held.x < REACH) {
			enter(Step.HOLDING);
			audio.play(Audio.Effect.PLAY_CARD);
		}
	}

	void drawForYou() {
		if (step == Step.YOURS) {
			holding = true;
			held.set(YOUR_PLACE.x, YOUR_PLACE.y);
			letGo();
		}
	}

	boolean yoursOnTheMove() {
		return step == Step.YOURS && (holding || !LANDS.done(letGoFor)) || step.ordinal() >= Step.HOLDING.ordinal();
	}

	Vector2 yoursAt() {
		if (holding) {
			return held;
		}
		Rectangle home = step == Step.YOURS ? DECK : YOUR_PLACE;
		return held.set(LANDS.value(letGoFor, letGoAt.x, home.x), LANDS.value(letGoFor, letGoAt.y, home.y));
	}

	float yoursTurned() {
		if (told()) {
			return 1;
		}
		return step == Step.HOLDING ? YOURS_TURNS.progress(stepFor) : 0;
	}

	String tag() {
		return "level:" + step.name().toLowerCase(Locale.US);
	}
}
