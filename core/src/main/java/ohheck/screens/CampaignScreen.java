package ohheck.screens;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Briefing;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.Door;
import ohheck.campaign.SealsSeen;
import ohheck.campaign.Stage;
import ohheck.campaign.TrickShot;
import ohheck.campaign.TrickShots;
import ohheck.fx.Corridor;
import ohheck.fx.FallingCards;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.players.Player;
import ohheck.ui.BaseScreen;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TipPanel;

/*
 * The campaign. Arriving from the Play menu, the eye looks out into mist and sparkles, then drops through them to a
 * map inlaid in the tavern table (ChapterMap): a tavern for each chapter, marked by a brass medallion, the road between
 * them laying itself in, and a lamp over the current chapter that moves on when the next one opens. A tapped tavern's
 * medallion draws the eye in as the map goes dark and sparkles gather round it,
 * then twists away into itself like a whirlpool, the sparkles turning with it, and becomes a fog through which the
 * chapter fades in: a hall of arched doors (StageHall), or in chapter 1 its notice board (NoticeBoard), from which the
 * eye turns right to the doors and back, by a swipe or an arrow at the edge, sparkles streaming along the seam. Coming back from a
 * table faces the doors; from a puzzle, the board. A tapped door swings open on a dark doorway of mist and
 * sparkles and the camera dives through; a tapped padlock that is an Open Hand ready to solve is briefed and played,
 * and once solved drops away when the hall is next seen; the duel's door leads
 * instead into a corridor walked to the champion (a tavern's back passage in chapters 1 and 2, torchlit stone after), to
 * a door left ajar in the champion's light, which swings open into a flash of that light. A chapter's intro comes in
 * parts, each the first time: a welcome to its tavern and rules on entering, the players and what trick shots (or
 * Open Hands) are for once its table is played, and the champion's rule at the trick shot door, which then opens on a
 * picker of the shots; Table 2, the final table and the duel are briefed before their first play. Chapter info lists
 * the chapter's rules and its players.
 * Seals (Campaign) are shown under the map's taverns and on the hall's doors; coming back to the hall with new ones
 * stamps them down, and seals that unlock part of the chapter's look then turn it over as a prize. The first time the map is seen, a few tips over it, as in the practice round, show how the campaign goes.
 * Locked medallions and doors jiggle their padlocks. Once every chapter is cleared, the road runs on past the last
 * tavern (laid in before the eye the first time, as the Gauntlet is unveiled: GauntletUnveiling), the lamp moves on to the Gauntlet, leaving the chapters' map in full light, and an arrow at the map's right
 * edge slides it along to its second part, the Gauntlet's; one at the left slides it back.
 */
public class CampaignScreen extends BaseScreen {

	private static final String GAUNTLET_LINE = "The champions are beaten. The Gauntlet awaits.",
			GAUNTLET_NOTE = "The Gauntlet is coming soon.";
	private static final Tween PAN = Tween.over(0.9f, Ease.SMOOTH);

	private static final float UNFOLD_LENGTH = 2.1f, TILT_FROM = 82f, DROP = 0.95f, MIST_LIFT = 1.5f, MIST_DEPTH = 700f, FAR = 1400f,
			NEAR = 700f;
	private static final Tween LOOK_DOWN = Tween.over(1.7f, Ease.OUT), MIST_FLY = Tween.over(1.7f, Ease.SMOOTH), MAP_LIGHT = Tween.over(0.9f, Ease.SMOOTH),
			INKING = Tween.over(0.7f, Ease.SMOOTH).after(1.6f),
			SEALS = Tween.over(0.4f, Ease.OUT).after(1.7f), HEADER_IN = Tween.over(0.6f, Ease.SMOOTH).after(0.1f);
	private static final float ARRIVE = 0.45f;
	private static final int STAMP_SPARKS = 60, REVEAL_SPARKS = 90, EMBER_SPARKS = 1, TURN_SPARKS = 2;
	private static final float TIP_GLOW = 70, NAMED_GLOW = 0.8f, IMPACT_FLASH = 0.45f;
	private static final float LAMP_FOLLOW = 2.5f, REVEAL_WAIT = 0.9f, REVEAL_LEN = 1.6f, REVEAL_FLIP_FROM = 0.35f, REVEAL_FLIP = 0.5f;
	private static final String INFO = "Chapter info";
	private static final Tween TURN = Tween.over(0.8f, Ease.SMOOTH);
	private static final float ARROW_IN = 3;
	private static final float INFO_W = 210;

	private final MenuChrome chrome = new MenuChrome(paint);
	private final CardArt art;
	private final ChapterMap map;
	private final CorridorWalk walk;
	private final FallingCards fog;
	private final StageHall hall;
	private final NoticeBoard board;
	private final SealWhirl whirl;
	private final Rectangle backButton = new Rectangle(), infoButton = new Rectangle(), arrow = new Rectangle(), noteAbout = new Rectangle(),
			gauntletSide = new Rectangle(), side = new Rectangle();
	private final Sparks sparks = new Sparks();
	private final GauntletUnveiling unveiling = new GauntletUnveiling();
	private final Consumer<GauntletUnveiling.Moment> onUnveiling = this::unveilingMoment;
	private final Vector2 roadTip = new Vector2();
	private final Matrix4 zoom = new Matrix4(), still = new Matrix4(), panned = new Matrix4(), turned = new Matrix4();
	private final Vector2 zoomSpot = new Vector2(), screenCentre = new Vector2();
	private Chapter chosen, entering, revealing, jigglingSeal;
	private float unfoldFor = UNFOLD_LENGTH, enterFor, arrivedFor = ARRIVE, jiggleFor = Padlock.JIGGLE.end(),
			revealFor = REVEAL_LEN, lampAt = -1, panFrom, panTo, panFor = PAN.end(), turnFrom = 1, turnTo = 1, turnFor = TURN.end();
	private Player reading;
	private String note;
	private String header = "";
	private final BriefingView briefing;
	private final ChapterInfoView info;
	private final TipPanel tips;
	private final SealsSeen seen = new SealsSeen();
	private final Vector2 stampAt = new Vector2();
	private int introAt = -1;

	private record MapTip(String id, String text, Chapter about) {
	}

	private static final List<MapTip> INTRO = List.of(
			new MapTip("welcome", "Welcome to the campaign. Each sigil on the map is a tavern with its own unique playstyle.", null),
			new MapTip("road", "Beat a tavern's champion in a showdown to unlock the road ahead.", Chapter.TWO),
			new MapTip("begin", "Tap the first sigil to begin.", Chapter.ONE));

	public CampaignScreen(GameHost game, FallingCards mist) {
		super(game);
		art = paint.art;
		map = new ChapterMap(paint);
		whirl = new SealWhirl(paint, mist);

		tips = new TipPanel(paint);
		walk = new CorridorWalk(new Corridor(assets));
		FallingCards doorway = new FallingCards(assets, GameOptions.random(game.options().seed, 0xD00AL), true);
		doorway.setFalling(false);
		hall = new StageHall(paint, doorway);
		board = new NoticeBoard(paint, new HallDressing(paint));
		briefing = new BriefingView(paint, art, hall, board, infoButton);
		info = new ChapterInfoView(paint);
		fog = mist;
	}

	public void unfoldMap() {
		chosen = null;
		unfoldFor = 0;
		panFrom = 0;
		panTo = 0;
		panFor = PAN.end();
	}

	private void slideMap(boolean toGauntlet) {
		panFrom = pan();
		panTo = toGauntlet ? 1 : 0;
		panFor = 0;
	}

	private float pan() {
		return unveiling.running() ? unveiling.follow() : PAN.value(panFor, panFrom, panTo);
	}

	private boolean sliding() {
		return !PAN.done(panFor);
	}

	public void brief(Briefing b, Runnable then) {
		briefing.show(b, then);
	}

	public void go() {
		briefing.go();
	}

	public void sealsSeen(Chapter c) {
		seen.look(game.records().campaign(), c);
	}

	private boolean stampNewSeal() {
		if (!seen.takeNew(game.records().campaign(), chosen)) {
			return false;
		}
		int firstPuzzle = game.records().campaign().firstPuzzleSeal(chosen);
		hall.stamp(seen.freshSeals() & ((1 << firstPuzzle) - 1));
		board.stamp(seen.freshSeals() >>> firstPuzzle);
		if (seen.freshDoor() >= 0) {
			hall.unlock(seen.freshDoor());
		}
		return seen.freshSeals() != 0;
	}

	private void briefTableWon() {
		boolean firstWin = game.records().campaign().played(chosen, Stage.TABLE) && game.settings().seeFirstTime(chosen.name() + ".WON");
		if (chosen.tipsInHall() && firstWin) {
			brief(Briefing.tableWon(chosen), briefing::close);
		}
	}

	public void openChapter(Chapter c) {
		chosen = c;
		if (c != null) {
			seen.lookFirstTime(game.records().campaign(), c);
		}
		header = c == null ? "" : "Chapter " + c.number() + " - " + c.mode.label;
		hall.show(c, game.records().campaign());
		showBoard();
		face(c != null && c.openHands() ? 0 : 1);
		briefing.close();
	}

	private void showBoard() {
		if (chosen != null && chosen.openHands()) {
			board.show(chosen, game.records().campaign(), game.records().log());
		}
	}

	public void returnTo(Chapter c) {
		if (chosen != c) {
			openChapter(c);
		}
		face(1);
	}

	public void returnToBoard(Chapter c) {
		returnTo(c);
		face(0);
	}

	private void face(float side) {
		turnFrom = side;
		turnTo = side;
		turnFor = TURN.end();
	}

	public void turnTo(boolean doors) {
		turnFrom = turning();
		turnTo = doors ? 1 : 0;
		turnFor = 0;
		reading = null;
		game.audio().play(Audio.Effect.WHOOSH);
	}

	private float turning() {
		return TURN.value(turnFor, turnFrom, turnTo);
	}

	private boolean onBoard() {
		return chosen != null && chosen.openHands() && turnTo == 0;
	}

	private boolean settled() {
		return TURN.done(turnFor);
	}

	public void enter(Chapter c) {
		entering = c;
		enterFor = 0;
		fog.fly(0, 0);
	}

	public void introduce() {
		introAt = 0;
	}

	private MapTip introTip() {
		return introAt >= 0 && chosen == null && entering == null && LOOK_DOWN.done(unfoldFor) ? INTRO.get(introAt) : null;
	}

	public void endIntro() {
		introAt = -1;
	}

	private void nextIntroTip() {
		introAt++;
		if (introAt >= INTRO.size()) {
			introAt = -1;
			game.settings().setCampaignIntroSeen(true);
		}
	}

	private void unseal() {
		Chapter c = entering;
		entering = null;
		if (c.tipsInHall() && game.settings().seeFirstTime(c.name())) {
			brief(Briefing.chapter(c), briefing::close);
		}
	}

	public void openStage(int step) {
		hall.openDoor(step);
		game.audio().play(Audio.Effect.DOOR);
	}

	private void throughTheDoor(int step) {
		if (step == StageHall.DUEL) {
			walk.start(chosen);
			game.audio().play(Audio.Effect.FOOTSTEPS);
		} else {
			arrivedFor = 0;
			openStep(chosen, step);
		}
	}

	private void endOfTheCorridor() {
		walk.stop();
		arrivedFor = 0;
		openStep(chosen, StageHall.DUEL);
	}

	private void openStep(Chapter c, int step) {
		Door door = c.doors().get(step);
		Stage s = door.first();
		if (s == Stage.TABLE) {
			game.playCampaign(c, s);
		} else if (s == null && game.settings().seeFirstTime(c.name() + ".SHOTS")) {
			brief(Briefing.championsRule(c), () -> pickShot(c));
		} else if (s == null) {
			pickShot(c);
		} else if (game.settings().seeFirstTime(c.name() + "." + s.name())) {
			brief(stageBriefing(c, s), () -> game.playCampaign(c, s));
		} else {
			game.playCampaign(c, s);
		}
	}

	private static Briefing stageBriefing(Chapter c, Stage s) {
		return switch (s) {
		case SECOND -> Briefing.secondTable(c);
		case DUEL -> Briefing.duel(c);
		default -> Briefing.finalTable(c);
		};
	}

	public void briefPuzzle(TrickShot shot) {
		brief(Briefing.openHand(shot), () -> game.playTrickShot(shot));
	}

	public void pickShot(Chapter c) {
		briefing.pick(Briefing.shots(c, game.records().campaign()), i -> game.playTrickShot(TrickShots.of(c).get(i)));
	}

	@Override
	public void show() {
		super.show();
		game.audio().startMusic();
		walk.stop();
		hall.show(chosen, game.records().campaign());
		showBoard();
		if (chosen != null && !stampNewSeal()) {
			briefTableWon();
		}
		if (revealing == null || revealFor >= REVEAL_LEN) {
			lampAt = lampTarget(game.records().campaign());
		}
	}

	@Override
	protected void update(float dt) {
		shownFor += dt;
		briefing.update(dt);
		info.update(dt);
		unfoldFor += dt;
		arrivedFor += dt;
		panFor += dt;
		turnFor += dt;
		if (!settled()) {
			sparks.burst((1 - turning()) * w, MathUtils.random(0, h - MenuChrome.HEADER_H), TURN_SPARKS);
		}
		board.update(dt);
		board.envelope().update(dt);
		jiggleFor += dt;
		float revealedFor = revealFor;
		revealFor += dt;
		if (unveiling.running()) {
			lampAt = Chapter.FOUR.ordinal() + unveiling.road();
		} else if (revealing == null || revealFor >= REVEAL_FLIP_FROM) {
			lampAt += (lampTarget(game.records().campaign()) - lampAt) * Math.min(1, dt * LAMP_FOLLOW);
		}
		unveiling.update(dt, onUnveiling);
		sparks.step(dt);
		if (!LOOK_DOWN.done(unfoldFor)) {
			flyThroughMist(dt);
		}
		if (entering != null) {
			stepEntering(dt);
		}
		stepHall(dt);
		if (walk.walking() && walk.update(dt)) {
			endOfTheCorridor();
		}
		if (revealing != null && crossed(revealedFor, revealFor, REVEAL_FLIP_FROM + REVEAL_FLIP / 2)) {
			Rectangle r = map.marker(revealing);
			sparks.burst(r.x + r.width / 2, r.y + r.height / 2, REVEAL_SPARKS);
			game.audio().play(Audio.Effect.LATCH);
		}
	}

	private void unveilingMoment(GauntletUnveiling.Moment m) {
		switch (m) {
		case OPENS -> burstAt(map.marker(Chapter.FOUR), REVEAL_SPARKS, Audio.Effect.LATCH);
		case ROAD -> game.audio().play(Audio.Effect.SWEEP);
		case FOLLOW -> game.audio().play(Audio.Effect.WHOOSH);
		case EMBER -> sparks.burst(map.roadTip(unveiling.road(), roadTip).x, roadTip.y, EMBER_SPARKS);
		case LANDS -> {
			burstAt(map.gauntlet(), REVEAL_SPARKS, Audio.Effect.THUMP);
			game.audio().buzz(Audio.Buzz.THUD);
		}
		case EMBLEM -> game.audio().play(Audio.Effect.COIN);
		case NAMED -> game.audio().play(Audio.Effect.MEDAL);
		case DONE -> {
			panFrom = 1;
			panTo = 1;
			panFor = PAN.end();
		}
		}
	}

	private void burstAt(Rectangle r, int count, Audio.Effect sound) {
		sparks.burst(r.x + r.width / 2, r.y + r.height / 2, count);
		game.audio().play(sound);
	}

	private void flyThroughMist(float dt) {
		float depth = MIST_FLY.progress(unfoldFor) * MIST_DEPTH;
		fog.fly(depth, depth - MIST_FLY.progress(unfoldFor - FallingCards.STREAK_STEP) * MIST_DEPTH);
		fog.update(dt, w, h);
	}

	private void stepEntering(float dt) {
		float was = enterFor;
		enterFor += dt;
		sealMoments(was, enterFor);
		fog.update(dt, w, h);
		if (enterFor >= SealWhirl.LENGTH) {
			unseal();
		}
	}

	private void stepHall(float dt) {
		int through = hall.update(dt, w);
		if (hall.unlockSprings(stampAt)) {
			sparks.burst(stampAt.x, stampAt.y, STAMP_SPARKS);
			game.audio().play(Audio.Effect.LATCH);
		}
		if (hall.stampLands(stampAt) || board.stampLands(stampAt)) {
			sealLanded();
		}
		if (through >= 0) {
			throughTheDoor(through);
		}
	}

	private void sealLanded() {
		sparks.burst(stampAt.x, stampAt.y, STAMP_SPARKS);
		game.audio().play(Audio.Effect.LATCH);
		briefTableWon();
		Set<Cosmetic.Part> unlocked = seen.takeUnlocked();
		if (!unlocked.isEmpty()) {
			game.showUnlocked(chosen, unlocked);
		}
	}

	@Override
	public boolean animating() {
		return true;
	}

	@Override
	protected void draw() {
		if (walk.walking()) {
			begin(Color.BLACK);
			walk.draw(paint, w, h);
			batch.end();
			return;
		}
		begin(Color.BLACK);
		Campaign progress = game.records().campaign();
		float top = h - MenuChrome.HEADER_H;
		map.layout(w, top);
		if (chosen == null) {
			drawMap(progress, top);
		} else {
			drawChapter(progress, top);
		}
		drawBriefingAndHeader();
		if (entering != null) {
			drawSealing();
		}
		MapTip tip = introTip();
		if (tip != null) {
			tips.draw(tip.text(), tip.about() == null ? null : map.marker(tip.about()), w, h);
		}
		if (note != null) {
			tips.draw(note, noteAbout.set(map.gauntlet()).setX(map.gauntlet().x - pan() * w), w, h);
		}
		drawFlashes();
		batch.end();
	}

	private void drawChapter(Campaign progress, float top) {
		if (!chosen.openHands()) {
			hall.draw(progress, top, w, h, shownFor);
			return;
		}
		float turn = turning();
		batch.setTransformMatrix(turned.idt().translate((1 - turn) * w, 0, 0));
		if (turn > 0 && paint.clipTo(side.set(0, 0, w, h))) {
			hall.draw(progress, top, w, h, shownFor);
			batch.setTransformMatrix(turned);
			drawToBoardArrow(top, arrowShown(turn));
			paint.unclip();
		}
		batch.setTransformMatrix(turned.idt().translate(-turn * w, 0, 0));
		if (turn < 1 && paint.clipTo(side.set(0, 0, w, h))) {
			board.draw(progress, w, top, shownFor, arrowShown(1 - turn));
			paint.unclip();
		}
		batch.setTransformMatrix(still);
		sparks.draw(batch, assets.glow);
		if (reading != null) {
			tips.draw(reading.playstyle(), null, w, h);
		}
		if (board.envelope().reading()) {
			board.envelope().drawOpen(w, h);
		}
	}

	private static float arrowShown(float facing) {
		return MathUtils.clamp(ARROW_IN * facing - (ARROW_IN - 1), 0, 1);
	}

	private void drawToBoardArrow(float top, float shown) {
		if (hall.door() < 0) {
			paint.fade(shown);
			paint.sideArrow(infoButton, false, w, top / 2, shownFor);
			paint.fade(1);
		} else {
			infoButton.set(0, 0, 0, 0);
		}
	}

	private void drawBriefingAndHeader() {
		if (info.showing()) {
			info.draw(w, h);
		}
		if (briefing.showingTips()) {
			drawHeader();
			briefing.draw(w, h, onBoard());
			return;
		}
		if (briefing.showing()) {
			briefing.draw(w, h, onBoard());
		}
		drawHeader();
		if (info.showing()) {
			info.drawPlaystyle(w, h);
		}
	}

	private void drawHeader() {
		if (chosen != null && chosen.openHands() && !onBoard() && !info.showing() && !briefing.showing()) {
			chrome.titleBar(header, w, h);
			backButton.set(0, 0, 0, 0);
		} else {
			chrome.header(chosen == null ? "Campaign" : header, backButton, w, h);
		}
		float veil = 1 - HEADER_IN.progress(unfoldFor);
		if (veil > 0) {
			paint.rect(0, h - MenuChrome.HEADER_H - 2, w, MenuChrome.HEADER_H + 2, paint.faded(Color.BLACK, veil));
		}
		boolean quiet = !info.showing() && (!briefing.showing() || briefing.showingTips()) && hall.door() < 0;
		if (chosen != null && !chosen.openHands() && quiet) {
			paint.button(Painter.centred(infoButton, w - 30 - INFO_W / 2, h - MenuChrome.HEADER_H + (MenuChrome.HEADER_H - 44) / 2, INFO_W, 44), INFO,
					assets.buttonAlt);
		} else if (chosen == null || !chosen.openHands()) {
			infoButton.set(0, 0, 0, 0);
		}
	}

	private void sealMoments(float was, float now) {
		if (crossed(was, now, SealWhirl.TWIST.start())) {
			game.audio().play(Audio.Effect.WHOOSH);
		}
		if (crossed(was, now, SealWhirl.OPENS)) {
			openChapter(entering);
		}
	}

	private static boolean crossed(float was, float now, float at) {
		return was < at && now >= at;
	}

	private void drawSealing() {
		whirl.draw(enterFor, map.marker(entering), w, h, assets.emblem(entering.emblem));
	}

	private void drawFlashes() {
		float doorFor = hall.doorFor(), light = hall.door() >= 0 ? StageHall.DOOR_FLASH.progress(doorFor) : 0;
		if (hall.door() >= 0) {
			float glow = StageHall.DIVE.progress(doorFor) * (1 - light), size = w * (0.2f + glow * 1.2f);
			paint.glow(w / 2 - size / 2, h / 2 - size * 0.35f, size, size * 0.7f, paint.faded(Palette.LAMP, 0.45f * glow));
		}
		if (unveiling.running()) {
			paint.flash(w, h, IMPACT_FLASH * unveiling.impact());
		}
		if (light > 0) {
			paint.flash(w, h, light);
		} else if (arrivedFor < ARRIVE) {
			float fade = 1 - arrivedFor / ARRIVE;
			paint.flash(w, h, fade * fade);
		}
	}

	private void drawMap(Campaign progress, float top) {
		if (LOOK_DOWN.done(unfoldFor)) {
			drawSeals(progress, top);
			drawArrow(progress, top);
		} else {
			drawUnfolding(progress);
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
		fog.drawMist(batch, w / 2, mistY);
		fog.draw(batch, w / 2, mistY);
	}

	private void drawSeals(Campaign progress, float top) {
		if (entering != null) {
			Rectangle m = map.marker(entering);
			m.getCenter(zoomSpot);
			screenCentre.set(w / 2, h / 2);
			batch.setTransformMatrix(Painter.lookInto(zoom, zoomSpot, screenCentre, SealWhirl.ZOOM_IN.progress(enterFor), SealWhirl.scale(enterFor)));
		} else {
			batch.setTransformMatrix(panned.idt().translate(-pan() * w + unveiling.shakeX(), unveiling.shakeY(), 0));
		}
		map.drawMap(0, NEAR, 1, 0);
		map.drawGauntletMap();
		float seals = SEALS.progress(unfoldFor);
		map.drawTrail(progress, INKING.progress(unfoldFor), progress.allCleared() ? unveiling.road() : 0);
		drawMarkers(progress, seals);
		drawLamps(progress, MAP_LIGHT.progress(unfoldFor), 0, NEAR, 0);
		drawRoadTip();
		float leaving = entering != null ? 1 - SealWhirl.ZOOM_IN.progress(enterFor) : 1;
		for (Chapter c : Chapter.values()) {
			float shown = seals * onMap(progress, c);
			map.drawLabel(progress, c, c == entering ? shown * leaving : shown, opened(progress, c));
		}
		drawGauntletName(seals * unveiling.named());
		paint.centred(paint.ui(1.0f, Palette.CREAM, seals * unveiling.named()), GAUNTLET_LINE, w * 1.5f, top - 30);
		if (entering == null) {
			sparks.draw(batch, assets.glow);
		}
		batch.setTransformMatrix(still);
	}

	private void drawRoadTip() {
		float road = unveiling.road();
		if (!unveiling.running() || road <= 0 || road >= 1) {
			return;
		}
		map.roadTip(road, roadTip);
		paint.glow(roadTip.x - TIP_GLOW / 2, roadTip.y - TIP_GLOW / 2, TIP_GLOW, TIP_GLOW, Palette.LAMP);
	}

	private void drawGauntletName(float alpha) {
		if (unveiling.running() && alpha > 0) {
			Rectangle g = map.gauntlet();
			float size = g.width * 4 * alpha;
			paint.glow(g.x + g.width / 2 - size / 2, g.y + g.height / 2 - size / 2, size, size, paint.faded(Palette.LAMP, NAMED_GLOW * (1 - alpha)));
		}
		map.drawGauntletLabel(alpha);
	}

	private void drawMarkers(Campaign progress, float seals) {
		float pulse = 0.8f + 0.2f * MathUtils.sin(shownFor * 2f);
		Chapter lit = current(progress);
		for (Chapter c : Chapter.values()) {
			if (c == entering) {
				if (c == lit) {
					map.drawGlow(c, seals * pulse * (1 - SealWhirl.ZOOM_IN.progress(enterFor)));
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

	private void drawArrow(Campaign progress, float top) {
		if (entering != null || introTip() != null || !progress.allCleared() || unveiling.running()) {
			arrow.set(0, 0, 0, 0);
			return;
		}
		paint.sideArrow(arrow, panTo == 0, w, top / 2, shownFor);
	}

	private void drawLamps(Campaign progress, float alpha, float tilt, float distance, float drop) {
		if (!progress.allCleared()) {
			map.drawLamp(lampAt, alpha, tilt, distance, drop);
		} else if (paint.clipTo(gauntletSide.set(w, -h, 2 * w, 3 * h))) {
			map.drawLamp(lampAt, alpha, tilt, distance, drop);
			paint.unclip();
		}
	}

	public void showInfo(Chapter c) {
		info.show(c, game.records().campaign(), game.records().log());
	}

	public void closeInfo() {
		info.back();
	}

	public void reveal(Chapter next) {
		chosen = null;
		briefing.close();
		revealing = next;
		revealFor = -REVEAL_WAIT;
		lampAt = next == null ? lampAt : next.ordinal() - 1;
		if (next == null && game.records().campaign().allCleared()) {
			unveiling.start();
			panTo = 0;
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
		return progress.allCleared() || c == null ? map.gauntletLamp() : c.ordinal();
	}

	private Chapter current(Campaign progress) {
		for (Chapter c : Chapter.values()) {
			if (progress.open(c) && !progress.cleared(c)) {
				return c;
			}
		}
		return null;
	}

	private void jiggle() {
		jiggleFor = 0;
		game.audio().play(Audio.Effect.TANKARD);
		game.audio().buzz(Audio.Buzz.DOUBLE);
	}

	@Override
	protected void tap(float x, float y) {
		switch (mode()) {
		case CORRIDOR -> endOfTheCorridor();
		case UNFOLDING, ENTERING, DOOR -> {
		}
		case UNVEILING -> unveiling.finish();
		case BRIEFING -> briefing.tap(x, y, backButton.contains(x, y));
		case INFO -> tapInfo(x, y);
		case INTRO -> nextIntroTip();
		case NOTE -> note = null;
		case PLAYSTYLE -> reading = null;
		case LETTER -> foldLetter();
		case TURNING -> {
		}
		case BOARD -> tapBoard(x, y);
		case MAP, HALL -> tapMenu(x, y);
		}
	}

	@Override
	protected void swipe(float dx) {
		Mode m = mode();
		if (m == Mode.BOARD && dx < 0) {
			turnTo(true);
		} else if (m == Mode.HALL && chosen.openHands() && dx > 0) {
			turnTo(false);
		}
	}

	private void tapBoard(float x, float y) {
		if (backButton.contains(x, y)) {
			back();
			return;
		}
		if (board.toDoors().contains(x, y)) {
			turnTo(true);
			return;
		}
		if (board.envelope().opensAt(x, y)) {
			readChampionsRule();
			return;
		}
		int puzzle = board.puzzleAt(x, y);
		if (puzzle >= 0) {
			tapPuzzle(TrickShots.of(chosen).get(puzzle));
			return;
		}
		reading = board.playerAt(x, y);
	}

	public void readChampionsRule() {
		board.envelope().open();
		game.audio().play(Audio.Effect.PAPER);
	}

	public void foldLetter() {
		board.envelope().close();
		game.audio().play(Audio.Effect.PAPER);
	}

	private void tapPuzzle(TrickShot shot) {
		if (game.records().campaign().puzzlesOpen(chosen)) {
			briefPuzzle(shot);
		} else {
			jiggle();
		}
	}

	private void tapInfo(float x, float y) {
		if (backButton.contains(x, y)) {
			info.back();
		} else {
			info.tap(x, y);
		}
	}

	private void tapMenu(float x, float y) {
		if (backButton.contains(x, y)) {
			back();
		} else if (chosen == null) {
			tapMap(x, y);
		} else if (infoButton.contains(x, y) && chosen.openHands()) {
			turnTo(false);
		} else if (infoButton.contains(x, y)) {
			showInfo(chosen);
		} else {
			tapHall(x, y);
		}
	}

	private void tapMap(float x, float y) {
		if (arrow.contains(x, y)) {
			slideMap(panTo == 0);
			game.audio().play(Audio.Effect.WHOOSH);
		} else if (sliding()) {
			return;
		} else if (panTo == 0) {
			tapChapter(x, y);
		} else if (map.gauntlet().contains(x + w, y)) {
			note = GAUNTLET_NOTE;
		}
	}

	private void tapChapter(float x, float y) {
		for (Chapter c : Chapter.values()) {
			if (!game.records().campaign().onMap(c) || !map.marker(c).contains(x, y)) {
				continue;
			}
			if (game.records().campaign().open(c)) {
				enter(c);
			} else {
				jigglingSeal = c;
				jiggle();
			}
			return;
		}
	}

	private void tapHall(float x, float y) {
		int arch = hall.archAt(x, y);
		if (arch < 0) {
			return;
		}
		if (game.records().campaign().ready(chosen, chosen.doors().get(arch))) {
			openStage(arch);
		} else {
			hall.jiggle(arch);
			jiggle();
		}
	}

	@Override
	protected void back() {
		if (entering != null || hall.door() >= 0 || walk.walking()) {
			return;
		}
		if (unveiling.running() && chosen == null) {
			unveiling.finish();
			return;
		}
		if (info.showing()) {
			info.back();
		} else if (briefing.showing()) {
			briefing.back();
		} else if (note != null) {
			note = null;
		} else if (reading != null) {
			reading = null;
		} else if (board.envelope().reading()) {
			foldLetter();
		} else if (chosen != null && chosen.openHands() && !onBoard()) {
			turnTo(false);
		} else if (chosen != null) {
			chosen = null;
		} else if (panTo > 0) {
			slideMap(false);
		} else {
			game.back();
		}
	}

	@Override
	public String stateTag() {
		return switch (mode()) {
		case UNFOLDING -> "unfolding";
		case ENTERING -> "entering";
		case DOOR -> "door";
		case CORRIDOR -> "corridor";
		case BRIEFING -> briefing.tag();
		case INFO -> info.tag();
		case INTRO -> "map:" + introTip().id();
		case NOTE -> "campaign:note";
		case UNVEILING -> "unveiling";
		case PLAYSTYLE -> "board:player";
		case LETTER -> "board:rule";
		case TURNING -> "turning";
		case BOARD -> "board:" + chosen.number();
		case MAP -> panTo > 0 && !sliding() ? "campaign:gauntlet" : "campaign";
		case HALL -> "chapter:" + chosen.number();
		};
	}

	private Mode mode() {
		if (!LOOK_DOWN.done(unfoldFor)) {
			return Mode.UNFOLDING;
		}
		if (entering != null) {
			return Mode.ENTERING;
		}
		if (hall.door() >= 0) {
			return Mode.DOOR;
		}
		if (walk.walking()) {
			return Mode.CORRIDOR;
		}
		if (info.showing()) {
			return Mode.INFO;
		}
		if (briefing.showing()) {
			return Mode.BRIEFING;
		}
		if (introTip() != null) {
			return Mode.INTRO;
		}
		if (note != null) {
			return Mode.NOTE;
		}
		if (unveiling.running() && chosen == null) {
			return Mode.UNVEILING;
		}
		return chosen == null ? Mode.MAP : chapterMode();
	}

	private Mode chapterMode() {
		if (reading != null) {
			return Mode.PLAYSTYLE;
		}
		if (board.envelope().reading()) {
			return Mode.LETTER;
		}
		if (!settled()) {
			return Mode.TURNING;
		}
		return onBoard() ? Mode.BOARD : Mode.HALL;
	}

	private enum Mode {
		UNFOLDING, ENTERING, DOOR, CORRIDOR, INFO, BRIEFING, INTRO, NOTE, UNVEILING, MAP, PLAYSTYLE, LETTER, TURNING, BOARD, HALL
	}
}
