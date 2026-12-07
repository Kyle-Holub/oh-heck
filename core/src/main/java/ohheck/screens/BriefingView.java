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
 * each ringing the door it is about, tapped through, the last tap closing it; a stage's as a row of cards over one box
 * of text with Play beside it; the trick shot picker as a row of cards, one per shot, tapped to play it; chapter info
 * as two panels, the chapter's ways down one and its players with their quirks down the other, closed by a tap. Text
 * that would overflow its card, box or panel is set smaller to fit.
 */
final class BriefingView {

	private static final Tween LAYING = Tween.over(0.35f, Ease.OUT);
	private static final float STAGE_CAPTION_H = 136, BIG_W = 170, BIG_H = BIG_W * 98 / 73, SMALL_W = 120, SMALL_H = SMALL_W * 98 / 73,
			BIG_ICON = 84, ICON = 64, PANEL_GAP = 34, GLOW_W = 1.9f, GLOW_H = 1.6f, GILT = 1.3f, FIT_PAD = 12, STAGE_TEXT = 1.1f, STAGE_TEXT_LEAST = 0.75f, STAGE_TEXT_ROOM = 30;
	private static final int CHAMPION = 4;
	private static final float LABEL_INSET = 12, INFO_TOP = 50, INFO_PAD = 18, INFO_BULLET = 30, INFO_GAP = 10, INFO_TEXT = 1f,
			INFO_TEXT_LEAST = 0.6f;
	private static final String RULES = "The house", PLAYERS = "The players";
	private static final Color GLOW = new Color(1f, 0.78f, 0.4f, 0.3f);

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final CardArt art;
	private final Rectangle goButton = new Rectangle();
	private final Rectangle[] shotCards = { new Rectangle(), new Rectangle(), new Rectangle(), new Rectangle() };
	private final StringBuilder stageText = new StringBuilder();
	private final StageHall hall;
	private final TipPanel tips;
	private Briefing briefing;
	private Runnable afterBriefing;
	private IntConsumer picked;
	private int page;
	private float briefedFor, stageSize, infoSize, w, h;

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
		stageText.setLength(0);
		stageSize = 0;
		infoSize = 0;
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
		if (briefing.isInfo()) {
			briefing = null;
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
		if (backTapped) {
			back();
		} else if (page < briefing.pages().size() - 1) {
			page++;
			briefedFor = LAYING.end() / 2;
		} else {
			go();
		}
	}

	void draw(float width, float height) {
		w = width;
		h = height;
		float a = LAYING.progress(briefedFor);
		if (!briefing.picks() && !briefing.isStage() && !briefing.isInfo()) {
			drawTip(briefing.pages().get(page));
			return;
		}
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		paint.rect(0, 0, w, h, Palette.BACKDROP);
		if (briefing.picks()) {
			drawPicker(a);
		} else if (briefing.isInfo()) {
			drawInfo(a);
		} else {
			drawStage(a);
		}
	}

	private void drawTip(Briefing.Page p) {
		Rectangle about = switch (p.picture()) {
		case WIN -> hall.arch(StageHall.TABLE);
		case SHOTS -> hall.arch(StageHall.SHOTS);
		case TWIST -> hall.arch(StageHall.FINAL);
		default -> null;
		};
		tips.draw(p.line(), about, true, w, h);
	}

	private void drawInfo(float a) {
		Chapter c = briefing.chapter();
		float top = h - MenuChrome.HEADER_H, rise = (1 - a) * 30, colTop = top - INFO_TOP - rise, colW = (w - 3 * PANEL_GAP) / 2;
		float x0 = PANEL_GAP, x1 = 2 * PANEL_GAP + colW, panelH = colTop - 14;
		paint.centred(paint.serif(1.6f, Palette.GOLD, a), Briefing.tavern(c), w / 2, top - 22 + rise);
		if (infoSize == 0) {
			infoSize = INFO_TEXT;
			while (infoSize > INFO_TEXT_LEAST && Math.max(rulesHeight(colW), playersHeight(colW)) > panelH - 2 * INFO_PAD) {
				infoSize -= 0.05f;
			}
		}
		paint.fade(a);
		infoPanel(x0, colW, panelH);
		infoPanel(x1, colW, panelH);
		paint.fade(1f);
		float y = colTop - INFO_PAD;
		y = infoHeading(RULES, x0, y, colW, a);
		for (Briefing.Page p : briefing.pages()) {
			batch.setColor(1, 1, 1, a);
			float e = INFO_BULLET * 0.5f;
			batch.draw(assets.emblem(c.emblem), x0 + INFO_PAD + (INFO_BULLET - e) / 2, y - e - 2, e, e);
			batch.setColor(Color.WHITE);
			y = infoItem(p.heading(), p.line(), x0, y, colW, a);
		}
		y = infoHeading(PLAYERS, x1, colTop - INFO_PAD, colW, a);
		for (int i = 1; i <= CHAMPION; i++) {
			Player pl = player(c, i);
			batch.setColor(1, 1, 1, a);
			icon(assets.levelBadge[pl.level.ordinal()], x1 + INFO_PAD + INFO_BULLET / 2, y - INFO_BULLET / 2 + 4,
					i == CHAMPION ? INFO_BULLET / GILT : INFO_BULLET, i == CHAMPION);
			batch.setColor(Color.WHITE);
			y = infoItem(pl.name, pl.trait, x1, y, colW, a);
		}
	}

	private void infoPanel(float x, float colW, float panelH) {
		paint.rect(x + 4, 18, colW - 8, panelH - 8, Palette.BG);
		paint.frame(assets.panel, x, 14, colW, panelH);
	}

	private float infoHeading(String heading, float x, float y, float colW, float a) {
		paint.centred(paint.serif(1.2f * infoSize, Palette.GOLD, a), heading, x + colW / 2, y);
		return y - 34 * infoSize - INFO_GAP;
	}

	private float infoItem(String heading, String line, float x, float y, float colW, float a) {
		float tx = x + INFO_PAD + INFO_BULLET + 8, tw = colW - 2 * INFO_PAD - INFO_BULLET - 8;
		paint.ui(infoSize, Palette.GOLD_LIGHT, a).draw(batch, heading, tx, y, tw, Align.left, true);
		float lh = paint.ui(infoSize).getLineHeight();
		float drawn = paint.ui(0.9f * infoSize, Palette.CREAM, a).draw(batch, line, tx, y - lh, tw, Align.left, true).height;
		return y - lh - drawn - INFO_GAP - 6;
	}

	private float rulesHeight(float colW) {
		float sum = 34 * infoSize + INFO_GAP;
		for (Briefing.Page p : briefing.pages()) {
			sum += itemHeight(p.line(), colW);
		}
		return sum;
	}

	private float playersHeight(float colW) {
		float sum = 34 * infoSize + INFO_GAP;
		for (int i = 1; i <= CHAMPION; i++) {
			sum += itemHeight(player(briefing.chapter(), i).trait, colW);
		}
		return sum;
	}

	private float itemHeight(String line, float colW) {
		float tw = colW - 2 * INFO_PAD - INFO_BULLET - 8;
		paint.glyphs.setText(paint.ui(0.9f * infoSize), line, 0, line.length(), Palette.CREAM, tw, Align.left, true, null);
		return paint.ui(infoSize).getLineHeight() + paint.glyphs.height + INFO_GAP + 6;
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

	private static Player player(Chapter c, int i) {
		return i == CHAMPION ? c.champion() : c.rivals.at(i);
	}

	private void glow(float x, float y, float cw, float ch) {
		float gw = cw * GLOW_W, gh = ch * GLOW_H, pulse = 0.8f + 0.2f * MathUtils.sin(briefedFor * 2f);
		paint.glow(x + cw / 2 - gw / 2, y + ch / 2 - gh / 2, gw, gh, GLOW, GLOW.a * pulse);
	}
}
