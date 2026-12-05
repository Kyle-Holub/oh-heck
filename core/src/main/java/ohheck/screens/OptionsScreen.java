package ohheck.screens;

import java.util.Arrays;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;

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
 * Two screens are built this way: Options, whose header carries a round "i" that shows the game's version, and the
 * setup before a custom game, whose header carries the button that deals it.
 */
public class OptionsScreen extends BaseScreen {

	private static final float PAGE_TOP = 18, FRAME = 6, DEAL_W = 140, INFO = 36, INFO_W = 300, INFO_H = 46;
	private static final Color DIVIDER = new Color(0.68f, 0.6f, 0.49f, 0.25f);

	private final MenuChrome chrome = new MenuChrome(paint);
	private final Rectangle backButton = new Rectangle(), page = new Rectangle(), inside = new Rectangle();
	private final Scroller scroller = new Scroller();
	private final Rectangle dealButton = new Rectangle(), infoButton = new Rectangle();
	private final String title, tag;
	private final List<OptionsPage> pages;
	private final Runnable deal;
	private final SideTabs tabs;
	private OptionItem dragging;
	private String versionLine;
	private boolean showingVersion;

	private OptionsScreen(GameHost game, String title, String tag, Runnable deal, OptionsPage... pages) {
		super(game);
		this.title = title;
		this.tag = tag;
		this.deal = deal;
		this.pages = Arrays.asList(pages);
		String[] names = new String[this.pages.size()];
		for (int i = 0; i < names.length; i++) {
			names[i] = this.pages.get(i).name;
		}
		tabs = new SideTabs(paint, null, names, null);
	}

	public static OptionsScreen setup(GameHost game) {
		Settings s = game.settings();
		return new OptionsScreen(game, "Custom game", "setup", game::newGame,
				new OptionsPage("Table", new DifficultyOption(s)),
				new OptionsPage("Rules",
						OptionItem.choice("Game mode", "Changing a rule below makes the game Custom.",
								() -> s.mode().label, () -> s.setMode(s.mode().next())),
						OptionItem.choice("Hand progression", "How many cards each hand deals, first to last.",
								() -> s.rules().order.label(s.rules().mostCards),
								() -> s.customize(r -> r.withOrder(r.order.next()))),
						OptionItem.toggle("Marathon", "Hands grow to " + RuleSet.MOST_CARDS + " cards, the whole deck.",
								() -> s.rules().mostCards == RuleSet.MOST_CARDS,
								() -> s.customize(r -> r.withMostCards(r.mostCards == RuleSet.MOST_CARDS ? RuleSet.USUAL_CARDS : RuleSet.MOST_CARDS))),
						OptionItem.toggle("Big bids", "Bigger bids are worth more.",
								() -> s.rules().bigBids, () -> s.customize(r -> r.withBigBids(!r.bigBids))),
						OptionItem.toggle("Blind bids", "Bids are made unseen and shown together; the dealer still can't make them add up.",
								() -> s.rules().blindBids, () -> s.customize(r -> r.withBlindBids(!r.blindBids))),
						OptionItem.toggle("Trumps must be broken", "No trump may be led until one has been played on another suit.",
								() -> s.rules().brokenTrumps, () -> s.customize(r -> r.withBrokenTrumps(!r.brokenTrumps))),
						OptionItem.toggle("Momentum", "Make your bid twice running and the next made bid scores double.",
								() -> s.rules().momentum, () -> s.customize(r -> r.withMomentum(!r.momentum))),
						OptionItem.toggle("Winner picks trump", "Whoever made the highest bid last hand names the next trump suit.",
								() -> s.rules().pickTrump, () -> s.customize(r -> r.withPickTrump(!r.pickTrump))),
						OptionItem.toggle("Hands won", "A made bid scores one; a tie for first plays on, one card a hand.",
								() -> s.rules().handsWon, () -> s.customize(r -> r.withHandsWon(!r.handsWon))),
						OptionItem.toggle("The widow", "The highest bid made last hand may swap a card for one of two set aside.",
								() -> s.rules().widow, () -> s.customize(r -> r.withWidow(!r.widow)))));
	}

	public static OptionsScreen options(GameHost game) {
		Settings s = game.settings();
		return new OptionsScreen(game, "Options", "options", null,
				new OptionsPage("Preferences",
						OptionItem.choice("Game speed", "How fast the cards and the other players move.",
								() -> s.fastGame() ? "Fast" : "Standard", () -> s.setFastGame(!s.fastGame())),
						OptionItem.choice("Hand sort", "Trumps on the left, then by suit or by rank.",
								() -> s.handSort().label, () -> s.setHandSort(s.handSort().next()))),
				new OptionsPage("Sound",
						OptionItem.toggle("Mute all", "Silences everything below, vibration included.", s::muted, () -> {
							s.setMuted(!s.muted());
							game.audio().startMusic();
						}),
						OptionItem.toggle("Music", "The background music.", s::music, () -> {
							s.setMusic(!s.music());
							game.audio().startMusic();
						}),
						OptionItem.toggle("Sound effects", "Cards, shuffles and fanfares.", s::sound, () -> {
							s.setSound(!s.sound());
							game.audio().play(Audio.Effect.PLAY_CARD);
						}),
						OptionItem.toggle("Button sounds", "Auditory feedback on actions.", s::buttonSounds,
								() -> s.setButtonSounds(!s.buttonSounds())),
						OptionItem.toggle("Vibration", "Haptic feedback.", s::vibration,
								() -> s.setVibration(!s.vibration()))),
				new OptionsPage("Display",
						OptionItem.toggle("Visual effects", "Glow, vignette and film grain.", s::effects,
								() -> s.setEffects(!s.effects()))),
				new OptionsPage("Practice",
						OptionItem.link("Practice round", "Learn the game by playing a short guided round.", () -> game.playPractice(false)),
						OptionItem.confirmed("Start fresh", "Forget everything, as a new player: tutorial, campaign, scores, settings.",
								game::startFresh)),
				new OptionsPage("Credits",
						OptionItem.license("libGDX", "The game engine. Apache License 2.0.", text("licenses/Apache-2.0.txt")),
						OptionItem.license("EB Garamond", "The text font. SIL Open Font License 1.1.", text("fonts/EBGaramond-OFL.txt")),
						OptionItem.license("Cinzel", "The heading font. SIL Open Font License 1.1.", text("fonts/Cinzel-OFL.txt")),
						OptionItem.license("DejaVu", "The suit signs in the fonts. DejaVu Fonts License.", text("fonts/DejaVu-LICENSE.txt"))));
	}

	private static String text(String path) {
		return Gdx.files.internal(path).readString("UTF-8");
	}

	@Override
	public void show() {
		super.show();
		for (OptionsPage p : pages) {
			for (OptionItem item : p.items) {
				item.shown();
			}
		}
	}

	@Override
	protected void update(float step) {
		shownFor += step;
	}

	@Override
	protected void draw() {
		ScreenUtils.clear(Palette.BG);
		begin();
		batch.draw(assets.table, 0, 0, w, h);
		tabs.draw(w, h, page);
		drawPage(pages.get(tabs.chosen()));
		chrome.header(title, backButton, w, h);
		if (deal != null) {
			chrome.headerButton(dealButton, "Deal", DEAL_W, true, w, h);
		} else {
			drawInfo();
		}
		batch.end();
	}

	private void drawInfo() {
		infoButton.set(w - 14 - INFO, h - MenuChrome.HEADER_H + (MenuChrome.HEADER_H - INFO) / 2, INFO, INFO);
		batch.draw(assets.info, infoButton.x, infoButton.y, INFO, INFO);
		paint.pressable(infoButton);
		if (!showingVersion) {
			return;
		}
		if (versionLine == null) {
			versionLine = "Oh Heck! " + (game.build().isEmpty() ? game.version() : game.version() + "  (" + game.build() + ")");
		}
		float x = w - 14 - INFO_W, y = infoButton.y - 8 - INFO_H;
		paint.frame(assets.panel, x, y, INFO_W, INFO_H);
		paint.textIn(paint.ui(1f, Palette.CREAM), versionLine, x, y, INFO_W, INFO_H);
	}

	private void drawPage(OptionsPage p) {
		paint.frame(assets.panel, page.x, page.y, page.width, page.height);
		inside.set(page.x + FRAME, page.y + FRAME, page.width - 2 * FRAME, page.height - 2 * FRAME);
		float content = PAGE_TOP + FRAME;
		for (OptionItem item : p.items) {
			content += item.height();
		}
		scroller.update(frameDelta(), Gdx.input.isTouched(), content - inside.height);
		if (paint.clipTo(inside)) {
			drawItems(p, page.y + page.height - PAGE_TOP + scroller.offset());
			paint.unclip();
		}
		scroller.drawBar(paint, inside, content);
	}

	private void drawItems(OptionsPage p, float top) {
		float y = top;
		for (int i = 0; i < p.items.size(); i++) {
			OptionItem item = p.items.get(i);
			y -= item.height();
			item.draw(paint, page.x, y, page.width);
			if (i < p.items.size() - 1 && item.dividedBelow() && p.items.get(i + 1).dividedBelow()) {
				paint.rect(page.x + OptionItem.PAD, y, page.width - 2 * OptionItem.PAD, 1, DIVIDER);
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
		for (OptionItem item : pages.get(tabs.chosen()).items) {
			if (inside.contains(x, y) && item.grabs(x, y)) {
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
		if (deal == null && infoButton.contains(x, y)) {
			showingVersion = !showingVersion;
			return;
		}
		showingVersion = false;
		if (backButton.contains(x, y)) {
			back();
			return;
		}
		if (deal != null && dealButton.contains(x, y)) {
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
		for (OptionItem item : pages.get(tabs.chosen()).items) {
			if (item.bounds.contains(x, y)) {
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
		return tabs.chosen() == 0 ? tag : tag + ":" + pages.get(tabs.chosen()).name.toLowerCase();
	}

	public void showPage(String name) {
		for (int i = 0; i < pages.size(); i++) {
			if (pages.get(i).name.equals(name)) {
				tabs.choose(i);
			}
		}
	}
}
