package ohheck.ui;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;

import ohheck.campaign.Cosmetic;
import ohheck.rules.Card;
import ohheck.rules.Rank;
import ohheck.rules.Suit;

/*
 * The dressed deck's faces and their blurred copies. Only that deck's are held in memory (each deck's sheet is large), so
 * dressing another deck lets the last one go. The blurring is slow, so it is done in the background.
 */
final class CardFaces implements Disposable {

	private static final int RANKS = Rank.values().length, SUITS = Suit.values().length;

	private final TextureRegion[][] faces = new TextureRegion[SUITS][RANKS];
	private final TextureRegion[][] blurred = new TextureRegion[SUITS][RANKS];
	private Texture faceSheet, faceSheetBlur;
	private Prepared<Pixmap> blurring;
	private Cosmetic dressedFaces;

	CardFaces() {
		for (int suit = 0; suit < SUITS; suit++) {
			for (int rank = 0; rank < RANKS; rank++) {
				faces[suit][rank] = new TextureRegion();
				blurred[suit][rank] = new TextureRegion();
			}
		}
	}

	void dress(Cosmetic c) {
		if (c == dressedFaces) {
			return;
		}
		dispose();
		dressedFaces = c;
		Pixmap sheet = Textures.rgba("images/" + c.faces + ".png");
		faceSheet = Textures.loose(sheet);
		cut(faceSheet, faces);
		blurring = new Prepared<Pixmap>(() -> {
			Pixmap soft = Textures.blurred(sheet, RANKS, SUITS);
			sheet.dispose();
			return soft;
		});
	}

	private static void cut(Texture sheet, TextureRegion[][] cards) {
		int cw = sheet.getWidth() / RANKS, ch = sheet.getHeight() / SUITS;
		for (int suit = 0; suit < SUITS; suit++) {
			for (int rank = 0; rank < RANKS; rank++) {
				cards[suit][rank].setTexture(sheet);
				cards[suit][rank].setRegion(rank * cw, suit * ch, cw, ch);
			}
		}
	}

	TextureRegion face(Card c) {
		return faces[c.suit().ordinal()][c.rank().ordinal()];
	}

	TextureRegion blurredFace(Card c) {
		if (faceSheetBlur == null) {
			Pixmap soft = blurring.get();
			faceSheetBlur = Textures.loose(soft);
			soft.dispose();
			cut(faceSheetBlur, blurred);
		}
		return blurred[c.suit().ordinal()][c.rank().ordinal()];
	}

	@Override
	public void dispose() {
		if (faceSheet != null) {
			faceSheet.dispose();
		}
		if (faceSheetBlur != null) {
			faceSheetBlur.dispose();
			faceSheetBlur = null;
		} else if (blurring != null) {
			blurring.get().dispose();
		}
	}
}
