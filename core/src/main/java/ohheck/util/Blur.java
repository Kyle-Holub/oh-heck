package ohheck.util;

import java.nio.IntBuffer;

/*
 * The soft copies of the card art that the title's out-of-focus cards use, made when a deck is dressed rather than
 * shipped. Each card of a sheet is set in a cell padded so the blur has room to spread, shrunk by a whole factor (the
 * blur leaves no finer detail), and blurred with its colour premultiplied by alpha, so the transparent edges get no
 * dark fringe. The padding and the blur's reach are shares of the card's width, so art of any size blurs alike.
 * Pixels are RGBA8888 ints, 0xRRGGBBAA, row by row from the top.
 */
public final class Blur {

	public static final float PAD_SHARE = 0.11f;
	private static final float SIGMA_SHARE = 0.032f;
	private static final int SHRINK = 4;

	private final IntBuffer pixels;
	private final int width, cardW, cardH, pad, cw, ch;
	private final float[] kernel, line;
	private final float[][] cell;

	private Blur(IntBuffer pixels, int width, int cardW, int cardH) {
		this.pixels = pixels;
		this.width = width;
		this.cardW = cardW;
		this.cardH = cardH;
		cw = cellWidth(cardW);
		ch = cellHeight(cardW, cardH);
		pad = pad(cardW);
		kernel = kernel(cardW * SIGMA_SHARE / SHRINK);
		cell = new float[4][cw * ch];
		line = new float[Math.max(cw, ch)];
	}

	private static int pad(int cardWidth) {
		return Math.round(cardWidth * PAD_SHARE);
	}

	public static int cellWidth(int cardWidth) {
		return Math.round((cardWidth + 2f * pad(cardWidth)) / SHRINK);
	}

	public static int cellHeight(int cardWidth, int cardHeight) {
		return Math.round((cardHeight + 2f * pad(cardWidth)) / SHRINK);
	}

	public static int[] sheet(IntBuffer pixels, int width, int height, int cols, int rows) {
		return new Blur(pixels, width, width / cols, height / rows).blurAll(cols, rows);
	}

	private int[] blurAll(int cols, int rows) {
		int outWidth = cw * cols;
		int[] out = new int[outWidth * ch * rows];
		for (int row = 0; row < rows; row++) {
			for (int col = 0; col < cols; col++) {
				shrink(col * cardW, row * cardH);
				for (float[] channel : cell) {
					blur(channel, cw, ch, 1, cw);
					blur(channel, ch, cw, cw, 1);
				}
				store(out, outWidth, col * cw, row * ch);
			}
		}
		return out;
	}

	private void shrink(int x0, int y0) {
		int padW = cardW + 2 * pad, padH = cardH + 2 * pad;
		for (int oy = 0; oy < ch; oy++) {
			int top = oy * padH / ch, bottom = (oy + 1) * padH / ch;
			for (int ox = 0; ox < cw; ox++) {
				int left = ox * padW / cw, right = (ox + 1) * padW / cw, i = oy * cw + ox;
				clearCell(cell, i);
				for (int py = Math.max(top, pad); py < Math.min(bottom, cardH + pad); py++) {
					for (int px = Math.max(left, pad); px < Math.min(right, cardW + pad); px++) {
						addPixel(cell, i, pixels.get((y0 + py - pad) * width + x0 + px - pad));
					}
				}
				divideCell(cell, i, (bottom - top) * (right - left));
			}
		}
	}

	private static void clearCell(float[][] cell, int i) {
		for (float[] channel : cell) {
			channel[i] = 0;
		}
	}

	private static void divideCell(float[][] cell, int i, float area) {
		for (float[] channel : cell) {
			channel[i] /= area;
		}
	}

	private static void addPixel(float[][] cell, int i, int rgba) {
		float alpha = (rgba & 0xFF) / 255f;
		cell[0][i] += (rgba >>> 24) / 255f * alpha;
		cell[1][i] += (rgba >>> 16 & 0xFF) / 255f * alpha;
		cell[2][i] += (rgba >>> 8 & 0xFF) / 255f * alpha;
		cell[3][i] += alpha;
	}

	private void blur(float[] channel, int length, int lines, int step, int lineStep) {
		int reach = kernel.length - 1;
		for (int l = 0; l < lines; l++) {
			int start = l * lineStep;
			for (int i = 0; i < length; i++) {
				line[i] = channel[start + i * step];
			}
			for (int i = 0; i < length; i++) {
				float sum = 0;
				for (int k = -reach; k <= reach; k++) {
					int j = i + k;
					if (j >= 0 && j < length) {
						sum += line[j] * kernel[Math.abs(k)];
					}
				}
				channel[start + i * step] = sum;
			}
		}
	}

	private void store(int[] out, int outWidth, int x0, int y0) {
		for (int y = 0; y < ch; y++) {
			for (int x = 0; x < cw; x++) {
				int i = y * cw + x;
				float a = cell[3][i];
				int p = 0;
				if (a > 1e-3f) {
					p = byteOf(cell[0][i] / a) << 24 | byteOf(cell[1][i] / a) << 16 | byteOf(cell[2][i] / a) << 8 | byteOf(a);
				}
				out[(y0 + y) * outWidth + x0 + x] = p;
			}
		}
	}

	private static int byteOf(float v) {
		return Math.round(Math.max(0, Math.min(1, v)) * 255);
	}

	private static float[] kernel(float sigma) {
		float[] k = new float[(int) Math.ceil(3 * sigma) + 1];
		float total = 0;
		for (int i = 0; i < k.length; i++) {
			k[i] = (float) Math.exp(-i * i / (2 * sigma * sigma));
			total += i == 0 ? k[i] : 2 * k[i];
		}
		for (int i = 0; i < k.length; i++) {
			k[i] /= total;
		}
		return k;
	}
}
