package ohheck.screens;

import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.table.ParleyTable;
import ohheck.table.ParleyView;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.Palette;

/* A chapter's parley, played at its own table with the regulars' cards. */
public final class ParleyScreen extends BaseScreen {

	private final ParleyTable table;
	private final ParleyView view;
	private final Cosmetic look;

	public ParleyScreen(GameHost game, Chapter chapter) {
		super(game);
		look = Cosmetic.regulars(chapter);
		table = new ParleyTable(game, chapter);
		view = new ParleyView(paint, table);
	}

	@Override
	public void show() {
		super.show();
		game.assets().dress(look);
	}

	@Override
	public void hide() {
		super.hide();
		game.assets().dress(game.settings());
	}

	@Override
	protected void update(float step) {
		table.update(step);
		view.update(step);
	}

	@Override
	protected void draw() {
		begin(Palette.BG);
		view.draw(w, h);
		batch.end();
	}

	@Override
	public boolean animating() {
		return table.animating();
	}

	@Override
	protected void touchDown(float x, float y) {
		super.touchDown(x, y);
		view.touch(x, y);
	}

	@Override
	protected void touchDragged(float x, float y) {
		super.touchDragged(x, y);
		view.drag(x, y);
	}

	@Override
	protected void touchUp(float x, float y) {
		table.letGo();
		super.touchUp(x, y);
	}

	public ParleyTable table() {
		return table;
	}

	@Override
	protected void tap(float x, float y) {
		view.tap(x, y);
	}

	@Override
	protected void back() {
		view.back();
	}

	@Override
	public String stateTag() {
		return table.stateTag();
	}
}
