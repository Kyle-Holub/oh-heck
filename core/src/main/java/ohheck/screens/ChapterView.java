package ohheck.screens;

import java.util.Set;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import ohheck.anim.Ease;
import ohheck.anim.Glide;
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
import ohheck.fx.TavernPassage;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.players.Player;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TipPanel;

/*
 * The chapter being visited, if any: its notice board (NoticeBoard), from which the eye turns right to the doors
 * (StageHall, or chapter 1's TavernHall and ShowdownDoor) and back, by a swipe or an arrow at the edge, sparkles streaming along
 * the seam. Back leaves for the map from any of them. A tapped door swings open
 * on a dark doorway of mist and sparkles and the camera dives through; a tapped Flourish ready to solve is briefed and
 * played, and once solved drops away when the hall is next seen; the duel's door leads instead into a corridor walked to
 * the champion (a tavern's back passage in chapters 1 and 2, torchlit stone after), to a door left ajar in the champion's
 * light, which swings open into a flash of that light. A chapter's intro comes in parts, each the first time: a welcome
 * to its tavern, its seals and its notice board on entering, and what Flourishes are for once its table is played;
 * Table 2 and the final table are briefed before their first play, and the duel's corridor leads straight to its table. Coming back with new seals (Campaign) stamps
 * them down, the hall's once the eye turns to the doors, and seals that unlock part of the chapter's look then turn it
 * over as a prize. Locked doors jiggle their padlocks.
 */
public final class ChapterView {

	private static final float ARRIVE = 0.45f, ARROW_IN = 3;
	private static final int STAMP_SPARKS = 60, TURN_SPARKS = 2;

	public static final int BOARD = 0, HALL = 1, SHOWDOWN = 2;
	private static final String BAR_OFF = ".BAR";

	private enum Mode {
		DOOR, CORRIDOR, BRIEFING, PLAYSTYLE, LETTER, TURNING, BOARD, HALL, SHOWDOWN
	}

	private final GameHost game;
	private final Painter paint;
	private final SpriteBatch batch;
	private final SealWhirl whirl;
	private final Sparks sparks;
	private final MenuChrome chrome;
	private final CorridorWalk walk;
	private final Hall arches, tavern;
	private final ShowdownDoor showdown;
	private final NoticeBoard board;
	private final BriefingView briefing;
	private final TipPanel tips;
	private final SealsSeen seen = new SealsSeen();
	private final Rectangle backButton = new Rectangle(), toBoard = new Rectangle(), toShowdown = new Rectangle(), toHall = new Rectangle(), side = new Rectangle();
	private final Matrix4 still = new Matrix4(), turned = new Matrix4();
	private final Vector2 stampAt = new Vector2();
	private final Glide turn = new Glide(Tween.over(0.8f, Ease.SMOOTH), 1);
	private Chapter chapter;
	private Hall hall;
	private Player reading;
	private String header = "";
	private float arrivedFor = ARRIVE;
	private float w = BaseScreen.WORLD_W, h = BaseScreen.WORLD_H;

	ChapterView(GameHost game, Painter paint, SealWhirl whirl, Sparks sparks) {
		this.game = game;
		this.paint = paint;
		this.batch = paint.batch;
		this.whirl = whirl;
		this.sparks = sparks;
		chrome = new MenuChrome(paint);
		tips = new TipPanel(paint);
		walk = new CorridorWalk(new Corridor(paint), new TavernPassage(paint), game.audio());
		FallingCards doorway = new FallingCards(paint.assets, GameOptions.random(game.options().seed, 0xD00AL), true);
		doorway.setFalling(false);
		arches = new StageHall(paint, doorway);
		tavern = new TavernHall(paint);
		hall = arches;
		showdown = new ShowdownDoor(paint, game.audio());
		board = new NoticeBoard(paint, new HallDressing(paint));
		briefing = new BriefingView(paint, board, toBoard);
	}

	void dispose() {
		walk.dispose();
	}

	void resize(float width, float height) {
		w = width;
		h = height;
	}

	boolean isOpen() {
		return chapter != null;
	}

	public void open(Chapter c) {
		chapter = c;
		hall = c.showdownApart() ? tavern : arches;
		briefing.in(hall);
		board.opening(c);
		seen.lookFirstTime(progress(), c);
		header = "Chapter " + c.numeral() + " - " + c.mode.label;
		showProgress();
		turn.snapTo(BOARD);
		briefing.close();
	}

	public void close() {
		chapter = null;
		briefing.close();
	}

	public void startFresh() {
		close();
		seen.forgetHall();
		board.opening(null);
	}

	void returnToBoard(Chapter c) {
		if (chapter != c) {
			open(c);
		}
		turn.snapTo(BOARD);
	}

	void show() {
		walk.stop();
		if (!isOpen()) {
			return;
		}
		showProgress();
		if (!whirl.running() && !stampNewSeal()) {
			briefTableWon();
		}
	}

	private void showProgress() {
		hall.show(chapter, progress());
		showdown.show(chapter, progress(), progress().cleared(chapter) || game.settings().seen(chapter.name() + BAR_OFF));
		board.show(chapter, progress(), game.records().log(), game.settings());
	}

	void arrive() {
		if (game.settings().seeFirstTime(chapter.name())) {
			briefing.show(Briefing.chapter(chapter), briefing::close);
		}
	}

	void arriveFromTable() {
		stampNewSeal();
		briefTableWon();
	}

	public void sealsSeen(Chapter c) {
		seen.look(progress(), c);
	}

	private Campaign progress() {
		return game.records().campaign();
	}

	private boolean stampNewSeal() {
		if (!seen.takeNew(progress(), chapter)) {
			return false;
		}
		board.stamp().start(seen.freshSeals() >>> progress().firstPuzzleSeal(chapter));
		board.sparkle(seen.freshPuzzles());
		if (turn.target() == HALL) {
			stampHall();
		}
		return seen.freshSeals() != 0;
	}

	private void stampHall() {
		int seals = seen.takeHallSeals(chapter), door = seen.takeHallDoor(chapter);
		if (seals != 0) {
			hall.stamp().start(seals);
		}
		if (door >= 0) {
			hall.unlock(chapter.doors().get(door));
		}
	}

	private void briefTableWon() {
		boolean firstWin = progress().played(chapter, Stage.TABLE) && game.settings().seeFirstTime(chapter.name() + ".WON");
		if (chapter.tipsInHall() && firstWin) {
			briefing.show(Briefing.tableWon(chapter), briefing::close);
		}
	}

	public void briefPuzzle(TrickShot shot) {
		paint.assets.openHandBoard.prepare();
		briefing.show(Briefing.openHand(shot), () -> game.playTrickShot(shot));
	}

	public void go() {
		briefing.go();
	}

	public void readChampionsHabit() {
		board.envelope().open();
		game.audio().play(Audio.Effect.PAPER);
	}

	public void foldLetter() {
		board.envelope().close();
		game.audio().play(Audio.Effect.PAPER);
	}

	public void turnTo(int view) {
		turn.send(view);
		reading = null;
		game.audio().play(Audio.Effect.WHOOSH);
		if (view == HALL) {
			stampHall();
		}
	}

	private boolean onBoard() {
		return turn.target() == BOARD;
	}

	private boolean atShowdown() {
		return turn.target() == SHOWDOWN;
	}

	public void openStage(Door d) {
		if (d == Door.DUEL) {
			paint.assets.prepareLook(Cosmetic.of(chapter));
			paint.assets.passage.prepare();
			if (chapter.showdownApart()) {
				showdown.go();
				return;
			}
		}
		hall.openDoor(d);
		game.audio().play(Audio.Effect.DOOR);
	}

	private void throughTheDoor(Door d) {
		if (d == Door.DUEL) {
			walk.start(chapter);
		} else {
			arriveAt(d);
		}
	}

	private void endOfTheCorridor() {
		walk.stop();
		arriveAt(Door.DUEL);
	}

	private void arriveAt(Door d) {
		arrivedFor = 0;
		Chapter c = chapter;
		if (d == Door.PARLEY) {
			game.playParley(c);
			return;
		}
		Stage s = d.first();
		Briefing first = s == Stage.SECOND ? Briefing.secondTable(c) : Briefing.finalTable(c);
		boolean briefed = s == Stage.SECOND || s == Stage.FINAL;
		if (briefed && !first.pages().isEmpty() && game.settings().seeFirstTime(c.name() + "." + s.name())) {
			briefing.show(first, () -> game.playCampaign(c, s));
		} else {
			game.playCampaign(c, s);
		}
	}

	private Mode mode() {
		if (hall.door() != null || showdown.entering()) {
			return Mode.DOOR;
		}
		if (walk.walking()) {
			return Mode.CORRIDOR;
		}
		if (briefing.showing()) {
			return Mode.BRIEFING;
		}
		if (reading != null) {
			return Mode.PLAYSTYLE;
		}
		if (board.envelope().reading()) {
			return Mode.LETTER;
		}
		if (!turn.done()) {
			return Mode.TURNING;
		}
		if (atShowdown()) {
			return Mode.SHOWDOWN;
		}
		return onBoard() ? Mode.BOARD : Mode.HALL;
	}

	boolean busy() {
		Mode m = mode();
		return m == Mode.DOOR || m == Mode.CORRIDOR || m == Mode.TURNING || showdown.busy();
	}

	String stateTag() {
		return switch (mode()) {
		case DOOR -> "door";
		case CORRIDOR -> "corridor";
		case BRIEFING -> briefing.tag();
		case PLAYSTYLE -> "board:player";
		case LETTER -> "board:habit";
		case TURNING -> "turning";
		case BOARD -> "board:" + chapter.number();
		case HALL -> "chapter:" + chapter.number();
		case SHOWDOWN -> showdown.tag();
		};
	}

	void tap(float x, float y) {
		switch (mode()) {
		case DOOR, TURNING -> {
		}
		case CORRIDOR -> endOfTheCorridor();
		case BRIEFING -> briefing.tap(x, y, backButton.contains(x, y));
		case PLAYSTYLE -> reading = null;
		case LETTER -> foldLetter();
		case BOARD -> tapBoard(x, y);
		case HALL -> tapHall(x, y);
		case SHOWDOWN -> tapShowdown(x, y);
		}
	}

	void back() {
		switch (mode()) {
		case DOOR, CORRIDOR -> {
		}
		case BRIEFING -> briefing.back();
		case PLAYSTYLE -> reading = null;
		case LETTER -> foldLetter();
		case TURNING, BOARD, HALL, SHOWDOWN -> close();
		}
	}

	void swipe(float dx) {
		Mode m = mode();
		if (m == Mode.BOARD && dx < 0) {
			turnTo(HALL);
		} else if (m == Mode.HALL && dx > 0) {
			turnTo(BOARD);
		} else if (m == Mode.HALL && chapter.showdownApart()) {
			turnTo(SHOWDOWN);
		} else if (m == Mode.SHOWDOWN && dx > 0 && !showdown.busy()) {
			turnTo(HALL);
		}
	}

	private void tapBoard(float x, float y) {
		int puzzle = board.puzzleAt(x, y);
		if (backButton.contains(x, y)) {
			close();
		} else if (board.toDoors().contains(x, y)) {
			turnTo(HALL);
		} else if (board.envelope().opensAt(x, y)) {
			readChampionsHabit();
		} else if (puzzle >= 0) {
			tapPuzzle(puzzle);
		} else {
			reading = board.playerAt(x, y);
		}
	}

	private void tapPuzzle(int puzzle) {
		if (progress().puzzleOpen(chapter, puzzle)) {
			briefPuzzle(TrickShots.of(chapter).get(puzzle));
		} else {
			Padlock.rattle(game.audio());
		}
	}

	private void tapHall(float x, float y) {
		if (backButton.contains(x, y)) {
			close();
			return;
		}
		if (toBoard.contains(x, y)) {
			turnTo(BOARD);
			return;
		}
		if (toShowdown.contains(x, y)) {
			turnTo(SHOWDOWN);
			return;
		}
		Door d = hall.doorAt(x, y);
		if (d == null) {
			return;
		}
		if (progress().ready(chapter, d)) {
			openStage(d);
		} else {
			hall.jiggle(d);
			Padlock.rattle(game.audio());
		}
	}

	private void tapShowdown(float x, float y) {
		if (showdown.busy()) {
			return;
		}
		if (backButton.contains(x, y)) {
			close();
		} else if (toHall.contains(x, y)) {
			turnTo(HALL);
		} else if (showdown.opensAt(x, y) && showdown.open()) {
			openStage(Door.DUEL);
		} else if (showdown.opensAt(x, y)) {
			showdown.rattle();
		}
	}

	private void firstSightOfTheOpenDoor() {
		boolean waiting = progress().ready(chapter, Door.DUEL) && !showdown.open() && !showdown.busy();
		if (waiting) {
			game.settings().saw(chapter.name() + BAR_OFF);
			showdown.unlock();
		}
	}

	void update(float dt) {
		briefing.update(dt);
		arrivedFor += dt;
		turn.update(dt);
		if (!turn.done()) {
			sparks.burst((MathUtils.ceil(turn.value()) - turn.value()) * w, MathUtils.random(0, h - MenuChrome.HEADER_H), TURN_SPARKS);
		}
		board.update(dt);
		if (isOpen() && onBoard() && turn.done() && !whirl.running() && !briefing.showing()) {
			watchBoard(dt);
		}
		board.envelope().update(dt);
		stepHall(dt);
		if (isOpen() && chapter.showdownApart()) {
			stepShowdown(dt);
		}
		if (walk.walking() && walk.update(dt)) {
			endOfTheCorridor();
		}
	}

	private void watchBoard(float dt) {
		board.watched(dt);
		if (board.envelopeLands(stampAt)) {
			burstAtStamp(Audio.Effect.THUMP);
		}
		if (board.newsReady()) {
			briefing.show(board.news(), briefing::close);
		}
	}

	private void stepShowdown(float dt) {
		if (atShowdown() && turn.done()) {
			firstSightOfTheOpenDoor();
		}
		if (showdown.update(dt)) {
			showdown.show(chapter, progress(), true);
			throughTheDoor(Door.DUEL);
		}
	}

	private void stepHall(float dt) {
		Door through = hall.update(dt, w);
		if (hall.unlockSprings(stampAt)) {
			burstAtStamp(Audio.Effect.LATCH);
		}
		if (hall.stamp().lands(stampAt) || board.stamp().lands(stampAt)) {
			sealLanded();
		}
		if (through != null) {
			throughTheDoor(through);
		}
	}

	private void sealLanded() {
		if (!isOpen()) {
			return;
		}
		burstAtStamp(Audio.Effect.LATCH);
		briefTableWon();
		Set<Cosmetic.Part> unlocked = seen.takeUnlocked();
		if (!unlocked.isEmpty()) {
			game.showUnlocked(chapter, unlocked);
		}
	}

	private void burstAtStamp(Audio.Effect sound) {
		sparks.burst(stampAt.x, stampAt.y, STAMP_SPARKS);
		game.audio().play(sound);
	}

	boolean inCorridor() {
		return walk.walking();
	}

	void drawCorridor() {
		walk.draw(paint, w, h);
	}

	void draw(float time) {
		float top = h - MenuChrome.HEADER_H, facing = turn.value(), inHall = 1 - Math.abs(facing - HALL);
		batch.setTransformMatrix(turned.idt().translate((HALL - facing) * w, 0, 0));
		if (inHall > 0 && paint.clipTo(side.set(0, 0, w, h))) {
			hall.draw(progress(), top, w, h, time);
			batch.setTransformMatrix(turned);
			drawHallArrows(top, arrowShown(inHall), time);
			paint.unclip();
		}
		batch.setTransformMatrix(turned.idt().translate((SHOWDOWN - facing) * w, 0, 0));
		if (facing > HALL && paint.clipTo(side.set(0, 0, w, h))) {
			showdown.draw(top, w, time);
			batch.setTransformMatrix(turned);
			drawToHallArrow(top, arrowShown(facing - HALL), time);
			paint.unclip();
		}
		batch.setTransformMatrix(turned.idt().translate(-facing * w, 0, 0));
		if (facing < 1 && paint.clipTo(side.set(0, 0, w, h))) {
			board.draw(progress(), w, top, time, arrowShown(1 - facing));
			paint.unclip();
		}
		batch.setTransformMatrix(still);
		sparks.draw(batch, paint.assets.glow);
		if (reading != null) {
			tips.draw(reading.playstyle(), null, w, h);
		}
		if (board.envelope().reading()) {
			board.envelope().drawOpen(w, h);
		}
		drawBriefingAndHeader();
	}

	private static float arrowShown(float facing) {
		return MathUtils.clamp(ARROW_IN * facing - (ARROW_IN - 1), 0, 1);
	}

	private void drawHallArrows(float top, float shown, float time) {
		toBoard.set(0, 0, 0, 0);
		toShowdown.set(0, 0, 0, 0);
		if (hall.door() != null) {
			return;
		}
		paint.fade(shown);
		paint.sideArrow(toBoard, false, w, top / 2, time);
		if (chapter.showdownApart()) {
			paint.sideArrow(toShowdown, true, w, top / 2, time);
		}
		paint.fade(1);
	}

	private void drawToHallArrow(float top, float shown, float time) {
		toHall.set(0, 0, 0, 0);
		if (!showdown.busy()) {
			paint.fade(shown);
			paint.sideArrow(toHall, false, w, top / 2, time);
			paint.fade(1);
		}
	}

	private void drawBriefingAndHeader() {
		if (briefing.showingTips()) {
			drawHeader();
			briefing.draw(w, h, onBoard());
			return;
		}
		if (briefing.showing()) {
			briefing.draw(w, h, onBoard());
		}
		drawHeader();
	}

	private void drawHeader() {
		if (hall.door() != null || showdown.busy()) {
			chrome.titleBar(header, w, h);
			backButton.set(0, 0, 0, 0);
		} else {
			chrome.header(header, backButton, w, h);
		}
	}

	void drawFlashes() {
		float doorFor = hall.doorFor(), light = hall.door() != null ? OpenDoorway.DOOR_FLASH.progress(doorFor) : 0;
		if (hall.door() != null) {
			float glow = OpenDoorway.DIVE.progress(doorFor) * (1 - light), size = w * (0.2f + glow * 1.2f);
			paint.glowAt(w / 2, h / 2, size, size * 0.7f, paint.faded(Palette.LAMP, 0.45f * glow));
		}
		if (light > 0) {
			paint.flash(w, h, light);
		} else if (arrivedFor < ARRIVE) {
			float fade = 1 - arrivedFor / ARRIVE;
			paint.flash(w, h, fade * fade);
		}
	}
}
