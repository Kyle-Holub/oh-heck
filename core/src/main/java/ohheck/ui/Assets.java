package ohheck.ui;

import java.nio.ByteOrder;
import java.nio.IntBuffer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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
 * Every texture, font and nine-patch the game draws. Only the dressed deck's faces are held in memory (each deck's
 * sheet is large), so dressing another deck lets the last one go. Big pictures that only some screens show, and the looks
 * a player may never put on, load when they are first drawn (OnDemand).
 */
public final class Assets implements Disposable {

	public static final int CARD_W = 73, CARD_H = 98, BOARDS = Chapter.values().length;

	public static final float UI_BASE = 16f / 42f, SERIF_BASE = 16f / 52f;

	public Texture table;
	public final OnDemand campaignMap = new OnDemand("images/map.jpg"), gauntletMap = new OnDemand("images/map_gauntlet.jpg"),
			openHandBoard = new OnDemand("images/open_hand_board.jpg"), badgeCase = new OnDemand("images/badge_case.jpg"),
			badgeGlass = new OnDemand("images/badge_glass.png");
	public final Texture pencilCircle;
	public final Texture cardSlot, badge, padlock, lockedCard;
	public final Texture stopwatch, stopwatchSeconds, stopwatchMinutes, stopwatchIcon;
	public final Texture momentumCoin, momentumSlot;
	public final Texture tavernWall, tavernFloor, tavernCeiling, tavernRug, tavernPaintingA, tavernPaintingB, tavernDoor,
			tavernShelf;
	public final Texture bell, slate, chalkCrown, chalkTankard, pin, nail, clip, tray, envelopeBack, envelopePocket, envelopeFlap, waxSeal,
			waxSealBlack, waxSealGold;
	public final Texture stoneWall, stoneFloor, medallion, medallionLocked, lampShade, sealLocked, giltRing;
	public final Texture campaignFace, plaque, plaqueLocked, plaqueDuel, plaqueDuelLocked, stepTable, stepShots, stepDuel, pipOn;
	public final Texture menuContinue, menuCampaign, menuCustom;
	public final Texture hallPlanks, hallBrick, buntingFlag, pennant, pennantTrim, brassKnob, duelCrown, duelCrownLocked;
	private final Texture[] emblems = new Texture[Suit.values().length];
	private final Texture[] championBadges = new Texture[Chapter.values().length], featBadges = new Texture[Badge.values().length];
	private final OnDemand[] boards = new OnDemand[BOARDS], backs = new OnDemand[Cosmetic.values().length], kings = new OnDemand[Cosmetic.values().length];
	private final Texture[] tables = new Texture[Cosmetic.values().length], backBlurs = new Texture[Cosmetic.values().length];
	private Texture faceSheet, faceSheetBlur;
	private Cosmetic dressedFaces;
	public final Texture shadow;
	public final Texture glow;
	public final NinePatch panel, panelTurn, panelWait, button, buttonAlt, buttonOff, plate, highlight;
	public final NinePatch[] notes = new NinePatch[BOARDS];
	public final Texture titleText;
	public final Texture bidTricksText, setText, trickWonText, makeBidText, gameOverText;
	public final Texture bidOpen, bidTaken, bidOver;
	public final Texture[] levelBadge = new Texture[Difficulty.values().length];
	public final Texture dealerIcon, dealerBack, trickIcon, overIcon, zeroIcon, waitingIcon;
	public final Texture bidDigits;
	private final TextureRegion[] digits = new TextureRegion[11];
	public final Texture white, fadeDown;
	public final Texture stroke;
	public final BitmapFont font;
	public final BitmapFont serif;

	private final TextureRegion[][] faces = new TextureRegion[4][13];
	private final TextureRegion back, backBlur;
	private final TextureRegion[][] blurred = new TextureRegion[4][13];

	private final Array<Disposable> owned = new Array<Disposable>();

	private <T extends Disposable> T own(T d) {
		owned.add(d);
		return d;
	}

	public final class OnDemand {

		private final String path;
		private Texture texture;

		private OnDemand(String path) {
			this.path = path;
		}

		public Texture get() {
			if (texture == null) {
				texture = mipmapped(path);
			}
			return texture;
		}
	}

	public Assets() {
		for (int i = 0; i < BOARDS; i++) {
			boards[i] = new OnDemand("images/board_ch" + (i + 1) + ".jpg");
		}
		for (Cosmetic c : Cosmetic.values()) {
			backs[c.ordinal()] = new OnDemand("images/" + c.back + ".png");
			kings[c.ordinal()] = new OnDemand("images/" + c.faces + "_king.png");
		}
		table = feltOf(Cosmetic.CLASSIC);
		badge = mipmapped("images/badge.png");
		for (Chapter c : Chapter.values()) {
			championBadges[c.ordinal()] = mipmapped("images/badge_ch" + c.number() + ".png");
		}
		for (Badge b : Badge.values()) {
			featBadges[b.ordinal()] = mipmapped("images/badge_" + Keys.of(b) + ".png");
		}
		padlock = mipmapped("images/padlock.png");
		stopwatch = mipmapped("images/stopwatch.png");
		stopwatchSeconds = mipmapped("images/stopwatch_seconds.png");
		stopwatchMinutes = mipmapped("images/stopwatch_minutes.png");
		stopwatchIcon = mipmapped("images/stopwatch_icon.png");
		lockedCard = mipmapped("images/locked_card.png");
		momentumCoin = mipmapped("images/momentum_coin.png");
		momentumSlot = mipmapped("images/momentum_slot.png");
		campaignFace = mipmapped("images/campaign_face.png");
		plaque = mipmapped("images/plaque.png");
		stoneWall = tiled("images/stone_wall.png");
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
		stoneFloor = tiled("images/stone_floor.png");
		bell = mipmapped("images/bell.png");
		slate = mipmapped("images/slate.png");
		chalkCrown = mipmapped("images/chalk_crown.png");
		chalkTankard = mipmapped("images/chalk_tankard.png");
		tavernWall = tiled("images/tavern_wall.png");
		tavernFloor = tiled("images/tavern_floor.png");
		tavernCeiling = tiled("images/tavern_ceiling.png");
		tavernRug = tiled("images/tavern_rug.png");
		tavernPaintingA = mipmapped("images/tavern_painting_a.png");
		tavernPaintingB = mipmapped("images/tavern_painting_b.png");
		tavernDoor = mipmapped("images/tavern_door.png");
		tavernShelf = mipmapped("images/tavern_shelf.png");
		medallion = mipmapped("images/medallion.png");
		medallionLocked = mipmapped("images/medallion_locked.png");
		lampShade = mipmapped("images/lamp_shade.png");
		sealLocked = mipmapped("images/seal_locked.png");
		giltRing = mipmapped("images/gilt_ring.png");
		plaqueLocked = mipmapped("images/plaque_locked.png");
		plaqueDuel = mipmapped("images/plaque_duel.png");
		plaqueDuelLocked = mipmapped("images/plaque_duel_locked.png");
		stepTable = mipmapped("images/step_table.png");
		stepShots = mipmapped("images/step_shots.png");
		stepDuel = mipmapped("images/step_duel.png");
		pipOn = mipmapped("images/pip_on.png");
		menuContinue = mipmapped("images/menu_continue.png");
		hallPlanks = tiled("images/hall_planks.png");
		hallBrick = tiled("images/hall_brick.png");
		buntingFlag = mipmapped("images/bunting_flag.png");
		pennant = mipmapped("images/pennant.png");
		pennantTrim = mipmapped("images/pennant_trim.png");
		brassKnob = mipmapped("images/brass_knob.png");
		duelCrown = mipmapped("images/duel_crown.png");
		duelCrownLocked = mipmapped("images/duel_crown_locked.png");
		menuCampaign = mipmapped("images/menu_campaign.png");
		menuCustom = mipmapped("images/menu_custom.png");
		for (Suit s : Suit.values()) {
			emblems[s.ordinal()] = mipmapped("images/emblem_" + Keys.of(s) + ".png");
		}
		cardSlot = mipmapped("images/card_slot.png");
		pencilCircle = mipmapped("images/pencil_circle.png");
		shadow = linear(own(new Texture(Gdx.files.internal("images/shadow.png"))));
		glow = mipmapped("images/glow.png");
		panel = ninePatch("panel");
		plate = halfSize("plate", PLATE_BORDER);
		for (int i = 0; i < BOARDS; i++) {
			notes[i] = halfSize("note_ch" + (i + 1), NOTE_BORDER);
		}
		panelTurn = ninePatch("panel_turn");
		panelWait = ninePatch("panel_wait");
		button = ninePatch("button");
		buttonAlt = ninePatch("button_alt");
		buttonOff = ninePatch("button_off");
		highlight = ninePatch("highlight", HIGHLIGHT_BORDER);
		titleText = mipmapped("images/titleText.png");
		bidTricksText = mipmapped("images/bidTricks.png");
		setText = mipmapped("images/setText.png");
		trickWonText = mipmapped("images/trickWonText.png");
		makeBidText = mipmapped("images/makeBidText.png");
		gameOverText = mipmapped("images/gameOver.png");
		dealerIcon = mipmapped("images/icon_dealer.png");
		dealerBack = mipmapped("images/icon_dealer_back.png");
		trickIcon = mipmapped("images/icon_trick.png");
		overIcon = mipmapped("images/icon_over.png");
		zeroIcon = mipmapped("images/icon_zero.png");
		waitingIcon = mipmapped("images/icon_waiting.png");
		bidDigits = mipmapped("images/bid_digits.png");
		cutDigits();
		bidOpen = mipmapped("images/bid_open.png");
		bidTaken = mipmapped("images/bid_taken.png");
		bidOver = mipmapped("images/bid_over.png");
		for (Difficulty d : Difficulty.values()) {
			levelBadge[d.ordinal()] = mipmapped("images/level_" + d.key() + ".png");
		}
		for (int suit = 0; suit < 4; suit++) {
			for (int rank = 0; rank < 13; rank++) {
				faces[suit][rank] = new TextureRegion();
				blurred[suit][rank] = new TextureRegion();
			}
		}
		dressFaces(Cosmetic.CLASSIC);
		back = new TextureRegion(backOf(Cosmetic.CLASSIC));
		backBlur = new TextureRegion(blurredBackOf(Cosmetic.CLASSIC));
		white = own(whitePixel());
		fadeDown = own(linear(fadeDownTexture()));
		stroke = own(strokeTexture(32, 160));
		font = bitmapFont("ui");
		serif = bitmapFont("serif");
	}
	private void cutDigits() {
		for (int i = 0; i < digits.length; i++) {
			digits[i] = new TextureRegion(bidDigits, i * DIGIT_W, 0, DIGIT_W, DIGIT_H);
		}
	}

	private void dressFaces(Cosmetic c) {
		if (c == dressedFaces) {
			return;
		}
		disposeFaces();
		dressedFaces = c;
		Pixmap sheet = rgba("images/" + c.faces + ".png");
		faceSheet = loose(sheet);
		faceSheetBlur = blurred(sheet, 13, 4);
		int fw = sheet.getWidth() / 13, fh = sheet.getHeight() / 4;
		sheet.dispose();
		int bw = faceSheetBlur.getWidth() / 13, bh = faceSheetBlur.getHeight() / 4;
		for (int suit = 0; suit < 4; suit++) {
			for (int rank = 0; rank < 13; rank++) {
				faces[suit][rank].setTexture(faceSheet);
				faces[suit][rank].setRegion(rank * fw, suit * fh, fw, fh);
				blurred[suit][rank].setTexture(faceSheetBlur);
				blurred[suit][rank].setRegion(rank * bw, suit * bh, bw, bh);
			}
		}
	}

	private void disposeFaces() {
		if (faceSheet != null) {
			faceSheet.dispose();
			faceSheetBlur.dispose();
		}
	}

	private static Texture fadeDownTexture() {
		Pixmap p = new Pixmap(1, 64, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);
		for (int y = 0; y < 64; y++) {
			float a = 1 - y / 63f;
			p.setColor(1, 1, 1, a * a);
			p.drawPixel(0, y);
		}
		Texture t = new Texture(p);
		p.dispose();
		return t;
	}

	private static Texture whitePixel() {
		Pixmap p = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
		p.setColor(Color.WHITE);
		p.fill();
		Texture t = new Texture(p);
		p.dispose();
		return t;
	}

	private static Texture strokeTexture(int w, int h) {
		Pixmap p = new Pixmap(w, h, Pixmap.Format.RGBA8888);
		p.setBlending(Pixmap.Blending.None);
		float r = w / 2f - 2f;
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				float px = x + 0.5f - w / 2f, py = y + 0.5f;
				float cy = Math.max(r + 2f, Math.min(h - r - 2f, py));
				float d = (float) Math.sqrt(px * px + (py - cy) * (py - cy));
				float a = Math.max(0f, Math.min(1f, r - d + 0.5f));
				p.drawPixel(x, y, Color.rgba8888(1f, 1f, 1f, a));
			}
		}
		Texture t = new Texture(p, true);
		t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		p.dispose();
		return t;
	}

	public TextureRegion face(Card c) {
		return faces[c.suit().ordinal()][c.rank().ordinal()];
	}

	public void dress(Settings s) {
		dress(s.cardBack(), s.cardFaces(), s.felt());
	}

	public void dress(Cosmetic look) {
		dress(look, look, look);
	}

	private void dress(Cosmetic cardBack, Cosmetic cardFaces, Cosmetic felt) {
		dressFaces(cardFaces);
		table = feltOf(felt);
		Color.rgb888ToColor(Palette.SPARKLE, felt.sparkle);
		back.setRegion(backOf(cardBack));
		backBlur.setRegion(blurredBackOf(cardBack));
	}

	public Texture backOf(Cosmetic c) {
		return backs[c.ordinal()].get();
	}

	private Texture blurredBackOf(Cosmetic c) {
		if (backBlurs[c.ordinal()] == null) {
			Pixmap back = rgba("images/" + c.back + ".png");
			backBlurs[c.ordinal()] = own(blurred(back, 1, 1));
			back.dispose();
		}
		return backBlurs[c.ordinal()];
	}

	public Texture kingOf(Cosmetic c) {
		return kings[c.ordinal()].get();
	}

	public Texture feltOf(Cosmetic c) {
		if (tables[c.ordinal()] == null) {
			tables[c.ordinal()] = linear(own(new Texture(Gdx.files.internal("images/" + c.felt + ".jpg"))));
		}
		return tables[c.ordinal()];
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
		return blurred[c.suit().ordinal()][c.rank().ordinal()];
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
		Texture t = own(new Texture(Gdx.files.internal("images/" + name + ".png")));
		t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		return new NinePatch(t, border, border, border, border);
	}

	private BitmapFont bitmapFont(String name) {
		Texture t = mipmapped("fonts/" + name + ".png");
		BitmapFont f = own(new BitmapFont(Gdx.files.internal("fonts/" + name + ".fnt"), new TextureRegion(t), false));
		f.setUseIntegerPositions(false);
		return f;
	}

	private static final int PANEL_BORDER = 16, NOTE_BORDER = 32, PLATE_BORDER = 24, HIGHLIGHT_BORDER = 24;

	public static final int DIGIT_W = 64, DIGIT_H = 88, PLAIN_ZERO = 10;

	public TextureRegion digit(int n) {
		return digits[n];
	}

	private Texture mipmapped(String path) {
		return own(loose(path));
	}

	private static Texture loose(String path) {
		return smooth(new Texture(Gdx.files.internal(path), true));
	}

	private static Texture loose(Pixmap p) {
		return smooth(new Texture(p, true));
	}

	private static Texture smooth(Texture t) {
		t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
		return t;
	}

	private static Pixmap rgba(String path) {
		Pixmap p = new Pixmap(Gdx.files.internal(path));
		if (p.getFormat() == Pixmap.Format.RGBA8888) {
			return p;
		}
		Pixmap converted = new Pixmap(p.getWidth(), p.getHeight(), Pixmap.Format.RGBA8888);
		converted.setBlending(Pixmap.Blending.None);
		converted.drawPixmap(p, 0, 0);
		p.dispose();
		return converted;
	}

	private static Texture blurred(Pixmap art, int cols, int rows) {
		IntBuffer pixels = art.getPixels().duplicate().order(ByteOrder.BIG_ENDIAN).asIntBuffer();
		int[] soft = Blur.sheet(pixels, art.getWidth(), art.getHeight(), cols, rows);
		int cardW = art.getWidth() / cols, cardH = art.getHeight() / rows;
		Pixmap out = new Pixmap(Blur.cellWidth(cardW) * cols, Blur.cellHeight(cardW, cardH) * rows, Pixmap.Format.RGBA8888);
		out.getPixels().duplicate().order(ByteOrder.BIG_ENDIAN).asIntBuffer().put(soft);
		Texture t = loose(out);
		out.dispose();
		return t;
	}

	private Texture tiled(String path) {
		Texture t = mipmapped(path);
		t.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
		return t;
	}

	private static Texture linear(Texture t) {
		t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
		return t;
	}

	@Override
	public void dispose() {
		for (Disposable d : owned) {
			d.dispose();
		}
		owned.clear();
		disposeFaces();
	}
}
