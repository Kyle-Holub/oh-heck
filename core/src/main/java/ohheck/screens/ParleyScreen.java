package ohheck.screens;

import ohheck.campaign.Chapter;
import ohheck.table.ParleyTable;
import ohheck.table.ParleyView;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.Palette;

/* A chapter's parley, played at its own table. */
public final class ParleyScreen extends BaseScreen {

	private final ParleyTable table;
	private final ParleyView view;

	public ParleyScreen(GameHost game, Chapter chapter) {
		super(game);
		table = new ParleyTable(game, chapter);
		view = new ParleyView(paint, table);
	}

	@Override
	protected void update(float step) {
		table.update(step);
		view.update();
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
