package ohheck.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Badge;
import ohheck.campaign.Chapter;
import ohheck.records.LoggedGame;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Palette;
import ohheck.ui.Scroller;
import ohheck.ui.SideTabs;

/*
 * Everything you've earned or recorded, a tab each: high scores, statistics, badges, the card backs, card faces
 * and felts you've won (picked from on carousels and across the whole screen, and put on when the Hall closes), and
 * your rivals. Reset records, which clears the high scores and statistics together, sits in the header while either
 * is shown.
 */
public class HallOfFameScreen extends BaseScreen {

	private static final float FRAME = 6, RESET_W = 230, RESET_CONFIRM_TIME = 3f;
	private static final String RESET = "Reset records";

	private final MenuChrome chrome = new MenuChrome(paint);
	private final Rectangle backButton = new Rectangle(), resetButton = new Rectangle(), page = new Rectangle(),
			inside = new Rectangle();
	private final Scroller scroller = new Scroller();
	private final ScoresPage scores;
	private final StatsPage stats;
	private final List<HallPage> pages = new ArrayList<HallPage>();
	private final SideTabs tabs;
	private float confirmReset;

	public HallOfFameScreen(GameHost game) {
		super(game);
		scores = new ScoresPage(paint, game);
		stats = new StatsPage(paint, game.records());
		pages.add(scores);
		pages.add(stats);
		pages.add(new ItemsPage("Badges", "badges", paint, game.audio(), badges(game)));
		pages.add(new CollectionPage(paint, game));
		pages.add(new RivalsPage(paint));
		String[] names = new String[pages.size()];
		for (int i = 0; i < names.length; i++) {
			names[i] = pages.get(i).name();
		}
		tabs = new SideTabs(paint, null, names, null);
	}

	private static OptionItem[] badges(GameHost game) {
		List<OptionItem> items = new ArrayList<OptionItem>();
		for (Chapter c : Chapter.values()) {
			items.add(OptionItem.badge("Beat " + c.champion().name, "Win chapter " + c.number() + "'s duel",
					() -> game.records().campaign().cleared(c)));
		}
		for (Badge b : Badge.values()) {
			items.add(OptionItem.badge(b.title, b.how, () -> game.records().campaign().has(b)));
		}
		return items.toArray(new OptionItem[0]);
	}

	public void openOnScores(LoggedGame justPlayed) {
		scores.highlight(justPlayed);
		tabs.choose(0);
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
		choose(tabs.chosen());
	}

	@Override
	public void hide() {
		super.hide();
		assets.dress(game.settings());
	}

	@Override
	protected void drag(float dy) {
		scroller.drag(dy);
	}

	@Override
	protected void update(float step) {
		shownFor += step;
		confirmReset = Math.max(0, confirmReset - step);
		pages.get(tabs.chosen()).update(step);
		scroller.update(step, Gdx.input.isTouched());
	}

	@Override
	protected void draw() {
		begin(Palette.BG);
		HallPage p = pages.get(tabs.chosen());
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
		if (p == stats || p == scores) {
			chrome.headerButton(resetButton, confirmReset > 0 ? "Tap to confirm" : RESET, RESET_W, confirmReset > 0);
		} else {
			resetButton.set(0, 0, 0, 0);
		}
		p.drawOver(w, h);
		batch.end();
	}

	@Override
	protected void tap(float x, float y) {
		if (pages.get(tabs.chosen()).dismiss()) {
			return;
		}
		if (backButton.contains(x, y)) {
			back();
		} else if (resetButton.contains(x, y)) {
			reset();
		} else if (tabs.tabAt(x, y) >= 0) {
			if (tabs.tabAt(x, y) != tabs.chosen()) {
				choose(tabs.tabAt(x, y));
			}
		} else if (pages.get(tabs.chosen()).tap(x, y)) {
			scroller.reset();
		}
	}

	private void reset() {
		if (confirmReset > 0) {
			game.records().resetLog();
			pages.get(tabs.chosen()).show();
			confirmReset = 0;
		} else {
			confirmReset = RESET_CONFIRM_TIME;
		}
	}

	@Override
	protected void back() {
		if (!pages.get(tabs.chosen()).dismiss()) {
			game.back();
		}
	}

	@Override
	public String stateTag() {
		return "hall:" + pages.get(tabs.chosen()).tag();
	}
}
