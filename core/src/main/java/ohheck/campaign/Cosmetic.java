package ohheck.campaign;

import ohheck.players.Player;
import ohheck.util.Keys;

/*
 * A look for the cards and the table: the basic one, and one for each chapter, whose card faces are its
 * champion's own deck. Every game in a chapter wears its look; won, it can be worn in custom games too. Nothing of a chapter's look is won before its duel; from then it comes a part at a time as
 * its seals are earned: the felt with the seals that open the showdown, the card back halfway from there to all of them, and the card faces with every seal. The felt also sets the colour of the sparkles (sparks, fireworks, motes, the title's
 * flares), as 0xRRGGBB. A card you can't play is shown at a share (dimmed) of its brightness, more of it for a dark deck. A deck's sheet is the faces name; its king alone adds "_king".
 */
public enum Cosmetic {
	CLASSIC("Basic", null, "back_hd", "table", "cards_hd", 0xFFB850, 0.5f),
	EMERALD("Emerald", Chapter.ONE, "back_ch1", "table_ch1", "cards_ch1", 0x70FF9A, 0.5f),
	MIDNIGHT("Midnight", Chapter.TWO, "back_ch2", "table_ch2", "cards_ch2", 0x80B4FF, 0.5f),
	AMETHYST("Amethyst", Chapter.THREE, "back_ch3", "table_ch3", "cards_ch3", 0xC888FF, 0.5f),
	GILDED("Gilded", Chapter.FOUR, "back_ch4", "table_ch4", "cards_ch4", 0xFFD870, 0.64f);

	public final String label;
	public final Chapter wonBy;
	public final String back, felt, faces;
	public final int sparkle;
	public final float dimmed;

	Cosmetic(String label, Chapter wonBy, String back, String felt, String faces, int sparkle, float dimmed) {
		this.label = label;
		this.wonBy = wonBy;
		this.back = back;
		this.felt = felt;
		this.faces = faces;
		this.sparkle = sparkle;
		this.dimmed = dimmed;
	}

	public String facesLabel() {
		return wonBy == null ? label : Player.byId(wonBy.championId).name;
	}

	public enum Part {
		FELT("table felt"), BACK("card back"), FACES("card faces");

		public final String label;

		Part(String label) {
			this.label = label;
		}

		public int seals(Chapter c) {
			int all = Campaign.maxSeals(c);
			return switch (this) {
			case FELT -> c.showdownSeals;
			case BACK -> (c.showdownSeals + all) / 2;
			case FACES -> all;
			};
		}

		public boolean wonWith(Chapter c, int sealsWon, boolean duelWon) {
			return duelWon && sealsWon >= seals(c);
		}
	}

	public boolean owned(Part part, Campaign progress) {
		return wonBy == null || part.wonWith(wonBy, progress.seals(wonBy), progress.cleared(wonBy));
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
		return Keys.named(name, values(), CLASSIC);
	}
}
