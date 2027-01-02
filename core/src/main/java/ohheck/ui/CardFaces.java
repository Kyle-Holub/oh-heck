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
 * The faces of the deck being dealt with, and the soft copies its shadows are cut from. Dressing another deck keeps the
 * last one, for a duel's table to give back, until keepOnly lets it go. Decoding and blurring are slow, so they are done
 * in the background, the decoding too if the deck is prepared before it is dressed.
 */
final class CardFaces implements Disposable {

	private static final int RANKS = Rank.values().length, SUITS = Suit.values().length;

	private final TextureRegion[][] faces = new TextureRegion[SUITS][RANKS];
	private final TextureRegion[][] blurred = new TextureRegion[SUITS][RANKS];
	private final Deck[] decks = new Deck[Cosmetic.values().length];
	private Cosmetic worn;
	private boolean blurCut;

	private static final class Deck {
		private Prepared<Pixmap> decoding, blurring;
		private Texture sheet, soft;

		Deck(Cosmetic c) {
			decoding = new Prepared<Pixmap>(() -> read("images/" + c.faces, c != Cosmetic.CLASSIC));
		}

		private static Pixmap read(String sheet, boolean painted) {
			return painted ? Textures.cutOut(sheet + ".jpg", sheet + "_cut.png") : Textures.rgba(sheet + ".png");
		}

		boolean waiting() {
			return sheet == null && decoding.done();
		}

		boolean ready() {
			return sheet != null && (blurring == null || blurring.done());
		}

		Texture sheet() {
			if (sheet == null) {
				Pixmap art = decoding.get();
				decoding = null;
				sheet = Textures.loose(art);
				blurring = new Prepared<Pixmap>(() -> {
					Pixmap blurred = Textures.blurred(art, RANKS, SUITS);
					art.dispose();
					return blurred;
				});
			}
			return sheet;
		}

		Texture soft() {
			if (soft == null) {
				Pixmap blurred = blurring.get();
				blurring = null;
				soft = Textures.loose(blurred);
				blurred.dispose();
			}
			return soft;
		}

		void dispose() {
			if (decoding != null) {
				decoding.get().dispose();
			}
			if (blurring != null) {
				blurring.get().dispose();
			}
			if (sheet != null) {
				sheet.dispose();
			}
			if (soft != null) {
				soft.dispose();
			}
		}
	}

	CardFaces() {
		for (int suit = 0; suit < SUITS; suit++) {
			for (int rank = 0; rank < RANKS; rank++) {
				faces[suit][rank] = new TextureRegion();
				blurred[suit][rank] = new TextureRegion();
			}
		}
	}

	void prepare(Cosmetic c) {
		keepOnly(worn, c);
		deck(c);
	}

	void uploadPrepared() {
		for (Deck d : decks) {
			if (d != null && d.waiting()) {
				d.sheet();
				return;
			}
		}
	}

	boolean ready(Cosmetic c) {
		Deck d = decks[c.ordinal()];
		return d != null && d.ready();
	}

	Cosmetic worn() {
		return worn;
	}

	void dress(Cosmetic c) {
		if (c == worn) {
			return;
		}
		worn = c;
		cut(deck(c).sheet(), faces);
		blurCut = false;
	}

	void keepOnly(Cosmetic one, Cosmetic other) {
		for (Cosmetic c : Cosmetic.values()) {
			if (c != one && c != other) {
				letGo(c.ordinal());
			}
		}
	}

	private Deck deck(Cosmetic c) {
		if (decks[c.ordinal()] == null) {
			decks[c.ordinal()] = new Deck(c);
		}
		return decks[c.ordinal()];
	}

	private void letGo(int i) {
		if (decks[i] != null) {
			decks[i].dispose();
			decks[i] = null;
		}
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
		if (!blurCut) {
			cut(deck(worn).soft(), blurred);
			blurCut = true;
		}
		return blurred[c.suit().ordinal()][c.rank().ordinal()];
	}

	@Override
	public void dispose() {
		for (int i = 0; i < decks.length; i++) {
			letGo(i);
		}
	}
}
