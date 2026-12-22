package ohheck.util;

/* Whole numbers written as a comma-separated list, as saves and the game log keep them. */
public final class Ints {

	private Ints() {
	}

	public static String join(int[] numbers) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < numbers.length; i++) {
			sb.append(i > 0 ? "," : "").append(numbers[i]);
		}
		return sb.toString();
	}

	public static int[] parse(String list, int expected) {
		String[] p = list.split(",");
		if (p.length != expected) {
			throw new IllegalArgumentException("Expected " + expected + " values");
		}
		int[] numbers = new int[expected];
		for (int i = 0; i < expected; i++) {
			numbers[i] = Integer.parseInt(p[i]);
		}
		return numbers;
	}
}
