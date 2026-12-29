package ohheck.screens;

import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Glide;
import ohheck.anim.Tween;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.fx.FallingCards;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.ui.Assets;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.Pulse;
import ohheck.ui.TipPanel;

/*
 * The campaign's map. Arriving from the Play menu, the eye looks out into mist and sparkles, then drops through them to a
 * map inlaid in the tavern table (ChapterMap): a tavern for each chapter, marked by a brass medallion, the road between
 * them laying itself in, and a lamp over the current chapter that moves on when the next one opens. A tapped tavern
 * starts the way into its chapter (SealWhirl); a locked one jiggles its padlock. The first time the map is seen, a few
 * tips over it, as in the practice round, show how the campaign goes. Once every chapter is cleared, the road runs on
 * past the last tavern (laid in before the eye the first time, as the Gauntlet is unveiled: GauntletUnveiling), the lamp
 * moves on to the Gauntlet, leaving the chapters' map in full light, and an arrow at the map's right edge slides it along
 * to its second part, the Gauntlet's; one at the left slides it back.
 */
public final class MapView {

	private static final String GAUNTLET_LINE = "The champions are beaten. The Gauntlet awaits.",
			GAUNTLET_NOTE = "The Gauntlet is coming soon.";

	private static final float UNFOLD_LENGTH = 2.1f, TILT_FROM = 82f, DROP = 0.95f, MIST_LIFT = 1.5f, MIST_DEPTH = 700f, FAR = 1400f,
			NEAR = 700f;
	private static final Pulse NEXT_GLOWS = new Pulse(0.8f, 0.2f, 2f);
	private static final Tween LOOK_DOWN = Tween.over(1.7f, Ease.OUT), MIST_FLY = Tween.over(1.7f, Ease.SMOOTH), MAP_LIGHT = Tween.over(0.9f, Ease.SMOOTH),
			INKING = Tween.over(0.7f, Ease.SMOOTH).after(1.6f),
			SEALS = Tween.over(0.4f, Ease.OUT).after(1.7f), HEADER_IN = Tween.over(0.6f, Ease.SMOOTH).after(0.1f);
	private static final int REVEAL_SPARKS = 90, EMBER_SPARKS = 1;
	private static final float TIP_GLOW = 70, NAMED_GLOW = 0.8f, IMPACT_FLASH = 0.45f;
	private static final float LAMP_FOLLOW = 2.5f, REVEAL_WAIT = 0.9f, REVEAL_LEN = 1.6f, REVEAL_FLIP_FROM = 0.35f, REVEAL_FLIP = 0.5f,
			REVEAL_TURNED = REVEAL_FLIP_FROM + REVEAL_FLIP / 2;

	private record MapTip(String id, String text, Chapter about) {
	}

	private static final List<MapTip> INTRO = List.of(
			new MapTip("welcome", "Welcome to the campaign. Each sigil on the map is a tavern with its own unique playstyle.", null),
			new MapTip("road", "Beat a tavern's champion in a showdown to unlock the road ahead.", Chapter.TWO),
			new MapTip("begin", "Tap the first sigil to begin.", Chapter.ONE));

	private enum Mode {
		UNFOLDING, INTRO, NOTE, UNVEILING, MAP
	}

	private final GameHost game;
	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final SealWhirl whirl;
	private final Sparks sparks;
	private final FallingCards mist;
	private final MenuChrome chrome;
	private final ChapterMap map;
	private final TipPanel tips;
	private final GauntletUnveiling unveiling = new GauntletUnveiling();
	private final Consumer<GauntletUnveiling.Moment> onUnveiling = this::unveilingMoment;
	private final Rectangle backButton = new Rectangle(), arrow = new Rectangle(), noteAbout = new Rectangle(), gauntletSide = new Rectangle();
	private final Matrix4 zoom = new Matrix4(), still = new Matrix4(), panned = new Matrix4();
	private final Vector2 zoomSpot = new Vector2(), screenCentre = new Vector2(), roadTip = new Vector2();
	private final Glide pan = new Glide(Tween.over(0.9f, Ease.SMOOTH), 0);
	private Chapter revealing, jigglingSeal;
	private float unfoldFor = UNFOLD_LENGTH, jiggleFor = Padlock.JIGGLE.end(), revealFor = REVEAL_LEN, lampAt = -1;
	private float w = BaseScreen.WORLD_W, h = BaseScreen.WORLD_H;
	private String note;
	private int introAt = -1;

	MapView(GameHost game, Painter paint, SealWhirl whirl, Sparks sparks, FallingCards mist) {
		this.game = game;
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.whirl = whirl;
		this.sparks = sparks;
		this.mist = mist;
		chrome = new MenuChrome(paint);
		map = new ChapterMap(paint);
		tips = new TipPanel(paint);
	}

	void resize(float width, float height) {
		w = width;
		h = height;
	}

	void show() {
		if (revealing == null || revealFor >= REVEAL_LEN) {
			lampAt = lampTarget(progress());
		}
	}

	void unfold() {
		unfoldFor = 0;
		pan.snapTo(0);
	}

	void reveal(Chapter next) {
		revealing = next;
		revealFor = -REVEAL_WAIT;
		lampAt = next == null ? lampAt : next.ordinal() - 1;
		if (next == null && progress().allCleared()) {
			unveiling.start();
			pan.snapTo(0);
		}
	}

	public void introduce() {
		introAt = 0;
	}

	public void endIntro() {
		introAt = -1;
	}

	Rectangle marker(Chapter c) {
		return map.marker(c);
	}

	private Campaign progress() {
		return game.records().campaign();
	}

	private MapTip introTip() {
		return introAt >= 0 && !whirl.running() && LOOK_DOWN.done(unfoldFor) ? INTRO.get(introAt) : null;
	}

	private void nextIntroTip() {
		introAt++;
		if (introAt >= INTRO.size()) {
			introAt = -1;
			game.settings().setCampaignIntroSeen(true);
		}
	}

	private Mode mode() {
		if (!LOOK_DOWN.done(unfoldFor)) {
			return Mode.UNFOLDING;
		}
		if (introTip() != null) {
			return Mode.INTRO;
		}
		if (note != null) {
			return Mode.NOTE;
		}
		return unveiling.running() ? Mode.UNVEILING : Mode.MAP;
	}

	boolean busy() {
		Mode m = mode();
		return m == Mode.UNFOLDING || m == Mode.UNVEILING || !pan.done();
	}

	String stateTag() {
		return switch (mode()) {
		case UNFOLDING -> "unfolding";
		case INTRO -> "map:" + introTip().id();
		case NOTE -> "campaign:note";
		case UNVEILING -> "unveiling";
		case MAP -> mapTag();
		};
	}

	private String mapTag() {
		if (!progress().allCleared() || !pan.done()) {
			return "campaign";
		}
		return pan.target() > 0 ? "campaign:gauntlet" : "campaign:cleared";
	}

	void tap(float x, float y) {
		switch (mode()) {
		case UNFOLDING -> {
		}
		case INTRO -> nextIntroTip();
		case NOTE -> note = null;
		case UNVEILING -> unveiling.finish();
		case MAP -> tapMap(x, y);
		}
	}

	public void back() {
		switch (mode()) {
		case NOTE -> note = null;
		case UNVEILING -> unveiling.finish();
		case UNFOLDING, INTRO, MAP -> leave();
		}
	}

	private void leave() {
		if (pan.target() > 0) {
			pan.send(0);
		} else {
			game.back();
		}
	}

	private void tapMap(float x, float y) {
		if (backButton.contains(x, y)) {
			leave();
		} else if (arrow.contains(x, y)) {
			pan.send(1 - pan.target());
			game.audio().play(Audio.Effect.WHOOSH);
		} else if (!pan.done()) {
			return;
		} else if (pan.target() == 0) {
			tapChapter(x, y);
		} else if (map.gauntlet().contains(x + w, y)) {
			note = GAUNTLET_NOTE;
		}
	}

	private void tapChapter(float x, float y) {
		for (Chapter c : Chapter.values()) {
			if (!progress().onMap(c) || !map.marker(c).contains(x, y)) {
				continue;
			}
			if (progress().open(c)) {
				whirl.enter(c, progress().complete(c));
			} else {
				jigglingSeal = c;
				jiggleFor = 0;
				Padlock.rattle(game.audio());
			}
			return;
		}
	}

	void update(float dt) {
		unfoldFor += dt;
		pan.update(dt);
		jiggleFor += dt;
		stepReveal(dt);
		unveiling.update(dt, onUnveiling);
		if (!LOOK_DOWN.done(unfoldFor)) {
			flyThroughMist(dt);
		}
	}

	private void stepReveal(float dt) {
		float was = revealFor;
		revealFor += dt;
		if (unveiling.running()) {
			lampAt = Chapter.FOUR.ordinal() + unveiling.road();
		} else if (revealing == null || revealFor >= REVEAL_FLIP_FROM) {
			lampAt += (lampTarget(progress()) - lampAt) * Math.min(1, dt * LAMP_FOLLOW);
		}
		if (revealing != null && was < REVEAL_TURNED && revealFor >= REVEAL_TURNED) {
			burstAt(map.marker(revealing), Audio.Effect.LATCH);
		}
	}

	private void unveilingMoment(GauntletUnveiling.Moment m) {
		switch (m) {
		case OPENS -> burstAt(map.marker(Chapter.FOUR), Audio.Effect.LATCH);
		case ROAD -> game.audio().play(Audio.Effect.SWEEP);
		case FOLLOW -> game.audio().play(Audio.Effect.WHOOSH);
		case EMBER -> sparks.burst(map.roadTip(unveiling.road(), roadTip).x, roadTip.y, EMBER_SPARKS);
		case LANDS -> {
			burstAt(map.gauntlet(), Audio.Effect.THUMP);
			game.audio().buzz(Audio.Buzz.THUD);
		}
		case EMBLEM -> game.audio().play(Audio.Effect.COIN);
		case NAMED -> game.audio().play(Audio.Effect.MEDAL);
		case DONE -> pan.snapTo(1);
		}
	}

	private void burstAt(Rectangle r, Audio.Effect sound) {
		sparks.burst(r.x + r.width / 2, r.y + r.height / 2, REVEAL_SPARKS);
		game.audio().play(sound);
	}

	private void flyThroughMist(float dt) {
		float depth = MIST_FLY.progress(unfoldFor) * MIST_DEPTH;
		mist.fly(depth, depth - MIST_FLY.progress(unfoldFor - FallingCards.STREAK_STEP) * MIST_DEPTH);
		mist.update(dt, w, h);
	}

	private float pan() {
		return unveiling.running() ? unveiling.follow() : pan.value();
	}

	void draw(float time) {
		Campaign progress = progress();
		float top = h - MenuChrome.HEADER_H;
		map.layout(w, top);
		if (LOOK_DOWN.done(unfoldFor)) {
			drawSeals(progress, top, time);
			drawArrow(progress, top, time);
		} else {
			drawUnfolding(progress);
		}
		drawHeader();
		drawTips();
		if (unveiling.running()) {
			paint.flash(w, h, IMPACT_FLASH * unveiling.impact());
		}
	}

	private void drawHeader() {
		chrome.header("Campaign", backButton, w, h);
		float veil = 1 - HEADER_IN.progress(unfoldFor);
		if (veil > 0) {
			paint.rect(0, h - MenuChrome.HEADER_H - 2, w, MenuChrome.HEADER_H + 2, paint.faded(Color.BLACK, veil));
		}
	}

	private void drawTips() {
		MapTip tip = introTip();
		if (tip != null) {
			tips.draw(tip.text(), tip.about() == null ? null : map.marker(tip.about()), w, h);
		}
		if (note != null) {
			tips.draw(note, noteAbout.set(map.gauntlet()).setX(map.gauntlet().x - pan() * w), w, h);
		}
	}

	private void drawUnfolding(Campaign progress) {
		float down = LOOK_DOWN.progress(unfoldFor), tilt = TILT_FROM * (1 - down), distance = MathUtils.lerp(FAR, NEAR, down);
		float table = 0.4f * MAP_LIGHT.progress(unfoldFor), drop = -(1 - down) * h * DROP;
		batch.setColor(table, table, table, 1);
		batch.draw(assets.table, 0, drop, w, h);
		batch.setColor(Color.WHITE);
		map.drawMap(tilt, distance, MAP_LIGHT.progress(unfoldFor), drop);
		drawLamps(progress, MAP_LIGHT.progress(unfoldFor), tilt, distance, drop);
		float mistY = h / 2 + down * h * MIST_LIFT;
		mist.drawMist(batch, w / 2, mistY);
		mist.draw(batch, w / 2, mistY);
	}

	private void drawSeals(Campaign progress, float top, float time) {
		Chapter entering = whirl.chapter();
		if (entering != null) {
			map.marker(entering).getCenter(zoomSpot);
			screenCentre.set(w / 2, h / 2);
			batch.setTransformMatrix(Painter.lookInto(zoom, zoomSpot, screenCentre, whirl.zoomedIn(), whirl.scale()));
		} else {
			batch.setTransformMatrix(panned.idt().translate(-pan() * w + unveiling.shakeX(), unveiling.shakeY(), 0));
		}
		map.drawMap(0, NEAR, 1, 0);
		if (progress.open(Chapter.FOUR)) {
			map.drawGauntletMap();
		}
		float seals = SEALS.progress(unfoldFor);
		map.drawTrail(progress, INKING.progress(unfoldFor), progress.allCleared() ? unveiling.road() : 0);
		drawMarkers(progress, seals, time);
		drawLamps(progress, MAP_LIGHT.progress(unfoldFor), 0, NEAR, 0);
		drawComplete(progress, seals);
		drawRoadTip();
		for (Chapter c : Chapter.values()) {
			float shown = seals * onMap(progress, c);
			map.drawLabel(progress, c, c == entering ? shown * (1 - whirl.zoomedIn()) : shown, opened(progress, c));
		}
		drawGauntletName(seals * unveiling.named());
		paint.centred(paint.ui(1.0f, Palette.CREAM, seals * unveiling.named()), GAUNTLET_LINE, w * 1.5f, top - 30);
		if (entering == null) {
			sparks.draw(batch, assets.glow);
		}
		batch.setTransformMatrix(still);
	}

	private void drawComplete(Campaign progress, float alpha) {
		for (Chapter c : Chapter.values()) {
			if (c != whirl.chapter() && progress.complete(c)) {
				map.drawComplete(c, alpha);
			}
		}
	}

	private void drawRoadTip() {
		float road = unveiling.road();
		if (!unveiling.running() || road <= 0 || road >= 1) {
			return;
		}
		map.roadTip(road, roadTip);
		paint.glowAt(roadTip.x, roadTip.y, TIP_GLOW, Palette.LAMP);
	}

	private void drawGauntletName(float alpha) {
		if (unveiling.running() && alpha > 0) {
			Rectangle g = map.gauntlet();
			float size = g.width * 4 * alpha;
			paint.glowAt(g.x + g.width / 2, g.y + g.height / 2, size, paint.faded(Palette.LAMP, NAMED_GLOW * (1 - alpha)));
		}
		map.drawGauntletLabel(alpha);
	}

	private void drawMarkers(Campaign progress, float seals, float time) {
		float pulse = NEXT_GLOWS.at(time);
		Chapter lit = current(progress);
		for (Chapter c : Chapter.values()) {
			if (c == whirl.chapter()) {
				if (c == lit) {
					map.drawGlow(c, seals * pulse * (1 - whirl.zoomedIn()));
				}
				continue;
			}
			if (progress.open(c)) {
				paint.pressable(map.marker(c));
			}
			map.drawMarker(c, seals * onMap(progress, c), opened(progress, c), c == jigglingSeal ? Padlock.JIGGLE.raw(jiggleFor) : 1, markerGlow(c, lit, pulse));
		}
		map.drawGauntlet(seals, lit == null ? pulse : 0, unveiling.landed(), unveiling.gathered());
	}

	private float markerGlow(Chapter c, Chapter lit, float pulse) {
		if (c == Chapter.FOUR && unveiling.running()) {
			return 2 * unveiling.flare();
		}
		return c == lit ? pulse : 0;
	}

	private void drawArrow(Campaign progress, float top, float time) {
		if (whirl.running() || introTip() != null || !progress.allCleared() || unveiling.running()) {
			arrow.set(0, 0, 0, 0);
			return;
		}
		paint.sideArrow(arrow, pan.target() == 0, w, top / 2, time);
	}

	private void drawLamps(Campaign progress, float alpha, float tilt, float distance, float drop) {
		if (!progress.allCleared()) {
			map.drawLamp(lampAt, alpha, tilt, distance, drop);
		} else if (paint.clipTo(gauntletSide.set(w, -h, 2 * w, 3 * h))) {
			map.drawLamp(lampAt, alpha, tilt, distance, drop);
			paint.unclip();
		}
	}

	private float onMap(Campaign progress, Chapter c) {
		if (!progress.onMap(c)) {
			return 0;
		}
		boolean justFound = c.ordinal() > 0 && Chapter.values()[c.ordinal() - 1] == revealing;
		return justFound ? opened(progress, revealing) : 1;
	}

	private float opened(Campaign progress, Chapter c) {
		boolean showing = c == revealing && revealFor < REVEAL_LEN;
		if (!progress.open(c)) {
			return 0;
		}
		return showing ? MathUtils.clamp((revealFor - REVEAL_FLIP_FROM) / REVEAL_FLIP, 0, 1) : 1;
	}

	private float lampTarget(Campaign progress) {
		Chapter c = current(progress);
		return progress.allCleared() || c == null ? ChapterMap.GAUNTLET : c.ordinal();
	}

	private static Chapter current(Campaign progress) {
		for (Chapter c : Chapter.values()) {
			if (progress.open(c) && !progress.cleared(c)) {
				return c;
			}
		}
		return null;
	}
}
