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
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TipPanel;

/*
 * The chapter being visited, if any: its notice board (NoticeBoard), from which the eye turns right to the doors
 * (StageHall) and back, by a swipe or an arrow at the edge, sparkles streaming along the seam. A tapped door swings open
 * on a dark doorway of mist and sparkles and the camera dives through; a tapped Flourish ready to solve is briefed and
 * played, and once solved drops away when the hall is next seen; the duel's door leads instead into a corridor walked to
 * the champion (a tavern's back passage in chapters 1 and 2, torchlit stone after), to a door left ajar in the champion's
 * light, which swings open into a flash of that light. A chapter's intro comes in parts, each the first time: a welcome
 * to its tavern, its seals and its notice board on entering, and what Flourishes are for once its table is played;
 * Table 2, the final table and the duel are briefed before their first play. Coming back with new seals (Campaign) stamps
 * them down, the hall's once the eye turns to the doors, and seals that unlock part of the chapter's look then turn it
 * over as a prize. Locked doors jiggle their padlocks.
 */
public final class ChapterView {

	private static final float ARRIVE = 0.45f, ARROW_IN = 3;
	private static final int STAMP_SPARKS = 60, TURN_SPARKS = 2;

	private enum Mode {
		DOOR, CORRIDOR, BRIEFING, PLAYSTYLE, LETTER, TURNING, BOARD, HALL
	}

	private final GameHost game;
	private final Painter paint;
	private final SpriteBatch batch;
	private final SealWhirl whirl;
	private final Sparks sparks;
	private final MenuChrome chrome;
	private final CorridorWalk walk;
	private final StageHall hall;
	private final NoticeBoard board;
	private final BriefingView briefing;
	private final TipPanel tips;
	private final SealsSeen seen = new SealsSeen();
	private final Rectangle backButton = new Rectangle(), toBoard = new Rectangle(), side = new Rectangle();
	private final Matrix4 still = new Matrix4(), turned = new Matrix4();
	private final Vector2 stampAt = new Vector2();
	private final Glide turn = new Glide(Tween.over(0.8f, Ease.SMOOTH), 1);
	private Chapter chapter;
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
		walk = new CorridorWalk(new Corridor(paint));
		FallingCards doorway = new FallingCards(paint.assets, GameOptions.random(game.options().seed, 0xD00AL), true);
		doorway.setFalling(false);
		hall = new StageHall(paint, doorway);
		board = new NoticeBoard(paint, new HallDressing(paint));
		briefing = new BriefingView(paint, hall, board, toBoard);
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
		board.opening(c);
		seen.lookFirstTime(progress(), c);
		header = "Chapter " + c.numeral() + " - " + c.mode.label;
		showProgress();
		turn.snapTo(0);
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
		turn.snapTo(0);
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
		if (!onBoard()) {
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
			hall.unlock(door);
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

	public void turnTo(boolean doors) {
		turn.send(doors ? 1 : 0);
		reading = null;
		game.audio().play(Audio.Effect.WHOOSH);
		if (doors) {
			stampHall();
		}
	}

	private boolean onBoard() {
		return turn.target() == 0;
	}

	public void openStage(int step) {
		if (step == StageHall.DUEL) {
			paint.assets.prepareLook(Cosmetic.of(chapter));
		}
		hall.openDoor(step);
		game.audio().play(Audio.Effect.DOOR);
	}

	private void throughTheDoor(int step) {
		if (step == StageHall.DUEL) {
			walk.start(chapter);
			game.audio().play(Audio.Effect.FOOTSTEPS);
		} else {
			arriveAt(step);
		}
	}

	private void endOfTheCorridor() {
		walk.stop();
		arriveAt(StageHall.DUEL);
	}

	private void arriveAt(int step) {
		arrivedFor = 0;
		Chapter c = chapter;
		Stage s = c.doors().get(step).first();
		Briefing stageBriefing = stageBriefing(c, s);
		if (s != Stage.TABLE && !stageBriefing.pages().isEmpty() && game.settings().seeFirstTime(c.name() + "." + s.name())) {
			briefing.show(stageBriefing, () -> game.playCampaign(c, s));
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

	private Mode mode() {
		if (hall.door() >= 0) {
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
		return onBoard() ? Mode.BOARD : Mode.HALL;
	}

	boolean busy() {
		Mode m = mode();
		return m == Mode.DOOR || m == Mode.CORRIDOR || m == Mode.TURNING;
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
		}
	}

	void back() {
		switch (mode()) {
		case DOOR, CORRIDOR -> {
		}
		case BRIEFING -> briefing.back();
		case PLAYSTYLE -> reading = null;
		case LETTER -> foldLetter();
		case TURNING, BOARD, HALL -> leave();
		}
	}

	private void leave() {
		if (onBoard()) {
			close();
		} else {
			turnTo(false);
		}
	}

	void swipe(float dx) {
		Mode m = mode();
		if (m == Mode.BOARD && dx < 0) {
			turnTo(true);
		} else if (m == Mode.HALL && dx > 0) {
			turnTo(false);
		}
	}

	private void tapBoard(float x, float y) {
		int puzzle = board.puzzleAt(x, y);
		if (backButton.contains(x, y)) {
			close();
		} else if (board.toDoors().contains(x, y)) {
			turnTo(true);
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
		if (toBoard.contains(x, y)) {
			turnTo(false);
			return;
		}
		int arch = hall.archAt(x, y);
		if (arch < 0) {
			return;
		}
		if (progress().ready(chapter, chapter.doors().get(arch))) {
			openStage(arch);
		} else {
			hall.jiggle(arch);
			Padlock.rattle(game.audio());
		}
	}

	void update(float dt) {
		briefing.update(dt);
		arrivedFor += dt;
		turn.update(dt);
		if (!turn.done()) {
			sparks.burst((1 - turn.value()) * w, MathUtils.random(0, h - MenuChrome.HEADER_H), TURN_SPARKS);
		}
		board.update(dt);
		if (isOpen() && onBoard() && turn.done() && !whirl.running() && !briefing.showing()) {
			watchBoard(dt);
		}
		board.envelope().update(dt);
		stepHall(dt);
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

	private void stepHall(float dt) {
		int through = hall.update(dt, w);
		if (hall.unlockSprings(stampAt)) {
			burstAtStamp(Audio.Effect.LATCH);
		}
		if (hall.stamp().lands(stampAt) || board.stamp().lands(stampAt)) {
			sealLanded();
		}
		if (through >= 0) {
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
		float top = h - MenuChrome.HEADER_H, facing = turn.value();
		batch.setTransformMatrix(turned.idt().translate((1 - facing) * w, 0, 0));
		if (facing > 0 && paint.clipTo(side.set(0, 0, w, h))) {
			hall.draw(progress(), top, w, h, time);
			batch.setTransformMatrix(turned);
			drawToBoardArrow(top, arrowShown(facing), time);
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

	private void drawToBoardArrow(float top, float shown, float time) {
		if (hall.door() < 0) {
			paint.fade(shown);
			paint.sideArrow(toBoard, false, w, top / 2, time);
			paint.fade(1);
		} else {
			toBoard.set(0, 0, 0, 0);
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
		if (onBoard() || briefing.showing()) {
			chrome.header(header, backButton, w, h);
		} else {
			chrome.titleBar(header, w, h);
			backButton.set(0, 0, 0, 0);
		}
	}

	void drawFlashes() {
		float doorFor = hall.doorFor(), light = hall.door() >= 0 ? OpenDoorway.DOOR_FLASH.progress(doorFor) : 0;
		if (hall.door() >= 0) {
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
