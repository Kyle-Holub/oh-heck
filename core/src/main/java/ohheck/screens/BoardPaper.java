package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.math.Rectangle;

import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* The paper on a notice board, in the chapter's BoardLook: notes fastened up over their shadows, the headings above them, and the inks. */
final class BoardPaper {

	static final Color INK = new Color(0.2f, 0.14f, 0.09f, 1), INK_FADED = new Color(0.42f, 0.34f, 0.25f, 1), INK_RED = new Color(0.46f, 0.1f, 0.08f, 1),
			CHALK = new Color(0.93f, 0.92f, 0.86f, 1), SHADOW = new Color(0, 0, 0, 0.35f);
	static final float HEADING_ROOM = 30;
	private static final float HEADING_SIZE = 0.95f, HEADING_UP = 24, PLATE_H = 24, PLATE_PAD = 16, SHADOW_FALLS = 4, PIN = 18, PIN_OVERLAP = 0.7f;

	private final Painter paint;
	private BoardLook look;

	BoardPaper(Painter paint) {
		this.paint = paint;
	}

	void dress(BoardLook boardLook) {
		look = boardLook;
	}

	void heading(String text, float x, float notesTop) {
		float y = notesTop + HEADING_UP;
		if (!look.plates()) {
			paint.centred(paint.serif(HEADING_SIZE, Palette.GOLD_LIGHT), text, x, y);
			return;
		}
		BitmapFont f = paint.serif(HEADING_SIZE, INK);
		paint.glyphs.setText(f, text);
		float width = paint.glyphs.width + 2 * PLATE_PAD;
		paint.frame(paint.assets.plate, x - width / 2, y - PLATE_H / 2 - paint.glyphs.height / 2 - 1, width, PLATE_H);
		paint.centred(f, text, x, y);
	}

	void note(Rectangle area) {
		fastened(look.note(paint.assets), area);
	}

	void tally(Rectangle area) {
		fastened(look.tally(paint.assets), area);
	}

	private void fastened(NinePatch sheet, Rectangle area) {
		paint.rect(area.x + SHADOW_FALLS, area.y - SHADOW_FALLS, area.width, area.height, SHADOW);
		paint.frame(sheet, area.x, area.y, area.width, area.height);
		Texture fastener = look.fastener(paint.assets);
		if (fastener != null) {
			float width = PIN * fastener.getWidth() / fastener.getHeight(), top = area.y + area.height;
			paint.tint(Color.WHITE, paint.fade());
			paint.batch.draw(fastener, area.x + area.width / 2 - width / 2, top - PIN * PIN_OVERLAP, width, PIN);
			paint.batch.setColor(Color.WHITE);
		}
	}
}
