package ohheck.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Glide;
import ohheck.anim.Tween;
import ohheck.fx.FallingCards;
import ohheck.platform.GameOptions;
import ohheck.records.LoggedGame;
import ohheck.rules.Card;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Palette;
import ohheck.ui.Scroller;
import ohheck.ui.SideTabs;

/*
 * Everything you've earned or recorded. Badges, high scores, statistics and your rivals have a tab each, and it opens on the
 * badges, or on the high scores straight after a game. The Collection tab clears the tabs and panel off the screen to
 * set a table with the looks you've won (CollectionView), and that one clears in turn for its deck to be dealt out
 * (DeckSpread), while the same cards fall behind them all; Back undoes a step at a time. Reset records, which clears the high
 * scores and statistics together, sits in the header while either is shown; in dev mode the collection has a button there that
 * unlocks every look.
 */
public class HallOfFameScreen extends BaseScreen {

	private static final float FRAME = 6, RESET_W = 230, RESET_CONFIRM_TIME = 3f;
	private static final String RESET = "Reset records", UNLOCK = "Unlock all", LOCK = "Lock again", COLLECTION = "Collection";
	private static final int COLLECTION_TAB = 0;
	private static final float TABLE_CLEARS = 2;

	private enum View {
		TABS, COLLECTION, DECK
	}

	private final MenuChrome chrome = new MenuChrome(paint);
	private final Rectangle backButton = new Rectangle(), resetButton = new Rectangle(), page = new Rectangle(),
			inside = new Rectangle();
	private final Scroller scroller = new Scroller();
	private final ScoresPage scores;
	private final StatsPage stats;
	private final BadgesPage badges;
	private final CollectionView collection;
	private final DeckSpread deck;
	private final FallingCards rain;
	private final Glide tableSet = new Glide(Tween.over(CollectionView.SET_BY, Ease.LINEAR), 0);
	private final List<HallPage> pages = new ArrayList<HallPage>();
	private final SideTabs tabs;
	private View view = View.TABS;
	private float confirmReset;

	public HallOfFameScreen(GameHost game) {
		super(game);
		scores = new ScoresPage(paint, game);
		stats = new StatsPage(paint, game.records());
		badges = new BadgesPage(paint, game);
		collection = new CollectionView(paint, game);
		deck = new DeckSpread(paint);
		rain = new FallingCards(assets, GameOptions.random(game.options().seed, 0xFA11L));
		pages.add(badges);
		pages.add(scores);
		pages.add(stats);
		pages.add(new RivalsPage(paint, game.records()));
		String[] names = new String[pages.size() + 1];
		names[COLLECTION_TAB] = COLLECTION;
		for (int i = 0; i < pages.size(); i++) {
			names[i + 1] = pages.get(i).name();
		}
		tabs = new SideTabs(paint, names);
	}

	public void open(LoggedGame justPlayed) {
		scores.highlight(justPlayed);
		tabs.choose(pages.indexOf(justPlayed == null ? badges : scores) + 1);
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
				choose(i + 1);
			}
		}
	}

	private void choose(int tab) {
		tabs.choose(tab);
		current().show();
		scroller.reset();
		confirmReset = 0;
	}

	@Override
	public void show() {
		super.show();
		assets.badgeCase.prepare();
		assets.badgeGlass.prepare();
		view = View.TABS;
		tableSet.snapTo(0);
		deck.clear();
		collection.show();
		choose(tabs.chosen());
	}

	@Override
	public void hide() {
		super.hide();
		assets.dress(game.settings());
	}

	public void showCollection() {
		view = View.COLLECTION;
		tableSet.send(CollectionView.SET_BY);
	}

	public void dealDeck() {
		view = View.DECK;
		deck.deal();
	}

	public void liftCard(Card c) {
		deck.lift(c);
	}

	private boolean unlocks() {
		return view == View.COLLECTION && game.settings().devMode();
	}

	private HallPage current() {
		return pages.get(tabs.chosen() - 1);
	}

	@Override
	protected void drag(float dy) {
		if (view == View.TABS) {
			scroller.drag(dy);
		}
	}

	@Override
	protected void update(float step) {
		shownFor += step;
		confirmReset = Math.max(0, confirmReset - step);
		rain.update(step, w, h);
		tableSet.update(step);
		deck.update(step);
		collection.update(step);
		current().update(step);
		scroller.update(step, Gdx.input.isTouched());
	}

	@Override
	protected void draw() {
		begin(Palette.BG);
		collection.drawFelt(w, h);
		rain.draw(batch, w / 2, h / 2);
		tabs.leave(tableSet.value());
		tabs.draw(w, h, page);
		if (page.x < w) {
			drawPage(current());
		}
		collection.draw(w, h, tableSet.value() - deck.dealtFor() * TABLE_CLEARS);
		deck.draw(w, h);
		chrome.header(title(), backButton, w, h);
		drawHeaderButton(current());
		if (view == View.TABS) {
			current().drawOver(w, h);
		}
		batch.end();
	}

	private String title() {
		return switch (view) {
		case TABS -> "Hall of Fame";
		case COLLECTION -> COLLECTION;
		case DECK -> game.settings().cardFaces().label;
		};
	}

	private void drawPage(HallPage p) {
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
	}

	private void drawHeaderButton(HallPage p) {
		if (unlocks()) {
			chrome.headerButton(resetButton, game.settings().allLooks() ? LOCK : UNLOCK, RESET_W, false);
		} else if (view == View.TABS && (p == stats || p == scores)) {
			chrome.headerButton(resetButton, confirmReset > 0 ? "Tap to confirm" : RESET, RESET_W, confirmReset > 0);
		} else {
			resetButton.set(0, 0, 0, 0);
		}
	}

	@Override
	protected void tap(float x, float y) {
		if (backButton.contains(x, y)) {
			back();
		} else if (resetButton.contains(x, y)) {
			pressHeader();
		} else {
			switch (view) {
			case TABS -> tapTabs(x, y);
			case COLLECTION -> tapCollection(x, y);
			case DECK -> deck.tap(x, y);
			}
		}
	}

	private void tapCollection(float x, float y) {
		if (collection.opensDeck(x, y)) {
			dealDeck();
		} else {
			collection.tap(x, y);
		}
	}

	private void tapTabs(float x, float y) {
		int tab = tabs.tabAt(x, y);
		if (current().dismiss()) {
			return;
		}
		if (tab == COLLECTION_TAB) {
			showCollection();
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
		switch (view) {
		case TABS -> leaveTabs();
		case COLLECTION -> {
			view = View.TABS;
			tableSet.send(0);
		}
		case DECK -> leaveDeck();
		}
	}

	private void leaveTabs() {
		if (!current().dismiss()) {
			game.back();
		}
	}

	private void leaveDeck() {
		if (deck.cardUp()) {
			deck.putBack();
		} else {
			view = View.COLLECTION;
			deck.gather();
		}
	}

	@Override
	public String stateTag() {
		return switch (view) {
		case TABS -> "hall:" + current().tag();
		case COLLECTION -> tableSet.done() && deck.still() ? "hall:collection" : "hall:setting";
		case DECK -> deck.still() ? deck.tag() : "hall:dealing";
		};
	}
}
