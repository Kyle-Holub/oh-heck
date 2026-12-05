package ohheck.screens;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Briefing;
import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.campaign.Stage;
import ohheck.campaign.TrickShots;
import ohheck.fx.Corridor;
import ohheck.fx.FallingCards;
import ohheck.fx.Sparks;
import ohheck.platform.Audio;
import ohheck.platform.GameOptions;
import ohheck.ui.BaseScreen;
import ohheck.ui.CardArt;
import ohheck.ui.GameHost;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TipPanel;

/*
 * The campaign. Arriving from the Play menu, the eye looks out into mist and sparkles, then drops through them to a
 * map inlaid in the tavern table (ChapterMap): a tavern for each chapter, marked by a brass medallion, the road between
 * them laying itself in, and a lamp over the current chapter that moves on when the next one opens. A tapped tavern's
 * medallion draws the eye in as the map goes dark and sparkles gather round it,
 * then twists away into itself like a whirlpool, the sparkles turning with it, and becomes a fog through which the
 * chapter fades in: a hall of arched doors, one for each stage (table, trick shots, final table, duel). A
 * tapped door swings open on a dark doorway of mist and sparkles and the camera dives through; the duel's door leads
 * instead into a corridor walked to the champion (a tavern's back passage in chapters 1 and 2, torchlit stone after), to
 * a door left ajar in the champion's light, which swings open into a flash of that light. A chapter's intro comes in
 * parts, each the first time: a welcome to its tavern and rules on entering, the players and what trick shots are for
 * once its table is won, and the champion's rule at the trick shot door, which then opens on a picker of the shots;
 * the final table and the duel are briefed before their first play. Chapter info replays the parts of the intro already
 * seen.
 * Each stage won earns one of the chapter's seals, shown under the map's taverns and on the hall's doors; coming back to
 * the hall with a new one stamps it down, and a seal that unlocks part of the chapter's look then turns it over as a
 * prize. The first time the map is seen, a few tips over it, as in the practice round, show how the campaign goes.
 * Locked medallions and doors jiggle their padlocks.
 */
public class CampaignScreen extends BaseScreen {

	private static final String MAP_LINE = "Four taverns, four champions. Win each chapter's duel to open the road ahead.";

	private static final float UNFOLD_LENGTH = 2.1f, TILT_FROM = 82f, DROP = 0.95f, MIST_LIFT = 1.5f, MIST_DEPTH = 700f, FAR = 1400f,
			NEAR = 700f;
	private static final Tween LOOK_DOWN = Tween.over(1.7f, Ease.OUT), MIST_FLY = Tween.over(1.7f, Ease.SMOOTH), MAP_LIGHT = Tween.over(0.9f, Ease.SMOOTH),
			INKING = Tween.over(0.7f, Ease.SMOOTH).after(1.6f),
			SEALS = Tween.over(0.4f, Ease.OUT).after(1.7f), HEADER_IN = Tween.over(0.6f, Ease.SMOOTH).after(0.1f);
	private static final float ARRIVE = 0.45f;
	private static final float WALK_LENGTH = 2.4f;
	private static final Tween WALK = Tween.over(WALK_LENGTH - 0.1f, Ease.SMOOTH).after(0.1f), WALK_IN = Tween.over(0.5f, Ease.OUT),
			WALK_FLASH = Tween.over(0.3f, Ease.IN).after(WALK_LENGTH - 0.3f);
	private static final float LAMP_FOLLOW = 2.5f, REVEAL_WAIT = 0.9f, REVEAL_LEN = 1.6f, REVEAL_FLIP_FROM = 0.35f, REVEAL_FLIP = 0.5f;
	private static final String INFO = "Chapter info";
	private static final float INFO_W = 210;

	private final MenuChrome chrome = new MenuChrome(paint);
	private final CardArt art;
	private final ChapterMap map;
	private final Corridor corridor;
	private final FallingCards fog;
	private final StageHall hall;
	private final SealWhirl whirl;
	private final Rectangle backButton = new Rectangle(), infoButton = new Rectangle();
	private final List<Briefing> info = new ArrayList<Briefing>();
	private final Sparks sparks = new Sparks();
	private final Color black = new Color(), doorLight = new Color(), flashTint = new Color();
	private final Matrix4 zoom = new Matrix4(), still = new Matrix4();
	private Chapter chosen, entering, revealing, jigglingSeal;
	private float unfoldFor = UNFOLD_LENGTH, enterFor, arrivedFor = ARRIVE, walkFor = -1, jiggleFor = Padlock.JIGGLE.end(),
			revealFor = REVEAL_LEN, lampAt = -1;
	private String header = "";
	private final BriefingView briefing;
	private final TipPanel tips;
	private final int[] sealsSeen = new int[Chapter.values().length];
	private final Set<Cosmetic.Part> unlocking = EnumSet.noneOf(Cosmetic.Part.class);
	private final Vector2 stampAt = new Vector2();
	private int introAt = -1;

	private record MapTip(String id, String text, Chapter about) {
	}

	private static final List<MapTip> INTRO = List.of(
			new MapTip("welcome", "Welcome to the campaign. Each chapter on this map is a tavern with its own playstyle and"
					+ " champion.", null),
			new MapTip("road", "Win a chapter's table, then beat its champion at a final table and in a duel to open the road"
					+ " to the next tavern.", Chapter.TWO),
			new MapTip("begin", "Tap the first tavern to begin.", Chapter.ONE));

	public CampaignScreen(GameHost game, FallingCards mist) {
		super(game);
		art = new CardArt(batch, assets);
		map = new ChapterMap(paint);
		whirl = new SealWhirl(paint);

		tips = new TipPanel(paint);
		Arrays.fill(sealsSeen, -1);
		corridor = new Corridor(assets);
		FallingCards doorway = new FallingCards(assets, GameOptions.random(game.options().seed, 0xD00AL), true);
		doorway.setFalling(false);
		hall = new StageHall(paint, doorway);
		briefing = new BriefingView(paint, art, hall);
		fog = mist;
	}

	public void unfoldMap() {
		chosen = null;
		unfoldFor = 0;
	}

	public void brief(Briefing b, Runnable then) {
		briefing.show(b, then);
	}

	public void go() {
		briefing.go();
	}

	public void sealsSeen(Chapter c) {
		sealsSeen[c.ordinal()] = sealMask(game.records().campaign(), c);
	}

	private static int sealMask(Campaign progress, Chapter c) {
		int mask = 0;
		for (int i = 0; i < Campaign.SEALS; i++) {
			mask |= progress.sealWon(c, i) ? 1 << i : 0;
		}
		return mask;
	}

	private boolean stampNewSeal() {
		Campaign progress = game.records().campaign();
		int was = sealsSeen[chosen.ordinal()], now = sealMask(progress, chosen);
		sealsSeen[chosen.ordinal()] = now;
		int fresh = was < 0 ? 0 : now & ~was;
		if (fresh == 0) {
			return false;
		}
		hall.stamp(Integer.numberOfTrailingZeros(fresh));
		unlocking.clear();
		int duel = 1 << (Campaign.SEALS - 1);
		for (Cosmetic.Part part : Cosmetic.Part.values()) {
			if (!part.wonWith(Integer.bitCount(was), (was & duel) != 0) && part.wonWith(Integer.bitCount(now), (now & duel) != 0)) {
				unlocking.add(part);
			}
		}
		return true;
	}

	private void briefTableWon() {
		if (game.records().campaign().won(chosen, Stage.TABLE) && game.settings().seeFirstTime(chosen.name() + ".WON")) {
			brief(Briefing.tableWon(chosen), briefing::close);
		}
	}

	public void openChapter(Chapter c) {
		chosen = c;
		if (c != null && sealsSeen[c.ordinal()] < 0) {
			sealsSeen(c);
		}
		header = c == null ? "" : "Chapter " + c.number();
		hall.show(c, game.records().campaign());
		briefing.close();
	}

	public void enter(Chapter c) {
		entering = c;
		enterFor = 0;
		fog.fly(0, 0);
	}

	public void introduce() {
		introAt = 0;
	}

	private MapTip introTip() {
		return introAt >= 0 && chosen == null && entering == null && LOOK_DOWN.done(unfoldFor) ? INTRO.get(introAt) : null;
	}

	public void endIntro() {
		introAt = -1;
	}

	private void nextIntroTip() {
		introAt++;
		if (introAt >= INTRO.size()) {
			introAt = -1;
			game.settings().setCampaignIntroSeen(true);
		}
	}

	private void unseal() {
		Chapter c = entering;
		entering = null;
		if (game.settings().seeFirstTime(c.name())) {
			brief(Briefing.chapter(c), () -> openChapter(c));
		}
	}

	public void openStage(int step) {
		hall.openDoor(step);
		game.audio().play(Audio.Effect.DOOR);
	}

	private void throughTheDoor(int step) {
		if (step == StageHall.DUEL) {
			walkFor = 0;
			corridor.enter(chosen.number() <= 2, championLight(chosen));
			corridor.walk(0);
			game.audio().play(Audio.Effect.FOOTSTEPS);
		} else {
			arrivedFor = 0;
			openStep(chosen, step);
		}
	}

	private Color championLight(Chapter c) {
		Color.rgb888ToColor(doorLight, Cosmetic.of(c).sparkle);
		return doorLight;
	}

	private void endOfTheCorridor() {
		walkFor = -1;
		arrivedFor = 0;
		openStep(chosen, StageHall.DUEL);
	}

	private void openStep(Chapter c, int step) {
		Stage s = StageHall.stageAt(step);
		if (s == Stage.TABLE) {
			game.playCampaign(c, s);
		} else if (s == null && game.settings().seeFirstTime(c.name() + ".SHOTS")) {
			brief(Briefing.championsRule(c), () -> pickShot(c));
		} else if (s == null) {
			pickShot(c);
		} else if (game.settings().seeFirstTime(c.name() + "." + s.name())) {
			brief(s == Stage.FINAL ? Briefing.finalTable(c) : Briefing.duel(c), () -> game.playCampaign(c, s));
		} else {
			game.playCampaign(c, s);
		}
	}

	public void pickShot(Chapter c) {
		briefing.pick(Briefing.shots(c, game.records().campaign()), i -> game.playTrickShot(TrickShots.of(c).get(i)));
	}

	private boolean busy() {
		return entering != null || hall.door() >= 0 || walkFor >= 0 || !LOOK_DOWN.done(unfoldFor);
	}

	@Override
	public void show() {
		super.show();
		game.audio().startMusic();
		walkFor = -1;
		hall.show(chosen, game.records().campaign());
		if (chosen != null && !stampNewSeal()) {
			briefTableWon();
		}
		if (revealing == null || revealFor >= REVEAL_LEN) {
			lampAt = lampTarget(game.records().campaign());
		}
	}

	@Override
	protected void update(float dt) {
		shownFor += dt;
		briefing.update(dt);
		unfoldFor += dt;
		arrivedFor += dt;
		jiggleFor += dt;
		float before = revealFor;
		revealFor += dt;
		if (revealing == null || revealFor >= REVEAL_FLIP_FROM) {
			lampAt += (lampTarget(game.records().campaign()) - lampAt) * Math.min(1, dt * LAMP_FOLLOW);
		}
		sparks.step(dt);
		if (!LOOK_DOWN.done(unfoldFor)) {
			float depth = MIST_FLY.progress(unfoldFor) * MIST_DEPTH;
			fog.fly(depth, depth - MIST_FLY.progress(unfoldFor - FallingCards.STREAK_STEP) * MIST_DEPTH);
			fog.update(dt, w, h);
		}
		if (entering != null) {
			float was = enterFor;
			enterFor += dt;
			sealMoments(was, enterFor);
			fog.update(dt, w, h);
			if (enterFor >= SealWhirl.LENGTH) {
				unseal();
			}
		}
		int through = hall.update(dt, w);
		if (hall.stampLands(stampAt)) {
			sparks.burst(stampAt.x, stampAt.y, 60);
			game.audio().play(Audio.Effect.LATCH);
			briefTableWon();
			if (!unlocking.isEmpty()) {
				game.showUnlocked(chosen, EnumSet.copyOf(unlocking));
				unlocking.clear();
			}
		}
		if (through >= 0) {
			throughTheDoor(through);
		}
		if (walkFor >= 0) {
			walkFor += dt;
			corridor.update(dt);
			corridor.walk(WALK.progress(walkFor));
			if (walkFor >= WALK_LENGTH) {
				endOfTheCorridor();
			}
		}
		float half = REVEAL_FLIP_FROM + REVEAL_FLIP / 2;
		if (revealing != null && before < half && revealFor >= half) {
			Rectangle r = map.marker(revealing);
			sparks.burst(r.x + r.width / 2, r.y + r.height / 2, 90);
			game.audio().play(Audio.Effect.LATCH);
		}
	}

	@Override
	public boolean animating() {
		return true;
	}

	@Override
	protected void draw() {
		if (walkFor >= 0) {
			drawCorridor();
			return;
		}
		ScreenUtils.clear(Color.BLACK);
		begin();
		Campaign progress = game.records().campaign();
		float top = h - MenuChrome.HEADER_H;
		map.layout(w, top);
		if (chosen == null) {
			drawMap(progress, top);
		} else {
			hall.draw(progress, chosen, top, w, h, shownFor);
		}
		if (briefing.showing()) {
			briefing.draw(w, h);
		}
		chrome.header(chosen == null ? "Campaign" : header, backButton, w, h);
		float veil = 1 - HEADER_IN.progress(unfoldFor);
		if (veil > 0) {
			paint.rect(0, h - MenuChrome.HEADER_H - 2, w, MenuChrome.HEADER_H + 2, black.set(0, 0, 0, veil));
		}
		if (chosen != null && !briefing.showing() && hall.door() < 0) {
			paint.button(infoButton, INFO, w - 30 - INFO_W / 2, h - MenuChrome.HEADER_H + (MenuChrome.HEADER_H - 44) / 2, INFO_W, 44,
					assets.buttonAlt);
		} else {
			infoButton.set(0, 0, 0, 0);
		}
		if (entering != null && enterFor >= 0) {
			drawSealing();
		}
		MapTip tip = introTip();
		if (tip != null) {
			tips.draw(tip.text(), tip.about() == null ? null : map.marker(tip.about()), w, h);
		}
		drawFlashes();
		batch.end();
	}

	private void sealMoments(float was, float now) {
		if (crossed(was, now, SealWhirl.TWIST.start())) {
			game.audio().play(Audio.Effect.WHOOSH);
		}
		if (crossed(was, now, SealWhirl.OPENS)) {
			openChapter(entering);
		}
	}

	private static boolean crossed(float was, float now, float at) {
		return was < at && now >= at;
	}

	private void drawSealing() {
		Rectangle m = map.marker(entering);
		whirl.draw(enterFor, m.x + m.width / 2, m.y + m.height / 2, w, h, assets.emblem(entering.emblem), fog);
	}

	private void drawFlashes() {
		float doorFor = hall.doorFor(), light = hall.door() >= 0 ? StageHall.DOOR_FLASH.progress(doorFor) : 0;
		if (hall.door() >= 0) {
			float glow = StageHall.DIVE.progress(doorFor) * (1 - light), size = w * (0.2f + glow * 1.2f);
			paint.glow(w / 2 - size / 2, h / 2 - size * 0.35f, size, size * 0.7f, Palette.LAMP, 0.45f * glow);
		}
		if (light > 0) {
			paint.flash(w, h, light);
		} else if (arrivedFor < ARRIVE) {
			float fade = 1 - arrivedFor / ARRIVE;
			paint.flash(w, h, fade * fade);
		}
	}

	private void drawMap(Campaign progress, float top) {
		float down = LOOK_DOWN.progress(unfoldFor), tilt = TILT_FROM * (1 - down), distance = MathUtils.lerp(FAR, NEAR, down);
		boolean looking = !LOOK_DOWN.done(unfoldFor);
		if (looking) {
			float table = 0.4f * MAP_LIGHT.progress(unfoldFor), drop = -(1 - down) * h * DROP;
			batch.setColor(table, table, table, 1);
			batch.draw(assets.table, 0, drop, w, h);
			batch.setColor(Color.WHITE);
			map.drawMap(tilt, distance, MAP_LIGHT.progress(unfoldFor), drop);
			map.drawLamp(lampAt, MAP_LIGHT.progress(unfoldFor), tilt, distance, drop);
			float mistY = h / 2 + down * h * MIST_LIFT;
			fog.drawMist(batch, w / 2, mistY);
			fog.draw(batch, w / 2, mistY);
			return;
		}
		if (entering != null && enterFor >= 0) {
			Rectangle m = map.marker(entering);
			batch.setTransformMatrix(Painter.lookInto(zoom, m.x + m.width / 2, m.y + m.height / 2, SealWhirl.ZOOM_IN.progress(enterFor),
					SealWhirl.scale(enterFor), w, h));
		}
		map.drawMap(0, NEAR, 1, 0);
		float seals = SEALS.progress(unfoldFor), pulse = 0.8f + 0.2f * MathUtils.sin(shownFor * 2f);
		map.drawTrail(progress, INKING.progress(unfoldFor));
		Chapter lit = current(progress);
		float leaving = entering != null && enterFor >= 0 ? 1 - SealWhirl.ZOOM_IN.progress(enterFor) : 1;
		for (Chapter c : Chapter.values()) {
			if (c == entering && enterFor >= 0) {
				if (c == lit) {
					map.drawGlow(c, seals * pulse * leaving);
				}
				continue;
			}
			if (progress.open(c)) {
				paint.pressable(map.marker(c));
			}
			map.drawMarker(c, seals, opened(progress, c), c == jigglingSeal ? Padlock.JIGGLE.raw(jiggleFor) : 1, c == lit, pulse);
		}
		map.drawLamp(lampAt, MAP_LIGHT.progress(unfoldFor), 0, NEAR, 0);
		for (Chapter c : Chapter.values()) {
			map.drawLabel(progress, c, c == entering && enterFor >= 0 ? seals * leaving : seals, opened(progress, c));
		}
		paint.centred(paint.ui(1.0f, Palette.CREAM, seals), MAP_LINE, w / 2, top - 30);
		if (entering == null) {
			sparks.draw(batch, assets.glow);
		}
		batch.setTransformMatrix(still);
	}

	private void drawCorridor() {
		ScreenUtils.clear(Color.BLACK);
		begin();
		corridor.draw(batch, w, h);
		float in = 1 - WALK_IN.progress(walkFor);
		paint.flash(w, h, in * in);
		float out = WALK_FLASH.progress(walkFor);
		if (out > 0) {
			paint.rect(0, 0, w, h, flashTint.set(doorLight).lerp(Color.WHITE, out * out * 0.5f).mul(1, 1, 1, out));
		}
		batch.end();
	}

	private void showInfo(Chapter c) {
		info.clear();
		info.add(Briefing.chapter(c));
		if (game.records().campaign().won(c, Stage.TABLE)) {
			info.add(Briefing.tableWon(c));
		}
		if (game.settings().seen(c.name() + ".SHOTS")) {
			info.add(Briefing.championsRule(c));
		}
		nextInfo();
	}

	private void nextInfo() {
		if (info.isEmpty()) {
			briefing.close();
		} else {
			brief(info.remove(0), this::nextInfo);
		}
	}

	public void reveal(Chapter next) {
		chosen = null;
		briefing.close();
		revealing = next;
		revealFor = -REVEAL_WAIT;
		lampAt = next == null ? lampAt : next.ordinal() - 1;
	}

	private float opened(Campaign progress, Chapter c) {
		boolean showing = c == revealing && revealFor < REVEAL_LEN;
		return !progress.open(c) ? 0 : showing ? MathUtils.clamp((revealFor - REVEAL_FLIP_FROM) / REVEAL_FLIP, 0, 1) : 1;
	}

	private float lampTarget(Campaign progress) {
		Chapter c = current(progress);
		return c == null ? Chapter.values().length - 1 : c.ordinal();
	}

	private Chapter current(Campaign progress) {
		for (Chapter c : Chapter.values()) {
			if (progress.open(c) && !progress.cleared(c)) {
				return c;
			}
		}
		return null;
	}

	private void jiggle() {
		jiggleFor = 0;
		game.audio().play(Audio.Effect.TANKARD);
		game.audio().buzz(Audio.Buzz.DOUBLE);
	}

	@Override
	protected void tap(float x, float y) {
		if (walkFor >= 0) {
			endOfTheCorridor();
			return;
		}
		if (busy()) {
			return;
		}
		if (introTip() != null) {
			nextIntroTip();
			return;
		}
		if (briefing.showing()) {
			briefing.tap(x, y, backButton.contains(x, y));
			return;
		}
		if (backButton.contains(x, y)) {
			back();
			return;
		}
		Campaign progress = game.records().campaign();
		if (chosen == null) {
			for (Chapter c : Chapter.values()) {
				if (map.marker(c).contains(x, y)) {
					if (progress.open(c)) {
						enter(c);
					} else {
						jigglingSeal = c;
						jiggle();
					}
					return;
				}
			}
			return;
		}
		if (infoButton.contains(x, y)) {
			showInfo(chosen);
			return;
		}
		int arch = hall.archAt(x, y);
		if (arch >= 0 && StageHall.open(progress, chosen, arch)) {
			openStage(arch);
		} else if (arch >= 0) {
			hall.jiggle(arch);
			jiggle();
		}
	}

	@Override
	protected void back() {
		if (entering != null || hall.door() >= 0 || walkFor >= 0) {
			return;
		}
		if (briefing.showing()) {
			briefing.back();
		} else if (chosen != null) {
			chosen = null;
		} else {
			game.back();
		}
	}

	@Override
	public String stateTag() {
		if (!LOOK_DOWN.done(unfoldFor)) {
			return "unfolding";
		}
		if (entering != null && enterFor >= 0) {
			return "entering";
		}
		if (hall.door() >= 0) {
			return "door";
		}
		if (walkFor >= 0) {
			return "corridor";
		}
		if (briefing.showing()) {
			return briefing.tag();
		}
		if (introTip() != null) {
			return "map:" + introTip().id();
		}
		return chosen == null ? "campaign" : "chapter:" + chosen.number();
	}
}
