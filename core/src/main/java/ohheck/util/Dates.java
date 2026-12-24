package ohheck.util;

import java.util.Calendar;
import java.util.Locale;

/*
 * Dates as text. Uses Calendar because Android 5 has no java.time. A scripted run stays at one day, so its pictures
 * don't change with the date.
 */
public final class Dates {

	private static String stayedAt;

	private Dates() {
	}

	public static void stayAt(String day) {
		stayedAt = day;
	}

	public static String year() {
		return today().substring(0, 4);
	}

	public static String today() {
		if (stayedAt != null) {
			return stayedAt;
		}
		Calendar c = Calendar.getInstance();
		return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
				c.get(Calendar.DAY_OF_MONTH));
	}
}
