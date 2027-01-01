package ohheck.fx;

/*
 * Where each thing in a corridor lies on its sheet (passage_chN), as tools/hall_art.py and passages_art.py lay it out: x, y, width and height in
 * pixels. PORTAL, the champion's doorway, and OWN, something only that corridor has, are empty on chapter 1's.
 */
enum PassageCell {
	PLASTER(16, 16, 1024, 512), FLOOR(16, 556, 1024, 512), CEILING(16, 1096, 1024, 384), RUG(1068, 16, 256, 256), PANEL(1352, 16, 256, 256),
	BEAM(1636, 16, 256, 256), RAIL(1068, 300, 256, 256), STAVES(1352, 300, 512, 256), SHELF(1068, 584, 428, 370), CROWN(1524, 584, 256, 176),
	IRON(1808, 584, 40, 40), WAX(1876, 584, 40, 40), FLAG(1808, 652, 40, 40), PLAIN_FLAG(1876, 652, 40, 40), LEAVES(1068, 982, 416, 516),
	PORTAL(1524, 982, 500, 516), OWN(1808, 716, 224, 244);

	private static final float SHEET_W = 2048, SHEET_H = 1536;

	private final float x, y, w, h;

	PassageCell(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	float u(float across) {
		return (x + across * w) / SHEET_W;
	}

	float v(float down) {
		return (y + down * h) / SHEET_H;
	}
}
