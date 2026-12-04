package ohheck.screens;

import java.util.List;
import java.util.function.IntConsumer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.anim.Ease;
import ohheck.anim.Tween;
import ohheck.campaign.Briefing;
import ohheck.campaign.Chapter;
import ohheck.players.Player;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;
import ohheck.ui.TipPanel;

/*
 * A briefing of what is about to happen, over the campaign: a chapter's as tips over the hall, as in the practice round,
 * each ringing the door it is about (the players' cards, laid over the hall, tapped for their quirks), tapped through,
 * the last tap closing it; a
 * stage's as a row of cards over one box of text with Play beside it; the trick shot picker as a row of cards, one per
 * shot, tapped to play it. Text that would overflow its card or box is set smaller to fit.
 */
final class BriefingView {

	private static final Tween LAYING = Tween.over(0.35f, Ease.OUT);
	private static final float STAGE_CAPTION_H = 136, BIG_W = 170, BIG_H = BIG_W * 98 / 73, SMALL_W = 120, SMALL_H = SMALL_W * 98 / 73,
			BIG_ICON = 84, ICON = 64, PLAYER_GAP = 24, PANEL_INSET = 4, PANEL_GAP = 34, PLAYERS_Y = 0.59f, LIFT = 26, GLOW_W = 1.9f, GLOW_H = 1.6f, GILT = 1.3f, FIT_PAD = 12, STAGE_TEXT = 1.1f, STAGE_TEXT_LEAST = 0.75f, STAGE_TEXT_ROOM = 30;
	private static final int CHAMPION = 4;
	private static final float LABEL_INSET = 12;
	private static final Color GLOW = new Color(1f, 0.78f, 0.4f, 0.3f);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final CardArt art;
	private final Rectangle goButton = new Rectangle();
	private final Rectangle[] playerCards = { new Rectangle(), new Rectangle(), new Rectangle(), new Rectangle(), new Rectangle() };
	private final Rectangle[] shotCards = { new Rectangle(), new Rectangle(), new Rectangle(), new Rectangle() };
	private final Rectangle players = new Rectangle();
	private final StringBuilder stageText = new StringBuilder();
	private final StageHall hall;
	private final TipPanel tips;
	private String quirk = "";
	private Briefing briefing;
	private Runnable afterBriefing;
	private IntConsumer picked;
	private int page, rival;
	private float briefedFor, stageSize, w, h;

	BriefingView(Painter paint, CardArt art, StageHall hall) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.art = art;
		this.hall = hall;
		this.tips = new TipPanel(paint);
	}

	boolean showing() {
		return briefing != null;
	}

	String tag() {
		return briefing.tag();
	}

	void close() {
		briefing = null;
	}

	void update(float dt) {
		briefedFor += dt;
	}

	void pick(Briefing b, IntConsumer then) {
		show(b, null);
		picked = then;
	}

	void show(Briefing b, Runnable then) {
		briefing = b;
		afterBriefing = then;
		picked = null;
		briefedFor = 0;
		page = 0;
		rival = 0;
		stageText.setLength(0);
		stageSize = 0;
		for (Briefing.Page p : b.pages()) {
			stageText.append(stageText.length() > 0 ? " " : "").append(p.line());
		}
	}

	void go() {
		Runnable then = afterBriefing;
		briefing = null;
		then.run();
	}

	void back() {
		if (!briefing.isStage() && page > 0) {
			page--;
			rival = 0;
		} else {
			briefing = null;
		}
	}

	void tap(float x, float y, boolean backTapped) {
		if (briefing.picks()) {
			int shot = shotAt(x, y);
			if (backTapped) {
				briefing = null;
			} else if (shot >= 0) {
				briefing = null;
				picked.accept(shot);
			}
			return;
		}
		if (briefing.isStage()) {
			if (backTapped) {
				briefing = null;
			} else if (goButton.contains(x, y)) {
				go();
			}
			return;
		}
		int tapped = briefing.pages().get(page).picture() == Briefing.Picture.RIVALS ? rivalAt(x, y) : 0;
		if (backTapped) {
			back();
		} else if (tapped > 0) {
			rival = tapped == rival ? 0 : tapped;
			Player shown = player(briefing.chapter(), rival);
			quirk = rival == 0 ? "" : shown.name + ": " + shown.trait;
		} else if (page < briefing.pages().size() - 1) {
			page++;
			rival = 0;
			briefedFor = LAYING.end() / 2;
		} else {
			go();
		}
	}

	void draw(float width, float height) {
		w = width;
		h = height;
		float a = LAYING.progress(briefedFor);
		if (!briefing.picks() && !briefing.isStage()) {
			drawTip(briefing.pages().get(page));
			return;
		}
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		if (briefing.picks()) {
			drawPicker(a);
		} else {
			drawStage(a);
		}
	}

	private void drawTip(Briefing.Page p) {
		boolean rivals = p.picture() == Briefing.Picture.RIVALS;
		float cy = h * PLAYERS_Y, span = 4 * SMALL_W + 3 * PLAYER_GAP;
		players.set((w - span) / 2 - PLAYER_GAP, cy - SMALL_H / 2 - PLAYER_GAP, span + 2 * PLAYER_GAP, SMALL_H + LIFT + 2 * PLAYER_GAP);
		Rectangle about = switch (p.picture()) {
		case WIN -> hall.arch(StageHall.TABLE);
		case SHOTS -> hall.arch(StageHall.SHOTS);
		case TWIST -> hall.arch(StageHall.FINAL);
		case RIVALS -> players;
		default -> null;
		};
		tips.draw(rivals && rival > 0 ? quirk : p.line(), about, !rivals, w, h);
		if (rivals) {
			drawPlayers(cy);
		}
	}

	private void drawPlayers(float cy) {
		Chapter c = briefing.chapter();
		paint.rect(players.x + PANEL_INSET, players.y + PANEL_INSET, players.width - 2 * PANEL_INSET, players.height - 2 * PANEL_INSET, Palette.BG);
		paint.frame(assets.panel, players.x, players.y, players.width, players.height);
		for (int i = 1; i < playerCards.length; i++) {
			float rx = w / 2 + (i - 2.5f) * (SMALL_W + PLAYER_GAP), ry = cy + (i == rival ? LIFT : 0);
			playerCards[i].set(rx - SMALL_W / 2, ry - SMALL_H / 2, SMALL_W, SMALL_H);
			paint.pressable(playerCards[i]);
			if (i == rival) {
				glow(rx - SMALL_W / 2, ry - SMALL_H / 2, SMALL_W, SMALL_H);
			}
			Player pl = player(c, i);
			smallCard(rx, ry, assets.levelBadge[pl.level.ordinal()], pl.name, 1, i == CHAMPION);
		}
	}

	private void drawPicker(float a) {
		List<Briefing.Page> pages = briefing.pages();
		float top = h - MenuChrome.HEADER_H, rise = (1 - a) * 30, cy = (top + 40) / 2 - rise;
		paint.centred(paint.serif(1.6f, Palette.GOLD, a), pages.get(0).heading(), w / 2, top - 22 + rise);
		float span = pages.size() * BIG_W + (pages.size() - 1) * PANEL_GAP;
		for (int i = 0; i < pages.size(); i++) {
			Briefing.Page p = pages.get(i);
			float cx = (w - span) / 2 + i * (BIG_W + PANEL_GAP) + BIG_W / 2;
			shotCards[i].set(cx - BIG_W / 2, cy - BIG_H / 2, BIG_W, BIG_H);
			paint.pressable(shotCards[i]);
			bigCard(cx, cy, p.picture() == Briefing.Picture.WIN ? assets.badge : assets.stepShots, p.figure(), a, false);
		}
		paint.centred(paint.ui(1.0f, Palette.CREAM, a), pages.get(0).line(), w / 2, cy - BIG_H / 2 - 24);
	}

	private int shotAt(float x, float y) {
		for (int i = 0; i < briefing.pages().size(); i++) {
			if (shotCards[i].contains(x, y)) {
				return i;
			}
		}
		return -1;
	}

	private void drawStage(float a) {
		List<Briefing.Page> pages = briefing.pages();
		float top = h - MenuChrome.HEADER_H, boxTop = 12 + STAGE_CAPTION_H, rise = (1 - a) * 30;
		paint.centred(paint.serif(1.6f, Palette.GOLD, a), pages.get(0).heading(), w / 2, top - 22 + rise);
		float cy = (boxTop + top - 50) / 2 - rise, span = pages.size() * SMALL_W + (pages.size() - 1) * PANEL_GAP;
		for (int i = 0; i < pages.size(); i++) {
			panel(pages.get(i), (w - span) / 2 + i * (SMALL_W + PANEL_GAP) + SMALL_W / 2, cy, a);
		}
		float bw = 180, boxW = w - 60 - bw - 16;
		paint.fade(a);
		paint.frame(assets.panel, 30, 12, boxW, STAGE_CAPTION_H);
		paint.fade(1f);
		paint.ui(stageTextSize(boxW - 44), Palette.CREAM, a).draw(batch, stageText, 52, 12 + STAGE_CAPTION_H - 18, boxW - 44, Align.left, true);
		paint.button(goButton, briefing.go(), w - 30 - bw / 2, 12 + (STAGE_CAPTION_H - 44) / 2, bw, 44, assets.button);
	}

	private void panel(Briefing.Page p, float cx, float cy, float a) {
		Texture icon = switch (p.picture()) {
		case WIN -> assets.badge;
		case SHOTS -> assets.stepShots;
		case CHAMPION -> championBadge();
		default -> null;
		};
		if (icon != null) {
			smallCard(cx, cy, icon, p.figure(), a, p.picture() == Briefing.Picture.CHAMPION);
			return;
		}
		float x = cx - SMALL_W / 2, y = cy - SMALL_H / 2;
		art.shadow(x, y, SMALL_W, SMALL_H, 4);
		batch.setColor(1, 1, 1, a);
		batch.draw(assets.campaignFace, x, y, SMALL_W, SMALL_H);
		batch.setColor(Color.WHITE);
		fit(true, 2.6f, Palette.GOLD_LIGHT, a, p.figure(), x, cy - 20, SMALL_W, 40);
		String heading = p.heading().toUpperCase();
		BitmapFont f = paint.ui(0.85f, Palette.GOLD, a);
		paint.glyphs.setText(f, heading);
		if (paint.glyphs.width > SMALL_W - FIT_PAD) {
			paint.ui(0.7f, Palette.GOLD, a).draw(batch, heading, x + FIT_PAD / 2, y + 52, SMALL_W - FIT_PAD, Align.center, true);
		} else {
			paint.textIn(f, heading, x, y + 14, SMALL_W, 20);
		}
	}

	private void fit(boolean serif, float size, Color c, float a, String s, float x, float y, float bw, float bh) {
		float room = bw - FIT_PAD;
		BitmapFont f = serif ? paint.serif(size, c, a) : paint.ui(size, c, a);
		paint.glyphs.setText(f, s);
		if (paint.glyphs.width > room) {
			float smaller = size * room / paint.glyphs.width;
			f = serif ? paint.serif(smaller, c, a) : paint.ui(smaller, c, a);
		}
		paint.textIn(f, s, x, y, bw, bh);
	}

	private float stageTextSize(float width) {
		if (stageSize == 0) {
			stageSize = STAGE_TEXT;
			while (stageSize > STAGE_TEXT_LEAST) {
				paint.glyphs.setText(paint.ui(stageSize), stageText, 0, stageText.length(), Palette.CREAM, width, Align.left, true, null);
				if (paint.glyphs.height <= STAGE_CAPTION_H - STAGE_TEXT_ROOM) {
					break;
				}
				stageSize -= 0.05f;
			}
		}
		return stageSize;
	}

	private Texture championBadge() {
		return assets.levelBadge[briefing.chapter().champion().level.ordinal()];
	}

	private void icon(Texture icon, float cx, float cy, float size, boolean gilt) {
		batch.draw(icon, cx - size / 2, cy - size / 2, size, size);
		if (gilt) {
			float ring = size * GILT;
			batch.draw(assets.giltRing, cx - ring / 2, cy - ring / 2, ring, ring);
		}
	}

	private void bigCard(float cx, float cy, Texture icon, String label, float a, boolean gilt) {
		float x = cx - BIG_W / 2, y = cy - BIG_H / 2;
		glow(x, y, BIG_W, BIG_H);
		art.shadow(x, y, BIG_W, BIG_H, 8);
		batch.setColor(1, 1, 1, a);
		batch.draw(assets.campaignFace, x, y, BIG_W, BIG_H);
		if (icon != null) {
			icon(icon, cx, cy + 6, gilt ? BIG_ICON / GILT : BIG_ICON, gilt);
		}
		batch.setColor(Color.WHITE);
		fit(true, 1.3f, Palette.GOLD_LIGHT, a, label, x + LABEL_INSET, y + 22, BIG_W - 2 * LABEL_INSET, 28);
	}

	private void smallCard(float cx, float cy, Texture icon, String label, float a, boolean gilt) {
		float x = cx - SMALL_W / 2, y = cy - SMALL_H / 2;
		art.shadow(x, y, SMALL_W, SMALL_H, 4);
		batch.setColor(1, 1, 1, a);
		batch.draw(assets.campaignFace, x, y, SMALL_W, SMALL_H);
		icon(icon, cx, cy + 8, gilt ? ICON / GILT : ICON, gilt);
		batch.setColor(Color.WHITE);
		fit(true, 1.1f, Palette.GOLD_LIGHT, a, label, x, y + 16, SMALL_W, 24);
	}

	private int rivalAt(float x, float y) {
		for (int i = 1; i < playerCards.length; i++) {
			if (playerCards[i].contains(x, y)) {
				return i;
			}
		}
		return 0;
	}

	private static Player player(Chapter c, int i) {
		return i == CHAMPION ? c.champion() : c.rivals.at(i);
	}

	private void glow(float x, float y, float cw, float ch) {
		float gw = cw * GLOW_W, gh = ch * GLOW_H, pulse = 0.8f + 0.2f * MathUtils.sin(briefedFor * 2f);
		paint.glow(x + cw / 2 - gw / 2, y + ch / 2 - gh / 2, gw, gh, GLOW, GLOW.a * pulse);
	}
}
