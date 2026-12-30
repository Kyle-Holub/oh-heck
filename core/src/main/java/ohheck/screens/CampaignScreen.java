package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;
import ohheck.fx.FallingCards;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;

/*
 * The campaign: its map (MapView) until a chapter is open, then that chapter (ChapterView), and the whirl of a tavern's
 * medallion (SealWhirl) that leads from the map, or from a table just played, into the chapter. Nothing answers a touch
 * while it whirls. Once it has been left alone for a while, only small things like the arrows still move.
 */
public class CampaignScreen extends BaseScreen {

	private static final float SETTLES = 4;

	private final FallingCards mist;
	private final Sparks sparks = new Sparks();
	private final SealWhirl whirl;
	private final MapView map;
	private final ChapterView chapter;
	private final Rectangle middle = new Rectangle();

	public CampaignScreen(GameHost game, FallingCards mist) {
		super(game);
		this.mist = mist;
		whirl = new SealWhirl(paint, mist);
		map = new MapView(game, paint, whirl, sparks, mist);
		chapter = new ChapterView(game, paint, whirl, sparks);
	}

	@Override
	public void dispose() {
		chapter.dispose();
	}

	public MapView map() {
		return map;
	}

	public ChapterView chapter() {
		return chapter;
	}

	public void unfoldMap() {
		chapter.close();
		map.unfold();
	}

	public void reveal(Chapter next) {
		chapter.close();
		map.reveal(next);
	}

	public void enter(Chapter c) {
		whirl.enter(c, game.records().campaign().complete(c));
	}

	public void returnFromTable(Chapter c) {
		chapter.open(c);
		whirl.enterFromTable(c);
	}

	public void returnToBoard(Chapter c) {
		chapter.returnToBoard(c);
	}

	@Override
	public void resize(int width, int height) {
		super.resize(width, height);
		map.resize(w, h);
		chapter.resize(w, h);
	}

	@Override
	public void show() {
		super.show();
		assets.campaignMap.prepare();
		game.audio().startMusic();
		chapter.show();
		map.show();
	}

	@Override
	protected void update(float dt) {
		shownFor += dt;
		if (busy()) {
			stir();
		}
		map.update(dt);
		sparks.step(dt);
		if (whirl.running()) {
			stepWhirl(dt);
		}
		chapter.update(dt);
	}

	private void stepWhirl(float dt) {
		whirl.update(dt);
		mist.update(dt, w, h);
		if (whirl.passes(SealWhirl.TWIST.start())) {
			game.audio().play(Audio.Effect.WHOOSH);
		}
		if (whirl.passes(SealWhirl.OPENS)) {
			chapter.open(whirl.chapter());
		}
		if (!whirl.passes(SealWhirl.LENGTH)) {
			return;
		}
		whirl.stop();
		if (whirl.fromTable()) {
			chapter.arriveFromTable();
		} else {
			chapter.arrive();
		}
	}

	@Override
	public boolean animating() {
		return leftAloneFor() < SETTLES;
	}

	private boolean busy() {
		return whirl.running() || sparks.active() || (chapter.isOpen() ? chapter.busy() : map.busy());
	}

	@Override
	protected void draw() {
		begin(Color.BLACK);
		if (chapter.inCorridor()) {
			chapter.drawCorridor();
			batch.end();
			return;
		}
		if (whirl.hidesAll()) {
			paint.shade(w, h, Color.BLACK, 1);
		} else if (chapter.isOpen()) {
			chapter.draw(shownFor);
		} else {
			map.draw(shownFor);
		}
		if (whirl.running()) {
			whirl.draw(whirl.fromTable() ? middle.set(w / 2, h / 2, 0, 0) : map.marker(whirl.chapter()), w, h);
		}
		chapter.drawFlashes();
		batch.end();
	}

	@Override
	protected void tap(float x, float y) {
		if (whirl.running()) {
			return;
		}
		if (chapter.isOpen()) {
			chapter.tap(x, y);
		} else {
			map.tap(x, y);
		}
	}

	@Override
	protected void swipe(float dx) {
		if (!whirl.running() && chapter.isOpen()) {
			chapter.swipe(dx);
		}
	}

	@Override
	protected void back() {
		if (whirl.running()) {
			return;
		}
		if (chapter.isOpen()) {
			chapter.back();
		} else {
			map.back();
		}
	}

	@Override
	public String stateTag() {
		if (whirl.running()) {
			return "entering";
		}
		return chapter.isOpen() ? chapter.stateTag() : map.stateTag();
	}
}
