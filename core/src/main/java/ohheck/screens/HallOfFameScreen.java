package ohheck.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Rectangle;

import ohheck.records.LoggedGame;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Palette;
import ohheck.ui.Scroller;
import ohheck.ui.SideTabs;

/*
 * Everything you've earned or recorded, a tab each: the card backs, card faces and felts you've won (picked from
 * on carousels and across the whole screen, and put on when the Hall closes), badges, high scores, statistics and
 * your rivals. It opens on the first, or on the high scores straight after a game. Reset records, which clears the high scores and statistics together, sits in the header while either
 * is shown; in dev mode the collection has a button there that unlocks every look.
 */
public class HallOfFameScreen extends BaseScreen {

	private static final float FRAME = 6, RESET_W = 230, RESET_CONFIRM_TIME = 3f;
	private static final String RESET = "Reset records", UNLOCK = "Unlock all", LOCK = "Lock again";

	private final MenuChrome chrome = new MenuChrome(paint);
	private final Rectangle backButton = new Rectangle(), resetButton = new Rectangle(), page = new Rectangle(),
			inside = new Rectangle();
	private final Scroller scroller = new Scroller();
	private final ScoresPage scores;
	private final StatsPage stats;
	private final BadgesPage badges;
	private final CollectionPage collection;
	private final List<HallPage> pages = new ArrayList<HallPage>();
	private final SideTabs tabs;
	private float confirmReset;

	public HallOfFameScreen(GameHost game) {
		super(game);
		scores = new ScoresPage(paint, game);
		stats = new StatsPage(paint, game.records());
		badges = new BadgesPage(paint, game);
		collection = new CollectionPage(paint, game);
		pages.add(collection);
		pages.add(badges);
		pages.add(scores);
		pages.add(stats);
		pages.add(new RivalsPage(paint, game.records()));
		String[] names = new String[pages.size()];
		for (int i = 0; i < names.length; i++) {
			names[i] = pages.get(i).name();
		}
		tabs = new SideTabs(paint, names);
	}

	public void open(LoggedGame justPlayed) {
		scores.highlight(justPlayed);
		tabs.choose(justPlayed == null ? 0 : pages.indexOf(scores));
	}

	public void showBadge(int index) {
		badges.showBadge(index);
	}

	public void showScoreDetails(int rank) {
		scores.showGame(rank);
	}

	public void showPage(String name) {
		for (int i = 0; i < pages.size(); i++) {
			if (pages.get(i).name().equals(name)) {
				choose(i);
			}
		}
	}

	private void choose(int tab) {
		tabs.choose(tab);
		pages.get(tab).show();
		scroller.reset();
		confirmReset = 0;
	}

	@Override
	public void show() {
		super.show();
		assets.badgeCase.prepare();
		assets.badgeGlass.prepare();
		choose(tabs.chosen());
	}

	@Override
	public void hide() {
		super.hide();
		assets.dress(game.settings());
	}

	private boolean unlocks() {
		return current() == collection && game.settings().devMode();
	}

	private HallPage current() {
		return pages.get(tabs.chosen());
	}

	@Override
	protected void drag(float dy) {
		scroller.drag(dy);
	}

	@Override
	protected void update(float step) {
		shownFor += step;
		confirmReset = Math.max(0, confirmReset - step);
		current().update(step);
		scroller.update(step, Gdx.input.isTouched());
	}

	@Override
	protected void draw() {
		begin(Palette.BG);
		HallPage p = current();
		if (!p.drawBackdrop(w, h)) {
			batch.draw(assets.table, 0, 0, w, h);
		}
		tabs.draw(w, h, page);
		if (p.framed()) {
			paint.frame(assets.panel, page.x, page.y, page.width, page.height);
		}
		float above = p.choices(page);
		inside.set(page.x + FRAME, page.y + FRAME, page.width - 2 * FRAME, page.height - above - 2 * FRAME);
		float content = p.height(page);
		scroller.limit(content - inside.height);
		if (paint.clipTo(inside)) {
			p.draw(page, inside.y + inside.height + scroller.offset(), shownFor);
			paint.unclip();
		}
		scroller.drawBar(paint, inside, content);
		chrome.header("Hall of Fame", backButton, w, h);
		if (unlocks()) {
			chrome.headerButton(resetButton, game.settings().allLooks() ? LOCK : UNLOCK, RESET_W, false);
		} else if (p == stats || p == scores) {
			chrome.headerButton(resetButton, confirmReset > 0 ? "Tap to confirm" : RESET, RESET_W, confirmReset > 0);
		} else {
			resetButton.set(0, 0, 0, 0);
		}
		p.drawOver(w, h);
		batch.end();
	}

	@Override
	protected void tap(float x, float y) {
		if (current().dismiss()) {
			return;
		}
		int tab = tabs.tabAt(x, y);
		if (backButton.contains(x, y)) {
			back();
		} else if (resetButton.contains(x, y)) {
			pressHeader();
		} else if (tab >= 0) {
			if (tab != tabs.chosen()) {
				choose(tab);
			}
		} else if (current().tap(x, y)) {
			scroller.reset();
		}
	}

	private void pressHeader() {
		if (unlocks()) {
			collection.unlockAll(!game.settings().allLooks());
		} else {
			reset();
		}
	}

	private void reset() {
		if (confirmReset > 0) {
			game.records().resetLog();
			current().show();
			confirmReset = 0;
		} else {
			confirmReset = RESET_CONFIRM_TIME;
		}
	}

	@Override
	protected void back() {
		if (!current().dismiss()) {
			game.back();
		}
	}

	@Override
	public String stateTag() {
		return "hall:" + current().tag();
	}
}
