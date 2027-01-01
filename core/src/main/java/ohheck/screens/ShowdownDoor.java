package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.Door;
import ohheck.platform.Audio;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A champion's door, round the corner from his chapter's tables, with a socket in its frame for every seal it takes. The
 * first time you come with all it asks, the last seals are stamped in, the lock gives, what held it shut comes crashing
 * down and the lights catch. From then on a tap swings it open and you go through. This keeps how far that has got, and
 * its sounds; RoomScene draws it, or CastleScene for the last chapter's.
 */
final class ShowdownDoor {

	static final int LATE_SEALS = 3;
	static final float FALLS = 1.75f, LANDS = 2.17f, SETTLES = 1.6f;
	private static final float FIRST_STAMP = 0.4f, STAMP_EVERY = 0.4f, UNLATCHES = 1.7f, OVER = 4.2f, THROUGH = 2.4f;
	private static final float SEAM_SHUT = 0.3f, SHAKE = 3, SHAKE_FOR = 0.28f, RATTLE = 3, RATTLES = 4;
	private static final float[] LIGHTS_CATCH = { 2.3f, 2.55f };
	private static final Tween BRIGHTENS = Tween.over(0.4f, Ease.SMOOTH).after(2.4f), SEAM_WAKES = Tween.over(0.8f, Ease.SMOOTH).after(1.8f),
			HOT = Tween.over(0.3f, Ease.OUT), SWINGS = Tween.over(1.5f, Ease.SMOOTH).after(0.35f), ZOOMS = Tween.over(1.6f, Ease.SMOOTH).after(0.8f),
			WHITENS = Tween.over(0.6f, Ease.SMOOTH).after(1.8f);

	private enum Phase {
		SHUT, UNLOCKING, OPEN, ENTERING
	}

	private final Painter paint;
	private final Audio audio;
	private final DoorScene tavern, castle;
	private final Matrix4 room = new Matrix4();
	private final Color light = new Color(Color.WHITE);
	private DoorScene scene;
	private Chapter chapter;
	private Phase phase = Phase.SHUT;
	private int seals, asked;
	private float phaseFor, rattleFor = Padlock.JIGGLE.end();

	ShowdownDoor(Painter paint, Audio audio) {
		this.paint = paint;
		this.audio = audio;
		tavern = new RoomScene(paint);
		castle = new CastleScene(paint);
		scene = tavern;
	}

	void show(Chapter c, Campaign progress, boolean barSeenOff) {
		chapter = c;
		scene = c.castle() ? castle : tavern;
		scene.show(c);
		asked = c.showdownSeals;
		seals = Math.min(asked, progress.seals(c));
		Color.rgb888ToColor(light, Cosmetic.of(c).sparkle);
		enter(progress.ready(c, Door.DUEL) && barSeenOff ? Phase.OPEN : Phase.SHUT);
	}

	private void enter(Phase next) {
		phase = next;
		phaseFor = 0;
	}

	void unlock() {
		enter(Phase.UNLOCKING);
	}

	void go() {
		enter(Phase.ENTERING);
		audio.play(Audio.Effect.DOOR);
	}

	void rattle() {
		rattleFor = 0;
		Padlock.rattle(audio);
	}

	boolean busy() {
		return phase == Phase.UNLOCKING || phase == Phase.ENTERING;
	}

	boolean entering() {
		return phase == Phase.ENTERING;
	}

	boolean opensAt(float x, float y) {
		return scene.at().contains(x, y);
	}

	boolean open() {
		return phase == Phase.OPEN;
	}

	String tag() {
		return "showdown:" + switch (phase) {
		case SHUT -> "shut";
		case UNLOCKING -> phaseFor < LANDS ? "unlocking" : "unlocked";
		case OPEN -> "open";
		case ENTERING -> "entering";
		} + ":" + chapter().number();
	}

	boolean update(float dt) {
		rattleFor += dt;
		float before = phaseFor;
		phaseFor += dt;
		if (phase == Phase.UNLOCKING) {
			soundTheUnlocking(before);
			if (phaseFor >= OVER) {
				enter(Phase.OPEN);
			}
		}
		if (phase == Phase.ENTERING && passes(before, ZOOMS.start())) {
			audio.play(Audio.Effect.WHOOSH);
		}
		return phase == Phase.ENTERING && phaseFor >= THROUGH;
	}

	private boolean passes(float before, float moment) {
		return before < moment && phaseFor >= moment;
	}

	private void soundTheUnlocking(float before) {
		for (int i = 0; i < LATE_SEALS; i++) {
			if (passes(before, FIRST_STAMP + i * STAMP_EVERY)) {
				audio.play(Audio.Effect.STAMP);
				audio.buzz(Audio.Buzz.TAP);
			}
		}
		if (passes(before, UNLATCHES)) {
			audio.play(Audio.Effect.LATCH);
		}
		if (passes(before, LANDS)) {
			audio.play(Audio.Effect.THUMP);
			audio.play(Audio.Effect.CRACK);
			audio.buzz(Audio.Buzz.THUD);
		}
		for (float moment : LIGHTS_CATCH) {
			if (passes(before, moment)) {
				audio.play(Audio.Effect.WHUMP);
			}
		}
	}

	Chapter chapter() {
		return chapter;
	}

	Color light() {
		return light;
	}

	int asked() {
		return asked;
	}

	int seals() {
		return seals;
	}

	private float shownBy(Tween change) {
		return switch (phase) {
		case SHUT -> 0;
		case UNLOCKING -> change.progress(phaseFor);
		case OPEN, ENTERING -> 1;
		};
	}

	float brightened() {
		return shownBy(BRIGHTENS);
	}

	float lit(int which) {
		return shownBy(BRIGHTENS.after(LIGHTS_CATCH[which]));
	}

	float seam() {
		return Ease.lerp(SEAM_SHUT, 1, shownBy(SEAM_WAKES));
	}

	float opened() {
		return phase == Phase.ENTERING ? SWINGS.progress(phaseFor) : 0;
	}

	float entered() {
		return phase == Phase.ENTERING ? ZOOMS.progress(phaseFor) : 0;
	}

	float pressed(int i) {
		int late = i - (asked - LATE_SEALS);
		if (phase != Phase.UNLOCKING || late < 0) {
			return 1;
		}
		return HOT.progress(phaseFor - FIRST_STAMP - late * STAMP_EVERY + HOT.end());
	}

	float sinceFalling() {
		return switch (phase) {
		case SHUT -> -1;
		case UNLOCKING -> phaseFor - FALLS;
		case OPEN, ENTERING -> SETTLES;
		};
	}

	float sinceLanding() {
		return phase == Phase.UNLOCKING ? phaseFor - LANDS : -1;
	}

	float rattled() {
		float t = Padlock.JIGGLE.progress(rattleFor);
		return RATTLE * MathUtils.sin(t * RATTLES * MathUtils.PI2) * (1 - t);
	}

	float shaken() {
		float since = sinceLanding();
		return since > 0 && since < SHAKE_FOR ? SHAKE * MathUtils.sin(since * 90) * (1 - since / SHAKE_FOR) : 0;
	}

	void draw(float top, float w, float time) {
		room.set(paint.batch.getTransformMatrix());
		scene.draw(this, top, w, time);
		paint.batch.setTransformMatrix(room);
		if (phase == Phase.ENTERING) {
			paint.rect(0, 0, w, top, paint.faded(Palette.LAMP, WHITENS.progress(phaseFor)));
		}
	}
}
