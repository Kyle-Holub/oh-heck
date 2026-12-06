package ohheck.util;

import java.nio.IntBuffer;

/*
 * The soft copies of the card art that the title's out-of-focus cards use, made when a deck is dressed rather than
 * shipped. Each card of a sheet is set in a cell padded so the blur has room to spread, shrunk by a whole factor (the
 * blur leaves no finer detail), and blurred with its colour premultiplied by alpha, so the transparent edges get no
 * dark fringe. Pixels are RGBA8888 ints, 0xRRGGBBAA, row by row from the top.
 */
public final class Blur {

	public static final int PAD = 24;
	private static final int SHRINK = 4;
	private static final float SIGMA = 7f / SHRINK;
	private static final float[] KERNEL = kernel();

	private Blur() {
	}

	public static int cellWidth(int cardWidth) {
		return Math.round((cardWidth + 2f * PAD) / SHRINK);
	}

	public static int cellHeight(int cardHeight) {
		return Math.round((cardHeight + 2f * PAD) / SHRINK);
	}

	public static int[] sheet(IntBuffer pixels, int width, int height, int cols, int rows) {
		int cardW = width / cols, cardH = height / rows, cw = cellWidth(cardW), ch = cellHeight(cardH);
		int[] out = new int[cw * cols * ch * rows];
		float[][] cell = new float[4][cw * ch];
		float[] line = new float[Math.max(cw, ch)];
		for (int row = 0; row < rows; row++) {
			for (int col = 0; col < cols; col++) {
				shrink(pixels, width, col * cardW, row * cardH, cardW, cardH, cell, cw, ch);
				for (float[] channel : cell) {
					blur(channel, cw, ch, 1, cw, line);
					blur(channel, ch, cw, cw, 1, line);
				}
				store(cell, cw, ch, out, cw * cols, col * cw, row * ch);
			}
		}
		return out;
	}

	private static void shrink(IntBuffer pixels, int width, int x0, int y0, int cardW, int cardH, float[][] cell, int cw,
			int ch) {
		int padW = cardW + 2 * PAD, padH = cardH + 2 * PAD;
		for (int oy = 0; oy < ch; oy++) {
			int top = oy * padH / ch, bottom = (oy + 1) * padH / ch;
			for (int ox = 0; ox < cw; ox++) {
				int left = ox * padW / cw, right = (ox + 1) * padW / cw;
				float r = 0, g = 0, b = 0, a = 0;
				for (int py = top; py < bottom; py++) {
					int y = py - PAD;
					if (y < 0 || y >= cardH) {
						continue;
					}
					for (int px = left; px < right; px++) {
						int x = px - PAD;
						if (x < 0 || x >= cardW) {
							continue;
						}
						int p = pixels.get((y0 + y) * width + x0 + x);
						float alpha = (p & 0xFF) / 255f;
						r += (p >>> 24) / 255f * alpha;
						g += (p >>> 16 & 0xFF) / 255f * alpha;
						b += (p >>> 8 & 0xFF) / 255f * alpha;
						a += alpha;
					}
				}
				float area = (bottom - top) * (right - left);
				int i = oy * cw + ox;
				cell[0][i] = r / area;
				cell[1][i] = g / area;
				cell[2][i] = b / area;
				cell[3][i] = a / area;
			}
		}
	}

	private static void blur(float[] channel, int length, int lines, int step, int lineStep, float[] line) {
		int reach = KERNEL.length - 1;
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
						sum += line[j] * KERNEL[Math.abs(k)];
					}
				}
				channel[start + i * step] = sum;
			}
		}
	}

	private static void store(float[][] cell, int cw, int ch, int[] out, int outWidth, int x0, int y0) {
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

	private static float[] kernel() {
		float[] k = new float[(int) Math.ceil(3 * SIGMA) + 1];
		float total = 0;
		for (int i = 0; i < k.length; i++) {
			k[i] = (float) Math.exp(-i * i / (2 * SIGMA * SIGMA));
			total += i == 0 ? k[i] : 2 * k[i];
		}
		for (int i = 0; i < k.length; i++) {
			k[i] /= total;
		}
		return k;
	}
}
