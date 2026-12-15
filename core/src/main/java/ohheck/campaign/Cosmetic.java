package ohheck.campaign;

import ohheck.players.Player;

/*
 * A look for the cards and the table: the classic one, and one won in each chapter, whose card faces are its
 * champion's own deck. Nothing of a chapter's look is won before its duel; from then it comes a part at a time as
 * its seals are earned: the felt at 10 seals, then the card back at 13, then, with every seal, the card faces at 16. The felt also sets the colour of the sparkles (sparks, fireworks, motes, the title's
 * flares), as 0xRRGGBB. A deck's sheet is the faces name; its king alone adds "_king".
 */
public enum Cosmetic {
	CLASSIC("Classic", null, "back_hd", "table", "cards_hd", 0xFFB850),
	EMERALD("Emerald", Chapter.ONE, "back_ch1", "table_ch1", "cards_ch1", 0x70FF9A),
	MIDNIGHT("Midnight", Chapter.TWO, "back_ch2", "table_ch2", "cards_ch2", 0x80B4FF),
	AMETHYST("Amethyst", Chapter.THREE, "back_ch3", "table_ch3", "cards_ch3", 0xC888FF),
	GILDED("Gilded", Chapter.FOUR, "back_ch4", "table_ch4", "cards_ch4", 0xFFD870);

	public final String label;
	public final Chapter wonBy;
	public final String back, felt, faces;
	public final int sparkle;

	Cosmetic(String label, Chapter wonBy, String back, String felt, String faces, int sparkle) {
		this.label = label;
		this.wonBy = wonBy;
		this.back = back;
		this.felt = felt;
		this.faces = faces;
		this.sparkle = sparkle;
	}

	public String facesLabel() {
		return wonBy == null ? label : Player.byId(wonBy.championId).name;
	}

	public enum Part {
		FELT("table felt", 10), BACK("card back", 13), FACES("card faces", 16);

		public final String label;
		public final int seals;

		Part(String label, int seals) {
			this.label = label;
			this.seals = seals;
		}

		public boolean wonWith(int sealsWon, boolean duelWon) {
			return duelWon && sealsWon >= seals;
		}
	}

	public boolean owned(Part part, Campaign progress) {
		return wonBy == null || part.wonWith(progress.seals(wonBy), progress.cleared(wonBy));
	}

	public static Cosmetic of(Chapter c) {
		for (Cosmetic k : values()) {
			if (k.wonBy == c) {
				return k;
			}
		}
		return CLASSIC;
	}

	public static Cosmetic named(String name) {
		for (Cosmetic c : values()) {
			if (c.name().equals(name)) {
				return c;
			}
		}
		return CLASSIC;
	}
}
