package ohheck;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;

import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.Stage;
import ohheck.campaign.TrickShot;
import ohheck.fx.FallingCards;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.platform.Settings;
import ohheck.players.Seating;
import ohheck.records.LoggedGame;
import ohheck.records.Records;
import ohheck.records.SavedGame;
import ohheck.screens.CampaignScreen;
import ohheck.screens.ChapterClearedScreen;
import ohheck.screens.DeckScreen;
import ohheck.screens.HallOfFameScreen;
import ohheck.screens.OptionsScreen;
import ohheck.screens.ParleyScreen;
import ohheck.screens.PlayMenuScreen;
import ohheck.screens.TableScreen;
import ohheck.screens.TitleScreen;
import ohheck.table.ParleyTable;
import ohheck.table.Table;
import ohheck.ui.Assets;
import ohheck.ui.BaseScreen;
import ohheck.ui.GameHost;
import ohheck.ui.PostProcessor;
import ohheck.util.Dates;
import ohheck.util.Log;

/*
 * The libGDX entry point for Android and desktop: owns the shared services and the screens. While a screen rests, with
 * nothing but small glows moving, every other frame shows the last scene again instead of drawing it.
 */
public class OhHeckGame extends Game implements GameHost {

	public static final String VERSION = "alpha-1.1.14";
	private static final String SCRIPTED_DAY = "2026-12-31";

	private final GameOptions options;

	private String build = "";
	private SpriteBatch batch;
	private Assets assets;
	private Settings settings;
	private Audio audio;
	private PostProcessor post;
	private Records records;

	private final Screens screens = new Screens(this);
	private TitleScreen title;
	private OptionsScreen optionsScreen, setupScreen;
	private PlayMenuScreen playMenu;
	private HallOfFameScreen hallOfFame;
	private DeckScreen deckScreen;
	private CampaignScreen campaignScreen;
	private ChapterClearedScreen clearedScreen;
	private TableScreen practicePlay, shotTable;
	private final List<Screen> keptScreens = new ArrayList<Screen>();
	private TableScreen table;
	private ParleyScreen parley;

	private final FramePacer pacer = new FramePacer();
	private final FrameReadout readout = new FrameReadout();
	private boolean capturing, repeating, sceneFresh;

	public OhHeckGame() {
		this(new GameOptions());
	}

	public OhHeckGame(GameOptions options) {
		this.options = options;
	}

	@Override
	public void create() {
		Log.to((tag, message, cause) -> {
			if (cause != null) {
				Gdx.app.error(tag, message, cause);
			} else {
				Gdx.app.error(tag, message);
			}
		});
		Gdx.input.setCatchKey(Input.Keys.BACK, true);
		batch = new SpriteBatch();
		if (options.fixedStep > 0) {
			Dates.stayAt(SCRIPTED_DAY);
		} else if (Gdx.files.internal("build.txt").exists()) {
			build = Gdx.files.internal("build.txt").readString("UTF-8").trim();
		}
		settings = new Settings();
		assets = new Assets(settings);
		records = new Records(settings.recordStore(), options.persist, options.log);
		audio = new Audio(settings);
		post = new PostProcessor(options.grain);
		title = kept(new TitleScreen(this));
		optionsScreen = kept(OptionsScreen.options(this));
		setupScreen = kept(OptionsScreen.setup(this));
		FallingCards mist = new FallingCards(assets, GameOptions.random(options.seed, 0xF06L), true);
		mist.setFalling(false);
		playMenu = kept(new PlayMenuScreen(this, mist));
		hallOfFame = kept(new HallOfFameScreen(this));
		deckScreen = kept(new DeckScreen(this));
		campaignScreen = kept(new CampaignScreen(this, mist));
		clearedScreen = kept(new ChapterClearedScreen(this));
		screens.replaceAll(title);
	}

	private <T extends Screen> T kept(T screen) {
		keptScreens.add(screen);
		return screen;
	}

	@Override
	public void render() {
		readout.due(settings.devMode() && options.fixedStep == 0, this::screenTag);
		pacer.startFrame();
		readout.starts();
		boolean fixed = options.fixedStep > 0;
		repeating = sceneFresh && !fixed && settings.effects() && getScreen() instanceof BaseScreen now && now.resting();
		boolean effects = drawsThisFrame() && settings.effects() && post.begin();
		capturing = effects;
		sceneFresh = effects;
		float delta = fixed ? options.fixedStep : Gdx.graphics.getDeltaTime();
		Screen was = getScreen();
		if (was != null) {
			was.render(delta);
		}
		if (getScreen() != was && getScreen() != null) {
			getScreen().render(0);
		}
		audio.update(delta);
		assets.update(delta);
		if (!fixed) {
			screens.drawChange(batch, assets, delta);
		}
		if (effects) {
			post.end();
		} else if (repeating) {
			post.showScene();
		}
		capturing = false;
		readout.draw(batch, assets);
		readout.worked();
		Screen s = getScreen();
		pacer.endFrame(!fixed && !screens.changing() && s instanceof BaseScreen still && !still.animating());
		if (options.frameListener != null && s instanceof BaseScreen shown) {
			options.frameListener.onFrame(shown.stateTag());
		}
	}

	private String screenTag() {
		return getScreen() instanceof BaseScreen shown ? shown.stateTag() : "";
	}

	@Override
	public String frameReport() {
		return readout.report(build.isEmpty() ? VERSION : build, options.device + ", effects " + (settings.effects() ? "on" : "off"));
	}

	@Override
	public boolean drawsThisFrame() {
		return !repeating && options.drawsNextFrame();
	}

	@Override
	public void resize(int width, int height) {
		sceneFresh = false;
		super.resize(width, height);
	}

	@Override
	public void resume() {
		sceneFresh = false;
		readout.interrupted();
		super.resume();
	}

	@Override
	public String version() {
		return VERSION;
	}

	@Override
	public String build() {
		return build;
	}

	@Override
	public GameOptions options() {
		return options;
	}

	@Override
	public SpriteBatch batch() {
		return batch;
	}

	@Override
	public Assets assets() {
		return assets;
	}

	@Override
	public Settings settings() {
		return settings;
	}

	@Override
	public Audio audio() {
		return audio;
	}

	@Override
	public PostProcessor post() {
		return post;
	}

	@Override
	public Records records() {
		return records;
	}

	public TitleScreen title() {
		return title;
	}

	public PlayMenuScreen playMenu() {
		return playMenu;
	}

	public OptionsScreen optionsScreen() {
		return optionsScreen;
	}

	public HallOfFameScreen hallOfFame() {
		return hallOfFame;
	}

	public CampaignScreen campaignScreen() {
		return campaignScreen;
	}

	public Table practiceTable() {
		return practicePlay.table();
	}

	public Table trickShotTable() {
		return shotTable.table();
	}

	@Override
	public void fitViewportToTarget() {
		if (capturing) {
			Gdx.gl.glViewport(0, 0, post.sceneWidth(), post.sceneHeight());
		}
	}

	@Override
	public void back() {
		screens.back(title);
	}

	@Override
	public void showTitle() {
		screens.replaceAll(title);
	}

	@Override
	public void showPlayMenu() {
		playMenu.askIfNew();
		screens.flashTo(playMenu);
	}

	@Override
	public void showGameSetup() {
		screens.open(setupScreen);
	}

	@Override
	public void showOptions() {
		screens.open(optionsScreen);
	}

	@Override
	public void showHallOfFame(LoggedGame justPlayed) {
		hallOfFame.open(justPlayed);
		screens.open(hallOfFame);
	}

	@Override
	public void showDeck() {
		screens.open(deckScreen);
	}

	public DeckScreen deckScreen() {
		return deckScreen;
	}

	@Override
	public void showCampaign() {
		boolean fromTable = getScreen() instanceof TableScreen || getScreen() instanceof ParleyScreen, fromMenu = getScreen() == playMenu;
		if (fromMenu) {
			campaignScreen.unfoldMap();
		}
		if (!settings.campaignIntroSeen() && !options.autoplayHuman) {
			campaignScreen.map().introduce();
		}
		if (fromMenu) {
			screens.cutTo(campaignScreen);
		} else {
			screens.replaceAll(campaignScreen, title, playMenu);
			if (fromTable) {
				screens.flash();
			}
		}
	}

	@Override
	public void showChapter(Chapter chapter) {
		campaignScreen.returnFromTable(chapter);
		showCampaign();
		screens.cut();
	}

	@Override
	public void showBoard(Chapter chapter) {
		campaignScreen.returnToBoard(chapter);
		showCampaign();
	}

	@Override
	public void playCampaign(Chapter chapter, Stage stage) {
		table = TableScreen.campaign(this, chapter, stage);
		showTable();
	}

	@Override
	public void playFinalThree(Chapter chapter, Seating three) {
		table = TableScreen.finalThree(this, chapter, three);
		showTable();
	}

	@Override
	public void playParley(Chapter chapter) {
		parley = new ParleyScreen(this, chapter);
		screens.replaceAll(parley, title, playMenu, campaignScreen);
		screens.flash();
	}

	public ParleyTable parleyTable() {
		return parley.table();
	}

	private void showTable() {
		if (table.table().inCampaign()) {
			screens.replaceAll(table, title, playMenu, campaignScreen);
			screens.flash();
		} else {
			screens.replaceAll(table);
		}
	}

	@Override
	public void playPractice(boolean firstTime) {
		practicePlay = TableScreen.practice(this, firstTime);
		screens.open(practicePlay);
	}

	@Override
	public void finishPractice() {
		settings.setKnowsHowToPlay(true);
		screens.flashBack(title);
	}

	@Override
	public void playTrickShot(TrickShot shot) {
		boolean again = shotTable != null && getScreen() == shotTable;
		shotTable = TableScreen.trickShot(this, shot);
		if (again) {
			screens.swap(shotTable);
		} else {
			screens.open(shotTable);
		}
	}

	@Override
	public void showChapterCleared(Chapter chapter) {
		campaignScreen.chapter().sealsSeen(chapter);
		showCampaign();
		campaignScreen.reveal(chapter.next());
		clearedScreen.open(chapter);
		screens.open(clearedScreen);
	}

	@Override
	public void showUnlocked(Chapter chapter, Set<Cosmetic.Part> parts) {
		clearedScreen.openUnlocks(chapter, parts);
		screens.open(clearedScreen);
	}

	@Override
	public void newGame() {
		table = TableScreen.fresh(this);
		showTable();
	}

	@Override
	public void abandonGame() {
		records.clearSavedGame();
		table = null;
		screens.replaceAll(setupScreen, title, playMenu);
	}

	@Override
	public void continueGame() {
		if (tableInProgress() == null) {
			newGame();
			return;
		}
		showTable();
		screens.cut();
	}

	@Override
	public TableScreen tableInProgress() {
		if (table == null) {
			SavedGame saved = records.savedGame(GameOptions.random(options.seed, 0x5A7EL));
			table = saved == null ? null : TableScreen.resume(this, saved);
		}
		return table;
	}

	@Override
	public SavedGame gameInProgress() {
		return tableInProgress() == null ? null : table.table().inProgress();
	}

	@Override
	public void drawOffscreen(BaseScreen screen, FrameBuffer target) {
		boolean was = capturing;
		capturing = false;
		target.begin();
		screen.drawStill();
		target.end();
		capturing = was;
	}

	@Override
	public void startFresh() {
		settings.forgetEverything();
		records.forgetEverything();
		assets.dress(settings);
		table = null;
		campaignScreen.chapter().startFresh();
		title.replayIntro();
		screens.replaceAll(title);
		audio.startMusic();
	}

	@Override
	public boolean hasGameInProgress() {
		if (table != null) {
			return !table.table().isGameOver();
		}
		return records.hasSavedGame();
	}

	@Override
	public void dispose() {
		super.dispose();
		for (Screen s : keptScreens) {
			s.dispose();
		}
		audio.dispose();
		post.dispose();
		assets.dispose();
		batch.dispose();
	}
}
