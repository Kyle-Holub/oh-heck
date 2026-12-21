package ohheck.players;

import java.util.Arrays;
import java.util.Random;

/* Who sits in each computer seat, by player id: three at a full table, two at a three-handed one, or one across from you in a duel. */
public final class Seating {

	public static final int YOU = 0, SEATS = 4, TRIO_SEATS = 3, DUEL_SEATS = 2;
	public static final int OTHERS = SEATS - 1;
	private static final String[] POSITIONS = { "You", "Left", "Across", "Right" };

	private final int[] ids;

	private Seating(int[] ids) {
		this.ids = ids;
	}

	public static Seating of(int... ids) {
		if (!fits(ids.length)) {
			throw new IllegalArgumentException("A table seats one to " + OTHERS + " computer players, not " + ids.length);
		}
		return new Seating(ids.clone());
	}

	private static boolean fits(int computers) {
		return computers >= DUEL_SEATS - 1 && computers <= OTHERS;
	}

	public Seating shuffled(Random rng) {
		int[] mixed = ids.clone();
		for (int i = mixed.length - 1; i > 0; i--) {
			int j = rng.nextInt(i + 1);
			int t = mixed[i];
			mixed[i] = mixed[j];
			mixed[j] = t;
		}
		return new Seating(mixed);
	}

	public int idAt(int seat) {
		if (seat == YOU || seat < 0 || seat >= players()) {
			throw new IllegalArgumentException("No computer player in seat " + seat);
		}
		return ids[seat < YOU ? seat : seat - 1];
	}

	public int players() {
		return ids.length + 1;
	}

	public Player at(int seat) {
		return Player.byId(idAt(seat));
	}

	public int[] ids() {
		return ids.clone();
	}

	public boolean seats(Player p) {
		for (int id : ids) {
			if (id == p.id) {
				return true;
			}
		}
		return false;
	}

	public boolean onRoster() {
		for (int id : ids) {
			if (Player.byId(id) == null) {
				return false;
			}
		}
		return true;
	}

	public String encode() {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < ids.length; i++) {
			sb.append(i > 0 ? "," : "").append(ids[i]);
		}
		return sb.toString();
	}

	public static Seating parse(String s) {
		String[] f = s.split(",");
		if (!fits(f.length)) {
			return null;
		}
		try {
			int[] ids = new int[f.length];
			for (int i = 0; i < f.length; i++) {
				ids[i] = Integer.parseInt(f[i].trim());
			}
			return new Seating(ids);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Seating && Arrays.equals(ids, ((Seating) o).ids);
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(ids);
	}

	@Override
	public String toString() {
		return encode();
	}

	public static String position(int seat) {
		return POSITIONS[seat];
	}
}
