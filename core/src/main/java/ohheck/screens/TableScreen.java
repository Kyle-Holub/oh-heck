package ohheck.screens;

import ohheck.anim.Kick;
import ohheck.campaign.Chapter;
import ohheck.campaign.Stage;
import ohheck.campaign.TrickShot;
import ohheck.players.Seating;
import ohheck.records.SavedGame;
import ohheck.table.Table;
import ohheck.table.TableSetup;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.Palette;

/* The screen a Table is played on: it passes on the touches and steps, and shakes the view with the table's kick. */
public class TableScreen extends BaseScreen {

	private static final float SETTLES = 1.5f;

	private final Table table;

	public static TableScreen fresh(GameHost game) {
		return new TableScreen(game, TableSetup.custom());
	}

	public static TableScreen practice(GameHost game, boolean firstTime) {
		return new TableScreen(game, TableSetup.practice(firstTime));
	}

	public static TableScreen resume(GameHost game, SavedGame saved) {
		return new TableScreen(game, TableSetup.resume(saved));
	}

	public static TableScreen campaign(GameHost game, Chapter chapter, Stage stage) {
		return new TableScreen(game, TableSetup.campaign(chapter, stage));
	}

	public static TableScreen finalThree(GameHost game, Chapter chapter, Seating three) {
		return new TableScreen(game, TableSetup.finalThree(chapter, three));
	}

	public static TableScreen trickShot(GameHost game, TrickShot shot) {
		return new TableScreen(game, TableSetup.trickShot(shot));
	}

	private TableScreen(GameHost game, TableSetup setup) {
		super(game);
		table = new Table(game, paint, setup);
	}

	public Table table() {
		return table;
	}

	@Override
	protected void update(float step) {
		table.update(step);
		table.arrange(w, h);
	}

	@Override
	public void resize(int width, int height) {
		super.resize(width, height);
		table.arrange(w, h);
	}

	@Override
	protected void draw() {
		Kick kick = table.kick();
		boolean shake = game.settings().shake();
		kickX = shake ? kick.dx(table.time()) : 0;
		kickY = shake ? kick.dy(table.time()) : 0;
		kickZoom = kick.zoom(table.time());
		begin(Palette.BG);
		table.draw(w, h);
		batch.end();
	}

	@Override
	public boolean animating() {
		return table.animating();
	}

	@Override
	public boolean resting() {
		return leftAloneFor() >= SETTLES && table.stateTime() >= SETTLES && !table.animating();
	}

	@Override
	public void show() {
		super.show();
		table.show();
	}

	@Override
	public void hide() {
		super.hide();
		table.hide();
	}

	@Override
	public void pause() {
		table.pause();
	}

	@Override
	protected void touchDown(float x, float y) {
		super.touchDown(x, y);
		table.input().touchDown(x, y);
	}

	@Override
	protected void touchDragged(float x, float y) {
		table.input().touchDragged(x, y);
	}

	@Override
	protected void touchUp(float x, float y) {
		if (!table.input().touchUp(x, y)) {
			super.touchUp(x, y);
		}
	}

	@Override
	protected void tap(float x, float y) {
		if (!table.exiting()) {
			table.input().tap(x, y);
		}
	}

	@Override
	protected void back() {
		if (!table.exiting()) {
			table.input().back();
		}
	}

	@Override
	public String stateTag() {
		return table.stateTag();
	}
}
