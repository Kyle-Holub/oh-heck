package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;

import ohheck.campaign.Chapter;
import ohheck.ui.Assets;

/*
 * How a chapter's notice board is dressed, rising in quality chapter by chapter: rough planks with aged, torn paper
 * on nails and the champion's rule an IOU; cork, cream paper and brass pins; plum velvet in gilt, ivory cards in
 * brass clips under brass heading plates, the seal tally a brass plaque and the envelope on a silver tray under black
 * wax; walnut round a tweed memo board under a gold lattice, letterhead paper, and the envelope tied with gold ribbon
 * under gold wax. The constants follow the chapters' order.
 */
enum BoardLook {
	PLANKS(new Color(0.93f, 0.84f, 0.66f, 1), NoticeBoard.CHALK), CORK(Color.WHITE, NoticeBoard.CHALK),
	VELVET(Color.WHITE, NoticeBoard.CHALK), TWEED(Color.WHITE, NoticeBoard.INK);

	final Color paper, caption;

	BoardLook(Color paper, Color caption) {
		this.paper = paper;
		this.caption = caption;
	}

	static BoardLook of(Chapter c) {
		return values()[c.ordinal()];
	}

	Texture board(Assets a) {
		return a.board(ordinal());
	}

	NinePatch note(Assets a) {
		return a.notes[ordinal()];
	}

	NinePatch tally(Assets a) {
		return brassTally() ? a.plate : note(a);
	}

	boolean brassTally() {
		return this == VELVET;
	}

	boolean plates() {
		return this == VELVET || this == TWEED;
	}

	Texture fastener(Assets a) {
		return switch (this) {
		case PLANKS -> a.nail;
		case CORK -> a.pin;
		case VELVET -> a.clip;
		case TWEED -> null;
		};
	}

	Texture wax(Assets a) {
		return switch (this) {
		case PLANKS, CORK -> a.waxSeal;
		case VELVET -> a.waxSealBlack;
		case TWEED -> a.waxSealGold;
		};
	}
}
