package ohheck.records;

import java.util.Random;

import ohheck.campaign.Chapter;
import ohheck.parley.Parley;

/* A parley left partway, with its chapter and who sits across, saved apart from the game in progress. */
public record SavedParley(Chapter chapter, int rivalId, Parley parley) {

	private static final String BREAK = "\n";
	private static final int HEAD = 3;

	public String encode() {
		return chapter.name() + BREAK + rivalId + BREAK + parley.save();
	}

	public static SavedParley decode(String saved, Random rng) {
		String[] parts = saved.split(BREAK, HEAD);
		if (parts.length < HEAD) {
			throw new IllegalArgumentException("Not a saved parley");
		}
		return new SavedParley(Chapter.valueOf(parts[0]), Integer.parseInt(parts[1]), Parley.load(parts[2], rng));
	}
}
