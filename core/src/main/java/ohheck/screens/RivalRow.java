package ohheck.screens;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.campaign.Chapter;
import ohheck.players.Player;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * A rival as Chapter info and the Hall of Fame list them: level badge (gilded for a champion) and name, greyed until
 * you have won a game against them, then with a chevron to tap for their playstyle.
 */
final class RivalRow {

	private static final float BADGE = 0.62f, GILT = 1.3f, NAME_GAP = 12, CHEVRON_PAD = 14, UNBEATEN_BADGE = 0.45f, NAME = 1.3f, CHEVRON = 1.4f;
	private static final String MORE = ">";

	private RivalRow() {
	}

	static void draw(Painter paint, Player p, boolean beaten, Rectangle row) {
		float size = row.height * BADGE, cx = row.x + size / 2 + CHEVRON_PAD, cy = row.y + row.height / 2, alpha = paint.fade();
		boolean champion = Chapter.championedBy(p) != null;
		float badge = champion ? size / GILT : size;
		paint.batch.setColor(1, 1, 1, alpha * (beaten ? 1 : UNBEATEN_BADGE));
		paint.batch.draw(paint.assets.levelBadge[p.level.ordinal()], cx - badge / 2, cy - badge / 2, badge, badge);
		if (champion) {
			paint.batch.draw(paint.assets.giltRing, cx - size / 2, cy - size / 2, size, size);
		}
		paint.batch.setColor(1, 1, 1, 1);
		BitmapFont f = paint.serif(NAME, beaten ? Palette.CREAM : Palette.UNBEATEN, alpha);
		paint.glyphs.setText(f, p.name);
		f.draw(paint.batch, p.name, cx + size / 2 + NAME_GAP, cy + paint.glyphs.height / 2);
		if (beaten) {
			BitmapFont more = paint.ui(CHEVRON, Palette.GOLD, alpha);
			paint.text(more, MORE, row.x + row.width - CHEVRON_PAD, cy + more.getCapHeight() / 2, false);
		}
	}
}
