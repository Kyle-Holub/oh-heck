package ohheck.screens;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;

import ohheck.platform.Audio;
import ohheck.platform.Settings;
import ohheck.rules.RuleSet;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Palette;
import ohheck.ui.Scroller;
import ohheck.ui.SideTabs;

/*
 * Settings, a page per category: tabs down the left, the chosen page's settings on the right.
 * Two screens are built this way: Options, and the setup before a custom game, with a Start button across the bottom.
 * Each opens on its first page.
 */
public class OptionsScreen extends BaseScreen {

	private static final float PAGE_TOP = 18, FRAME = 6, START_H = 56;
	private static final Color GREYED = new Color(Palette.BG.r, Palette.BG.g, Palette.BG.b, 0.65f);

	private record Page(String name, List<OptionItem> items) {

		Page(String name, OptionItem... items) {
			this(name, List.of(items));
		}

		List<OptionItem> showing() {
			return items.stream().filter(OptionItem::showing).collect(Collectors.toList());
		}
	}

	private final MenuChrome chrome = new MenuChrome(paint);
	private final Rectangle backButton = new Rectangle(), page = new Rectangle(), inside = new Rectangle();
	private final Scroller scroller = new Scroller();
	private final Rectangle startButton = new Rectangle();
	private final String title, tag;
	private final List<Page> pages;
	private final Runnable deal;
	private final SideTabs tabs;
	private OptionItem dragging;

	private OptionsScreen(GameHost game, String title, String tag, Runnable deal, Page... pages) {
		super(game);
		this.title = title;
		this.tag = tag;
		this.deal = deal;
		this.pages = Arrays.asList(pages);
		String[] names = new String[this.pages.size()];
		for (int i = 0; i < names.length; i++) {
			names[i] = this.pages.get(i).name();
		}
		tabs = new SideTabs(paint, names);
	}

	public static OptionsScreen setup(GameHost game) {
		Settings s = game.settings();
		return new OptionsScreen(game, "Custom game", "setup", game::newGame,
				new Page("Table", new DifficultyOption(s)),
				new Page("Rules",
						OptionItem.choice("Game mode", "Changing a rule below makes the game Custom.",
								() -> s.mode().label, () -> s.setMode(s.mode().next())),
						OptionItem.choice("Hand progression", "How many cards each hand deals, first to last.",
								() -> s.rules().order.label(s.rules().mostCards),
								() -> s.customize(r -> r.withOrder(r.order.next()))),
						OptionItem.toggle("Marathon", "Hands grow to " + RuleSet.MOST_CARDS + " cards, the whole deck.",
								() -> s.rules().mostCards == RuleSet.MOST_CARDS,
								() -> s.customize(r -> r.withMostCards(r.mostCards == RuleSet.MOST_CARDS ? RuleSet.USUAL_CARDS : RuleSet.MOST_CARDS))),
						rule(s, RuleSet.Flag.BIG, "Big bids", "Bigger bids are worth more."),
						rule(s, RuleSet.Flag.BLIND, "Blind bids", "Bids are made unseen and shown together, and the dealer has no limit."),
						rule(s, RuleSet.Flag.BROKEN, "Trumps must be broken", "No trump may be led until one has been played on another suit."),
						rule(s, RuleSet.Flag.MOMENTUM, "Momentum", "Every third bid made in a row scores double."),
						rule(s, RuleSet.Flag.PICK, "Dealer picks trump", "The dealer names each hand's trump suit before bidding."),
						rule(s, RuleSet.Flag.PLUS_ONE, "Bid plus one", "A made bid scores 1 more than you bid. One-card hands break a tie."),
						rule(s, RuleSet.Flag.WIDOW, "The widow", "The highest bid made last hand may swap a card for one of two set aside."),
						rule(s, RuleSet.Flag.BAGS, "Bags", "A trick over your bid scores nothing but is a bag; every " + RuleSet.BAG_LIMIT
								+ "th bag costs " + RuleSet.STANDARD.bagPenalty() + ".")));
	}

	private static OptionItem rule(Settings s, RuleSet.Flag flag, String label, String detail) {
		return OptionItem.toggle(label, detail, () -> s.rules().has(flag), () -> s.customize(r -> r.with(flag, !r.has(flag))));
	}

	public static OptionsScreen options(GameHost game) {
		Settings s = game.settings();
		return new OptionsScreen(game, "Options", "options", null,
				new Page("Preferences",
						OptionItem.choice("Game speed", "How fast the cards and the other players move.",
								() -> s.fastGame() ? "Fast" : "Standard", () -> s.setFastGame(!s.fastGame())),
						new HandPreview(s),
						OptionItem.choice("Hand sort", "Trumps together, then by suit or by rank.",
								() -> s.handSort().label, () -> s.setHandSort(s.handSort().next())),
						OptionItem.choice("Highest cards", "Which end of your hand the trumps and high cards go.",
								() -> s.highOnRight() ? "Right" : "Left", () -> s.setHighOnRight(!s.highOnRight())),
						OptionItem.toggle("Play forced cards", "When only one card can be played, it plays itself.",
								s::forcedPlays, () -> s.setForcedPlays(!s.forcedPlays())),
						OptionItem.toggle("Scores after each hand", "Shown between hands. The final scores always show.",
								s::handScores, () -> s.setHandScores(!s.handScores())),
						OptionItem.toggle("Hints", "Popups that explain each new chapter, stage and rule.", s::hints,
								() -> s.setHints(!s.hints()))),
				new Page("Sound",
						OptionItem.toggle("Mute all", "Silences everything below, vibration included.", s::muted, () -> {
							s.setMuted(!s.muted());
							game.audio().startMusic();
						}),
						OptionItem.volume("Music", "The background music.", s::musicVolume, v -> {
							s.setMusicVolume(v);
							game.audio().startMusic();
						}).unless(s::muted),
						OptionItem.volume("Sound effects", "Cards, shuffles and fanfares.", s::soundVolume, v -> {
							s.setSoundVolume(v);
							game.audio().play(Audio.Effect.PLAY_CARD);
						}).unless(s::muted),
						OptionItem.toggle("Button sounds", "Auditory feedback on actions.", s::buttonSounds,
								() -> s.setButtonSounds(!s.buttonSounds())).unless(s::muted),
						OptionItem.toggle("Vibration", "Haptic feedback.", s::vibration,
								() -> s.setVibration(!s.vibration())).unless(s::muted)),
				new Page("Display",
						OptionItem.toggle("Visual effects", "Glow, vignette and film grain.", s::effects,
								() -> s.setEffects(!s.effects())),
						OptionItem.toggle("Screen shake", "The table jolts on big moments.", s::shake,
								() -> s.setShake(!s.shake()))),
				new Page("Credits",
						OptionItem.license("libGDX", "The game engine. Apache License 2.0.", text("licenses/Apache-2.0.txt")),
						OptionItem.license("EB Garamond", "The text font. SIL Open Font License 1.1.", text("fonts/EBGaramond-OFL.txt")),
						OptionItem.license("Cinzel", "The heading font. SIL Open Font License 1.1.", text("fonts/Cinzel-OFL.txt")),
						OptionItem.confirmed("Oh Heck!", versionLine(game) + ". Reset erases all progress.",
								game::startFresh),
						OptionItem.toggle("Dev mode", "Win buttons, puzzle skips, every look and frame times, for testing.", s::devMode,
								() -> s.setDevMode(!s.devMode())),
						OptionItem.copy("Frame times", "Copies the slow frames and the screens they were on.", game::frameReport)
								.onlyIf(s::devMode)));
	}

	private static String versionLine(GameHost game) {
		return game.build().isEmpty() ? "Version " + game.version() : "Version " + game.version() + ", build " + game.build();
	}

	private static String text(String path) {
		return Gdx.files.internal(path).readString("UTF-8");
	}

	@Override
	public void show() {
		super.show();
		tabs.choose(0);
		scroller.reset();
		for (Page p : pages) {
			for (OptionItem item : p.items()) {
				item.shown();
			}
		}
	}

	private Page current() {
		return pages.get(tabs.chosen());
	}

	@Override
	protected void update(float step) {
		shownFor += step;
		for (OptionItem item : current().showing()) {
			item.update(step);
		}
		scroller.update(step, Gdx.input.isTouched());
	}

	@Override
	protected void draw() {
		begin(Palette.BG);
		batch.draw(assets.table, 0, 0, w, h);
		tabs.draw(w, h, page);
		if (deal != null) {
			paint.button(tabs.footer(startButton, page, START_H), "Start", assets.button);
		}
		drawPage(current());
		chrome.header(title, backButton, w, h);
		batch.end();
	}

	private void drawPage(Page p) {
		paint.frame(assets.panel, page.x, page.y, page.width, page.height);
		inside.set(page.x + FRAME, page.y + FRAME, page.width - 2 * FRAME, page.height - 2 * FRAME);
		List<OptionItem> items = p.showing();
		float content = PAGE_TOP + FRAME;
		for (OptionItem item : items) {
			content += item.height();
		}
		scroller.limit(content - inside.height);
		if (paint.clipTo(inside)) {
			drawItems(items, page.y + page.height - PAGE_TOP + scroller.offset());
			paint.unclip();
		}
		scroller.drawBar(paint, inside, content);
	}

	private void drawItems(List<OptionItem> items, float top) {
		float y = top;
		for (int i = 0; i < items.size(); i++) {
			OptionItem item = items.get(i);
			y -= item.height();
			item.draw(paint, page.x, y, page.width);
			if (!item.active()) {
				paint.rect(page.x + FRAME, y, page.width - 2 * FRAME, item.height(), GREYED);
			}
			if (i < items.size() - 1 && item.dividedBelow() && items.get(i + 1).dividedBelow()) {
				paint.rect(page.x + OptionItem.PAD, y, page.width - 2 * OptionItem.PAD, 1, Palette.DIVIDER);
			}
		}
	}

	@Override
	protected void drag(float dy) {
		scroller.drag(dy);
	}

	@Override
	protected void touchDown(float x, float y) {
		super.touchDown(x, y);
		dragging = null;
		for (OptionItem item : current().showing()) {
			if (inside.contains(x, y) && item.active() && item.grabs(x, y)) {
				dragging = item;
				item.dragTo(x);
			}
		}
	}

	@Override
	protected void touchDragged(float x, float y) {
		if (dragging != null) {
			dragging.dragTo(x);
		} else {
			super.touchDragged(x, y);
		}
	}

	@Override
	protected void touchUp(float x, float y) {
		if (dragging != null) {
			dragging = null;
			return;
		}
		super.touchUp(x, y);
	}

	@Override
	protected void tap(float x, float y) {
		if (backButton.contains(x, y)) {
			back();
			return;
		}
		if (deal != null && startButton.contains(x, y)) {
			deal.run();
			return;
		}
		int tab = tabs.tabAt(x, y);
		if (tab >= 0) {
			tabs.choose(tab);
			scroller.reset();
			return;
		}
		if (!inside.contains(x, y)) {
			return;
		}
		for (OptionItem item : current().showing()) {
			if (item.bounds.contains(x, y) && item.active()) {
				if (item.latches()) {
					game.audio().play(Audio.Effect.LATCH);
					game.audio().buzz(Audio.Buzz.TICK);
				}
				item.tap(x, y);
				return;
			}
		}
	}

	@Override
	protected void back() {
		game.back();
	}

	@Override
	public String stateTag() {
		return tabs.chosen() == 0 ? tag : tag + ":" + current().name().toLowerCase(Locale.US);
	}

	public void showPage(String name) {
		for (int i = 0; i < pages.size(); i++) {
			if (pages.get(i).name().equals(name)) {
				tabs.choose(i);
			}
		}
	}
}
