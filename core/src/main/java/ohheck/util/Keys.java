package ohheck.util;

import java.util.Locale;

/*
 * Enum constants by name: written in lower case, as files and state tags spell them, and found again from a saved
 * name. Always in plain English letters: lower case in a phone's own language would turn the I in FIRST_DUEL into
 * another letter in Turkish.
 */
public final class Keys {

	private Keys() {
	}

	public static String of(Enum<?> constant) {
		return constant.name().toLowerCase(Locale.ROOT);
	}

	public static <E extends Enum<E>> E named(String name, E[] all, E otherwise) {
		for (E e : all) {
			if (e.name().equals(name)) {
				return e;
			}
		}
		return otherwise;
	}
}
