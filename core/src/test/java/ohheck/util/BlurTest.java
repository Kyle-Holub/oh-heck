package ohheck.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.IntBuffer;
import java.util.Arrays;

import org.junit.Test;

public class BlurTest {

	private static final int CARD_W = 200, CARD_H = 280, WHITE = 0xFFFFFFFF, CLEAR = 0;

	private static int[] twoCards() {
		int[] sheet = new int[CARD_W * 2 * CARD_H];
		Arrays.fill(sheet, WHITE);
		return sheet;
	}

	@Test
	public void aCellIsTheCardPaddedAndShrunk() {
		int[] soft = Blur.sheet(IntBuffer.wrap(twoCards()), CARD_W * 2, CARD_H, 2, 1);
		assertEquals(Blur.cellWidth(CARD_W) * 2 * Blur.cellHeight(CARD_W, CARD_H), soft.length);
		assertEquals(Math.round((CARD_W + 2f * Math.round(CARD_W * Blur.PAD_SHARE)) / 4), Blur.cellWidth(CARD_W));
	}

	@Test
	public void aWhiteCardStaysWhiteToItsSoftEdgeWithNoDarkFringe() {
		int[] soft = Blur.sheet(IntBuffer.wrap(twoCards()), CARD_W * 2, CARD_H, 2, 1);
		for (int p : soft) {
			if ((p & 0xFF) > 8) {
				assertTrue(Integer.toHexString(p), (p >>> 24) >= 0xF8 && (p >>> 16 & 0xFF) >= 0xF8 && (p >>> 8 & 0xFF) >= 0xF8);
			}
		}
	}

	@Test
	public void theCardIsSolidInTheMiddleAndFadesToClearAtTheCellsEdge() {
		int w = Blur.cellWidth(CARD_W) * 2, h = Blur.cellHeight(CARD_W, CARD_H);
		int[] soft = Blur.sheet(IntBuffer.wrap(twoCards()), CARD_W * 2, CARD_H, 2, 1);
		assertTrue((soft[h / 2 * w + w / 4] & 0xFF) >= 0xF8);
		assertEquals(CLEAR, soft[0]);
		assertEquals(CLEAR, soft[h / 2 * w + w - 1] & 0xFF);
	}
}
