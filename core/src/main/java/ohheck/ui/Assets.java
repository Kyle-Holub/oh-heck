package ohheck.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FileTextureData;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

import ohheck.campaign.Badge;
import ohheck.campaign.Chapter;
import ohheck.campaign.Cosmetic;
import ohheck.platform.Settings;
import ohheck.players.Difficulty;
import ohheck.rules.Card;
import ohheck.rules.Suit;
import ohheck.util.Blur;
import ohheck.util.Keys;

/*
 * Every texture, font and nine-patch the game draws.
 * Big pictures that only some screens show, and the looks a player may never put on, load when they are first drawn
 * (OnDemand), or are decoded in the background once a screen that leads to them opens.
 * What is decoded early is uploaded one picture a frame, before the screen that shows it. The biggest are let go again
 * once they haven't been drawn for a while. Those with see-through parts are kept as two files, colours and outline (Cutout).
 */
public final class Assets implements Disposable {

	public static final int CARD_W = 73, CARD_H = 98, BOARDS = Chapter.values().length;

	public static final float UI_BASE = 16f / 42f, SERIF_BASE = 16f / 52f;

	public static final int DIGIT_W = 64, DIGIT_H = 88, PLAIN_ZERO = 10;

	private static final int PANEL_BORDER = 16, NOTE_BORDER = 32, PLATE_BORDER = 24, HIGHLIGHT_BORDER = 24;

	private static final float KEPT_UNSEEN = 30;

	private final Array<Disposable> owned = new Array<Disposable>();
	private final Array<OnDemand> big = new Array<OnDemand>();

	public Texture table;
	private final OnDemand[] felts = new OnDemand[Cosmetic.values().length];
	public final OnDemand openHandBoard = big("images/open_hand_board.jpg");
	public final Texture cardSlot, momentumCoin, momentumSlot, stopwatch, stopwatchSeconds, stopwatchMinutes;
	public final Texture bell, slate, chalkCrown, chalkTankard;

	private final CardFaces faces = new CardFaces();
	private final OnDemand[] backs = new OnDemand[Cosmetic.values().length], kings = new OnDemand[Cosmetic.values().length],
			queens = new OnDemand[Cosmetic.values().length];
	private final Texture[] backBlurs = new Texture[Cosmetic.values().length];
	private final TextureRegion back = new TextureRegion(), backBlur = new TextureRegion();
	public final Texture shadow, lockedCard;

	public final OnDemand campaignMap = big("images/map.jpg"), gauntletMap = big("images/map_gauntlet.jpg");
	private final OnDemand[] boards = new OnDemand[BOARDS];
	public final Texture campaignFace, badge;
	private final Texture[] championBadges = new Texture[Chapter.values().length], featBadges = new Texture[Badge.values().length];
	public final OnDemand badgeCase = big("images/badge_case.jpg"), badgeGlass = big("images/badge_glass.png");
	public final Texture pencilCircle, medallion, medallionGold, medallionLocked, lampShade, sealLocked, giltRing;
	public final Texture pin, nail, clip, tray, envelopeBack, envelopePocket, envelopeFlap, waxSeal, waxSealBlack, waxSealGold;

	public static final int TABLE_DOORS = 4;
	private final HallArt[] halls = new HallArt[Chapter.values().length];
	public final OnDemand castleBanner = cutout("images/castle_banner");
	public final Texture sealSocket, castleBrazier, castleChain, castleRays;
	public final Texture buntingFlag;
	public final Texture stepShots, pipOn, duelCrown, duelCrownLocked;

	public final Texture stoneWall, stoneFloor, tavernWall, tavernFloor, tavernCeiling, tavernRug, tavernPaintingA,
			tavernPaintingB, tavernDoor, tavernShelf;

	public final Texture menuContinue, menuCampaign, menuCustom;

	public final Texture titleText, bidTricksText, setText, trickWonText, makeBidText, gameOverText;

	private final Texture[] emblems = new Texture[Suit.values().length];
	public final Texture[] levelBadge = new Texture[Difficulty.values().length];
	public final Texture padlock, stopwatchIcon, dealerIcon, dealerBack, trickIcon, overIcon, zeroIcon, waitingIcon;
	public final Texture bidOpen, bidTaken, bidOver, bidDigits;
	private final TextureRegion[] digits = new TextureRegion[11];

	public final NinePatch panel, panelTurn, panelWait, button, buttonAlt, buttonOff, plate, highlight;
	public final NinePatch[] notes = new NinePatch[BOARDS];
	public final Texture white, fadeDown, stroke, ring, glow;

	public final BitmapFont font;
	public final BitmapFont serif;

	public static class OnDemand {

		final String path;
		private Texture texture;
		private Prepared<Pixmap> decoding;
		private float unseenFor;

		private OnDemand(String path) {
			this.path = path;
		}

		public void prepare() {
			unseenFor = 0;
			if (texture == null && decoding == null) {
				decoding = new Prepared<Pixmap>(this::decode);
			}
		}

		public Texture get() {
			unseenFor = 0;
			if (texture == null) {
				texture = load();
			}
			return texture;
		}

		private Texture load() {
			Pixmap decoded = decoding == null ? decode() : decoding.get();
			decoding = null;
			return upload(decoded);
		}

		Pixmap decode() {
			return new Pixmap(Gdx.files.internal(path));
		}

		Texture upload(Pixmap decoded) {
			return Textures.loose(path, decoded);
		}

		private boolean uploadPrepared() {
			if (decoding == null || !decoding.done()) {
				return false;
			}
			texture = load();
			return true;
		}

		private void unseen(float delta, Texture worn) {
			unseenFor += delta;
			if (unseenFor >= KEPT_UNSEEN && texture != worn) {
				letGo();
			}
		}

		private void letGo() {
			if (texture != null) {
				texture.dispose();
				texture = null;
			}
		}
	}

	private static final class Cutout extends OnDemand {

		private Cutout(String path) {
			super(path);
		}

		@Override
		Pixmap decode() {
			return Textures.cutOut(path + ".jpg", path + "_cut.png");
		}

		@Override
		Texture upload(Pixmap decoded) {
			Texture t = Textures.loose(decoded);
			decoded.dispose();
			return t;
		}
	}

	private static final class Felt extends OnDemand {

		private Felt(Cosmetic c) {
			super("images/" + c.felt + ".jpg");
		}

		@Override
		Texture upload(Pixmap decoded) {
			return Textures.linear(new Texture(new FileTextureData(Gdx.files.internal(path), decoded, null, false)));
		}
	}

	public Assets(Settings settings) {
		for (Cosmetic c : Cosmetic.values()) {
			backs[c.ordinal()] = new OnDemand("images/" + c.back + ".png");
			kings[c.ordinal()] = new OnDemand("images/" + c.faces + "_king.png");
			queens[c.ordinal()] = new OnDemand("images/" + c.faces + "_queen.png");
			felts[c.ordinal()] = big(new Felt(c));
		}
		dress(settings);
		cardSlot = mipmapped("images/card_slot.png");
		momentumCoin = mipmapped("images/momentum_coin.png");
		momentumSlot = mipmapped("images/momentum_slot.png");
		stopwatch = mipmapped("images/stopwatch.png");
		stopwatchSeconds = mipmapped("images/stopwatch_seconds.png");
		stopwatchMinutes = mipmapped("images/stopwatch_minutes.png");
		bell = mipmapped("images/bell.png");
		slate = mipmapped("images/slate.png");
		chalkCrown = mipmapped("images/chalk_crown.png");
		chalkTankard = mipmapped("images/chalk_tankard.png");

		shadow = Textures.linear(own(new Texture(Gdx.files.internal("images/shadow.png"))));
		lockedCard = mipmapped("images/locked_card.png");

		for (int i = 0; i < BOARDS; i++) {
			boards[i] = big("images/board_ch" + (i + 1) + ".jpg");
		}
		campaignFace = mipmapped("images/campaign_face.png");
		badge = mipmapped("images/badge.png");
		for (Chapter c : Chapter.values()) {
			championBadges[c.ordinal()] = mipmapped("images/badge_ch" + c.number() + ".png");
		}
		for (Badge b : Badge.values()) {
			featBadges[b.ordinal()] = mipmapped("images/badge_" + Keys.of(b) + ".png");
		}
		pencilCircle = mipmapped("images/pencil_circle.png");
		medallion = mipmapped("images/medallion.png");
		medallionGold = mipmapped("images/medallion_gold.png");
		medallionLocked = mipmapped("images/medallion_locked.png");
		lampShade = mipmapped("images/lamp_shade.png");
		sealLocked = mipmapped("images/seal_locked.png");
		giltRing = mipmapped("images/gilt_ring.png");
		pin = mipmapped("images/pin.png");
		nail = mipmapped("images/nail.png");
		clip = mipmapped("images/clip.png");
		tray = mipmapped("images/tray.png");
		envelopeBack = mipmapped("images/envelope_back.png");
		envelopePocket = mipmapped("images/envelope_pocket.png");
		envelopeFlap = mipmapped("images/envelope_flap.png");
		waxSeal = mipmapped("images/wax_seal.png");
		waxSealBlack = mipmapped("images/wax_seal_black.png");
		waxSealGold = mipmapped("images/wax_seal_gold.png");

		buntingFlag = mipmapped("images/bunting_flag.png");
		stepShots = mipmapped("images/step_shots.png");
		pipOn = mipmapped("images/pip_on.png");
		sealSocket = mipmapped("images/seal_socket.png");
		castleBrazier = mipmapped("images/castle_brazier.png");
		castleChain = mipmapped("images/castle_chain.png");
		castleRays = mipmapped("images/castle_rays.png");
		for (Chapter c : Chapter.values()) {
			halls[c.ordinal()] = new HallArt(this, c.number(), c.castle());
		}
		duelCrown = mipmapped("images/duel_crown.png");
		duelCrownLocked = mipmapped("images/duel_crown_locked.png");

		stoneWall = tiled("images/stone_wall.png");
		stoneFloor = tiled("images/stone_floor.png");
		tavernWall = tiled("images/tavern_wall.png");
		tavernFloor = tiled("images/tavern_floor.png");
		tavernCeiling = tiled("images/tavern_ceiling.png");
		tavernRug = tiled("images/tavern_rug.png");
		tavernPaintingA = mipmapped("images/tavern_painting_a.png");
		tavernPaintingB = mipmapped("images/tavern_painting_b.png");
		tavernDoor = mipmapped("images/tavern_door.png");
		tavernShelf = mipmapped("images/tavern_shelf.png");

		menuContinue = mipmapped("images/menu_continue.png");
		menuCampaign = mipmapped("images/menu_campaign.png");
		menuCustom = mipmapped("images/menu_custom.png");

		titleText = mipmapped("images/titleText.png");
		bidTricksText = mipmapped("images/bidTricks.png");
		setText = mipmapped("images/setText.png");
		trickWonText = mipmapped("images/trickWonText.png");
		makeBidText = mipmapped("images/makeBidText.png");
		gameOverText = mipmapped("images/gameOver.png");

		for (Suit s : Suit.values()) {
			emblems[s.ordinal()] = mipmapped("images/emblem_" + Keys.of(s) + ".png");
		}
		for (Difficulty d : Difficulty.values()) {
			levelBadge[d.ordinal()] = mipmapped("images/level_" + d.key() + ".png");
		}
		padlock = mipmapped("images/padlock.png");
		stopwatchIcon = mipmapped("images/stopwatch_icon.png");
		dealerIcon = mipmapped("images/icon_dealer.png");
		dealerBack = mipmapped("images/icon_dealer_back.png");
		trickIcon = mipmapped("images/icon_trick.png");
		overIcon = mipmapped("images/icon_over.png");
		zeroIcon = mipmapped("images/icon_zero.png");
		waitingIcon = mipmapped("images/icon_waiting.png");
		bidOpen = mipmapped("images/bid_open.png");
		bidTaken = mipmapped("images/bid_taken.png");
		bidOver = mipmapped("images/bid_over.png");
		bidDigits = mipmapped("images/bid_digits.png");
		cutDigits();

		panel = ninePatch("panel");
		panelTurn = ninePatch("panel_turn");
		panelWait = ninePatch("panel_wait");
		button = ninePatch("button");
		buttonAlt = ninePatch("button_alt");
		buttonOff = ninePatch("button_off");
		plate = halfSize("plate", PLATE_BORDER);
		highlight = ninePatch("highlight", HIGHLIGHT_BORDER);
		for (int i = 0; i < BOARDS; i++) {
			notes[i] = halfSize("note_ch" + (i + 1), NOTE_BORDER);
		}
		white = own(DrawnTextures.whitePixel());
		fadeDown = own(DrawnTextures.fadeDown());
		ring = own(DrawnTextures.ring(256));
		stroke = own(DrawnTextures.stroke(32, 160));
		glow = mipmapped("images/glow.png");

		font = bitmapFont("ui");
		serif = bitmapFont("serif");
	}

	public HallArt hall(Chapter c) {
		return halls[c.ordinal()];
	}

	OnDemand cutout(String path) {
		return big(new Cutout(path));
	}

	OnDemand big(String path) {
		return big(new OnDemand(path));
	}

	private OnDemand big(OnDemand picture) {
		big.add(picture);
		return picture;
	}

	public void update(float delta) {
		for (int i = 0; i < big.size; i++) {
			big.get(i).unseen(delta, table);
		}
		uploadOnePrepared();
	}

	private void uploadOnePrepared() {
		for (int i = 0; i < big.size; i++) {
			if (big.get(i).uploadPrepared()) {
				return;
			}
		}
		faces.uploadPrepared();
	}

	private void cutDigits() {
		for (int i = 0; i < digits.length; i++) {
			digits[i] = new TextureRegion(bidDigits, i * DIGIT_W, 0, DIGIT_W, DIGIT_H);
		}
	}

	public TextureRegion face(Card c) {
		return faces.face(c);
	}

	public void dress(Settings s) {
		Cosmetic before = faces.worn();
		dress(s.cardBack(), s.cardFaces(), s.felt());
		faces.keepOnly(s.cardFaces(), before);
	}

	public void dress(Cosmetic look) {
		dress(look, look, look);
	}

	public void prepareLook(Cosmetic look) {
		faces.prepare(look);
		felts[look.ordinal()].prepare();
	}

	public void prepareSamples() {
		for (int i = 0; i < felts.length; i++) {
			felts[i].prepare();
			backs[i].prepare();
			kings[i].prepare();
			queens[i].prepare();
		}
	}

	public boolean facesReady(Cosmetic look) {
		return faces.ready(look);
	}

	private void dress(Cosmetic cardBack, Cosmetic cardFaces, Cosmetic felt) {
		faces.dress(cardFaces);
		table = feltOf(felt);
		Color.rgb888ToColor(Palette.SPARKLE, felt.sparkle);
		Palette.CARD_DIM.set(1, 0.92f, 0.84f, 1).mul(cardFaces.dimmed, cardFaces.dimmed, cardFaces.dimmed, 1);
		back.setRegion(backOf(cardBack));
		backBlur.setRegion(blurredBackOf(cardBack));
	}

	public Texture backOf(Cosmetic c) {
		return backs[c.ordinal()].get();
	}

	private Texture blurredBackOf(Cosmetic c) {
		if (backBlurs[c.ordinal()] == null) {
			Pixmap back = Textures.rgba("images/" + c.back + ".png");
			Pixmap soft = Textures.blurred(back, 1, 1);
			back.dispose();
			backBlurs[c.ordinal()] = own(Textures.loose(soft));
			soft.dispose();
		}
		return backBlurs[c.ordinal()];
	}

	public Texture kingOf(Cosmetic c) {
		return kings[c.ordinal()].get();
	}

	public Texture queenOf(Cosmetic c) {
		return queens[c.ordinal()].get();
	}

	public Texture feltOf(Cosmetic c) {
		return felts[c.ordinal()].get();
	}

	public Texture championBadge(Chapter c) {
		return championBadges[c.ordinal()];
	}

	public Texture featBadge(Badge b) {
		return featBadges[b.ordinal()];
	}

	public Texture emblem(Suit s) {
		return emblems[s.ordinal()];
	}

	public TextureRegion back() {
		return back;
	}

	public TextureRegion blurredFace(Card c) {
		return faces.blurredFace(c);
	}

	public TextureRegion blurredBack() {
		return backBlur;
	}

	public static float blurMarginX() {
		return Blur.PAD_SHARE / (1 + 2 * Blur.PAD_SHARE);
	}

	public static float blurMarginY() {
		return Blur.PAD_SHARE / (CARD_H / (float) CARD_W + 2 * Blur.PAD_SHARE);
	}

	public void prepareBoard(int chapterIndex) {
		boards[chapterIndex].prepare();
	}

	public Texture board(int chapterIndex) {
		return boards[chapterIndex].get();
	}

	private NinePatch halfSize(String name, int border) {
		NinePatch p = ninePatch(name, border);
		p.scale(0.5f, 0.5f);
		return p;
	}

	private NinePatch ninePatch(String name) {
		return ninePatch(name, PANEL_BORDER);
	}

	private NinePatch ninePatch(String name, int border) {
		Texture t = Textures.linear(own(new Texture(Gdx.files.internal("images/" + name + ".png"))));
		return new NinePatch(t, border, border, border, border);
	}

	private BitmapFont bitmapFont(String name) {
		Texture t = mipmapped("fonts/" + name + ".png");
		BitmapFont f = own(new BitmapFont(Gdx.files.internal("fonts/" + name + ".fnt"), new TextureRegion(t), false));
		f.setUseIntegerPositions(false);
		return f;
	}

	public TextureRegion digit(int n) {
		return digits[n];
	}

	private <T extends Disposable> T own(T d) {
		owned.add(d);
		return d;
	}

	Texture mipmapped(String path) {
		return own(Textures.loose(path));
	}

	private Texture tiled(String path) {
		Texture t = mipmapped(path);
		t.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
		return t;
	}

	@Override
	public void dispose() {
		for (Disposable d : owned) {
			d.dispose();
		}
		owned.clear();
		for (OnDemand picture : big) {
			picture.letGo();
		}
		for (Cosmetic c : Cosmetic.values()) {
			backs[c.ordinal()].letGo();
			kings[c.ordinal()].letGo();
			queens[c.ordinal()].letGo();
		}
		faces.dispose();
	}
}
