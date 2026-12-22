package ohheck.util;

import java.util.Locale;

/*
 * An enum constant's name in lower case, as files and state tags spell it. Always in plain English letters: lower
 * case in a phone's own language would turn the I in FIRST_DUEL into another letter in Turkish.
 */
public final class Keys {

	private Keys() {
	}

	public static String of(Enum<?> constant) {
		return constant.name().toLowerCase(Locale.ROOT);
	}
}
