package ohheck.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import ohheck.campaign.Campaign;
import ohheck.campaign.Chapter;
import ohheck.campaign.Door;
import ohheck.campaign.TableChallenge;
import ohheck.ui.Assets;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/*
 * The seals at a door's foot, lit once won; a table's dare seal sits in a gilt ring at the end of its row. New seals are
 * stamped down into their places.
 */
final class DoorSeals {

	private static final float SEAL_ICON = 22, SEAL_GAP = 28, UNWON_SHADE = 0.42f, UNWON_ALPHA = 0.85f;
	private static final float RING = 32, RING_GAP = 44, RULE_W = 2, RULE_H = 18, RULE_ALPHA = 0.45f;

	private final Painter paint;
	private final SpriteBatch batch;
	private final Assets assets;
	private final Stamp stamp = new Stamp();
	private Chapter chapter;

	DoorSeals(Painter paint) {
		this.paint = paint;
		this.batch = paint.batch;
		this.assets = paint.assets;
	}

	void show(Chapter c) {
		chapter = c;
	}

	Stamp stamp() {
		return stamp;
	}

	void update(float dt) {
		stamp.update(dt);
	}

	void draw(Campaign progress, Door d, float cx, float cy, float alpha) {
		Chapter c = chapter;
		int first = progress.firstSeal(c, d), count = progress.slots(c, d), places = count;
		boolean ringed = TableChallenge.on(c, d) != null;
		if (ringed) {
			places--;
		}
		if (ringed) {
			drawRing(sealX(cx, places, places, true), cy, alpha);
		}
		boolean stampHere = false;
		for (int k = 0; k < count; k++) {
			float sx = sealX(cx, k, places, ringed);
			if (drawSeal(progress, first + k, sx, cy, alpha) && !stampHere) {
				stampHere = true;
				stamp.landAt(sx, cy);
			}
		}
		batch.setColor(Color.WHITE);
	}

	private boolean drawSeal(Campaign progress, int seal, float sx, float cy, float alpha) {
		boolean stamped = stamp.marks(seal);
		float size = SEAL_ICON, shade = UNWON_SHADE, a = alpha * UNWON_ALPHA;
		if (progress.sealWon(chapter, seal)) {
			float in = stamp.pressed(seal);
			if (in > 0) {
				size = Stamp.size(SEAL_ICON, in);
				shade = 1;
				a = alpha * in;
			}
		}
		batch.setColor(shade, shade, shade, a);
		paint.centred(assets.emblem(chapter.emblem), sx, cy, size);
		return stamped;
	}

	private static float sealX(float cx, int k, int places, boolean ringed) {
		float shift = ringed ? RING_GAP / 2 : 0;
		if (k < places) {
			return cx + (k - (places - 1) / 2f) * SEAL_GAP - shift;
		}
		return cx + ((places - 1) / 2f) * SEAL_GAP - shift + RING_GAP;
	}

	private void drawRing(float ringX, float cy, float alpha) {
		paint.rect(ringX - RING_GAP / 2 - RULE_W / 2, cy - RULE_H / 2, RULE_W, RULE_H, paint.faded(Palette.GOLD, RULE_ALPHA * alpha));
		batch.setColor(1, 1, 1, alpha);
		paint.centred(assets.giltRing, ringX, cy, RING);
		batch.setColor(Color.WHITE);
	}
}
