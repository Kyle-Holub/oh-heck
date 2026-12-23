package ohheck.screens;

import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.campaign.Briefing;
import ohheck.ui.Assets;
import ohheck.ui.CardArt;
import ohheck.ui.MenuChrome;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A stage's briefing: a row of cards over one box of text with Play beside it. Text that would overflow its card or box
 * is set smaller to fit.
 */
final class StageBriefing {

	private static final float SMALL_W = 120, SMALL_H = SMALL_W * 98 / 73, CARD_LIFT = 4, PANEL_GAP = 34, ICON = 64, GILT = 1.3f;
	private static final float CARDS_RISE = 30, HEADING_DROP = 22, HEADING_ROOM = 50;
	private static final float EDGE = 30, BOX_RISE = 12, STAGE_CAPTION_H = 136, BOX_GAP = 16, BUTTON_W = 180, BUTTON_H = 44;
	private static final float TEXT_INSET = 22, TEXT_DROP = 18, STAGE_TEXT = 1.1f, STAGE_TEXT_LEAST = 0.75f, STAGE_TEXT_STEP = 0.05f,
			STAGE_TEXT_ROOM = 30;
	private static final float FIT_PAD = 12, FIGURE_TEXT = 2.6f, NOTE_TEXT = 0.85f, NOTE_TEXT_WRAPPED = 0.7f;

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final CardArt art;
	private final Rectangle goButton = new Rectangle();
	private final StringBuilder stageText = new StringBuilder();
	private Briefing briefing;
	private float laid, stageSize;

	StageBriefing(Painter paint, CardArt art) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
		this.art = art;
	}

	void show(Briefing b) {
		briefing = b;
		stageText.setLength(0);
		stageSize = 0;
		for (Briefing.Page p : b.pages()) {
			stageText.append(stageText.length() > 0 ? " " : "").append(p.line());
		}
	}

	boolean goAt(float x, float y) {
		return goButton.contains(x, y);
	}

	void draw(float laid, float w, float h) {
		this.laid = laid;
		List<Briefing.Page> pages = briefing.pages();
		float top = h - MenuChrome.HEADER_H, boxTop = BOX_RISE + STAGE_CAPTION_H, rise = (1 - laid) * CARDS_RISE;
		paint.centred(paint.serif(1.6f, Palette.GOLD, laid), pages.get(0).heading(), w / 2, top - HEADING_DROP + rise);
		float cy = (boxTop + top - HEADING_ROOM) / 2 - rise, span = pages.size() * SMALL_W + (pages.size() - 1) * PANEL_GAP;
		for (int i = 0; i < pages.size(); i++) {
			panel(pages.get(i), (w - span) / 2 + i * (SMALL_W + PANEL_GAP) + SMALL_W / 2, cy);
		}
		float boxW = w - 2 * EDGE - BUTTON_W - BOX_GAP;
		paint.fade(laid);
		paint.frame(assets.panel, EDGE, BOX_RISE, boxW, STAGE_CAPTION_H);
		paint.fade(1f);
		paint.ui(stageTextSize(boxW - 2 * TEXT_INSET), Palette.CREAM, laid).draw(batch, stageText, EDGE + TEXT_INSET, BOX_RISE + STAGE_CAPTION_H - TEXT_DROP,
				boxW - 2 * TEXT_INSET, Align.left, true);
		paint.button(Painter.centred(goButton, w - EDGE - BUTTON_W / 2, BOX_RISE + (STAGE_CAPTION_H - BUTTON_H) / 2, BUTTON_W, BUTTON_H),
				briefing.go(), assets.button);
	}

	private void panel(Briefing.Page p, float cx, float cy) {
		Texture icon = iconOf(p.picture());
		if (icon != null) {
			iconCard(cx, cy, icon, p.figure(), p.picture() == Briefing.Picture.CHAMPION || p.picture() == Briefing.Picture.CHALLENGE);
		} else {
			figureCard(cx, cy, p);
		}
	}

	private Texture iconOf(Briefing.Picture picture) {
		return switch (picture) {
		case WIN -> assets.badge;
		case SHOTS -> assets.stepShots;
		case CHAMPION -> championBadge();
		case CHALLENGE -> assets.emblem(briefing.chapter().emblem);
		default -> null;
		};
	}

	private void figureCard(float cx, float cy, Briefing.Page p) {
		float x = cx - SMALL_W / 2, y = cy - SMALL_H / 2;
		layCard(cx, cy);
		batch.setColor(Color.WHITE);
		fit(FIGURE_TEXT, p.figure(), paint.box(x, cy - 20, SMALL_W, 40));
		String heading = p.heading().toUpperCase(Locale.US);
		BitmapFont f = paint.ui(NOTE_TEXT, Palette.GOLD, laid);
		paint.glyphs.setText(f, heading);
		if (paint.glyphs.width > SMALL_W - FIT_PAD) {
			paint.ui(NOTE_TEXT_WRAPPED, Palette.GOLD, laid).draw(batch, heading, x + FIT_PAD / 2, y + 52, SMALL_W - FIT_PAD, Align.center, true);
		} else {
			paint.textIn(f, heading, paint.box(x, y + 14, SMALL_W, 20));
		}
	}

	private void layCard(float cx, float cy) {
		float x = cx - SMALL_W / 2, y = cy - SMALL_H / 2;
		art.sized(SMALL_W, SMALL_H).shadow(x, y, CARD_LIFT);
		batch.setColor(1, 1, 1, laid);
		batch.draw(assets.campaignFace, x, y, SMALL_W, SMALL_H);
	}

	private void fit(float size, String s, Rectangle box) {
		float room = box.width - FIT_PAD;
		BitmapFont f = paint.serif(size, Palette.GOLD_LIGHT, laid);
		paint.glyphs.setText(f, s);
		if (paint.glyphs.width > room) {
			f = paint.serif(size * room / paint.glyphs.width, Palette.GOLD_LIGHT, laid);
		}
		paint.textIn(f, s, box);
	}

	private float stageTextSize(float width) {
		if (stageSize == 0) {
			stageSize = STAGE_TEXT;
			while (stageSize > STAGE_TEXT_LEAST) {
				paint.glyphs.setText(paint.ui(stageSize), stageText, 0, stageText.length(), Palette.CREAM, width, Align.left, true, null);
				if (paint.glyphs.height <= STAGE_CAPTION_H - STAGE_TEXT_ROOM) {
					break;
				}
				stageSize -= STAGE_TEXT_STEP;
			}
		}
		return stageSize;
	}

	private Texture championBadge() {
		return assets.levelBadge[briefing.chapter().champion().level.ordinal()];
	}

	private void icon(Texture icon, float cx, float cy, float size, boolean gilt) {
		paint.centred(icon, cx, cy, size);
		if (gilt) {
			float ring = size * GILT;
			paint.centred(assets.giltRing, cx, cy, ring);
		}
	}

	private void iconCard(float cx, float cy, Texture icon, String label, boolean gilt) {
		float x = cx - SMALL_W / 2, y = cy - SMALL_H / 2;
		layCard(cx, cy);
		icon(icon, cx, cy + 8, gilt ? ICON / GILT : ICON, gilt);
		batch.setColor(Color.WHITE);
		fit(1.1f, label, paint.box(x, y + 16, SMALL_W, 24));
	}
}
