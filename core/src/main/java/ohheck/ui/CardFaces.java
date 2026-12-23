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
 * dressing another deck lets the last one go.
 */
final class CardFaces implements Disposable {

	private static final int RANKS = Rank.values().length, SUITS = Suit.values().length;

	private final TextureRegion[][] faces = new TextureRegion[SUITS][RANKS];
	private final TextureRegion[][] blurred = new TextureRegion[SUITS][RANKS];
	private Texture faceSheet, faceSheetBlur;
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
		faceSheetBlur = Textures.blurred(sheet, RANKS, SUITS);
		int fw = sheet.getWidth() / RANKS, fh = sheet.getHeight() / SUITS;
		sheet.dispose();
		int bw = faceSheetBlur.getWidth() / RANKS, bh = faceSheetBlur.getHeight() / SUITS;
		for (int suit = 0; suit < SUITS; suit++) {
			for (int rank = 0; rank < RANKS; rank++) {
				faces[suit][rank].setTexture(faceSheet);
				faces[suit][rank].setRegion(rank * fw, suit * fh, fw, fh);
				blurred[suit][rank].setTexture(faceSheetBlur);
				blurred[suit][rank].setRegion(rank * bw, suit * bh, bw, bh);
			}
		}
	}

	TextureRegion face(Card c) {
		return faces[c.suit().ordinal()][c.rank().ordinal()];
	}

	TextureRegion blurredFace(Card c) {
		return blurred[c.suit().ordinal()][c.rank().ordinal()];
	}

	@Override
	public void dispose() {
		if (faceSheet != null) {
			faceSheet.dispose();
			faceSheetBlur.dispose();
		}
	}
}
