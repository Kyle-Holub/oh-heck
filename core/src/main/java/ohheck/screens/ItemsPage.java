package ohheck.screens;

import java.util.Arrays;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;

import ohheck.platform.Audio;
import ohheck.ui.Painter;

/* A Hall of Fame page that is a list of rows like the Options screen's: the badges, or the card backs and felts to pick. */
final class ItemsPage implements HallPage {

	private static final float TOP = 18;
	private static final Color DIVIDER = new Color(0.68f, 0.6f, 0.49f, 0.25f);

	private final String name, tag;
	private final Painter paint;
	private final Audio audio;
	private final List<OptionItem> items;

	ItemsPage(String name, String tag, Painter paint, Audio audio, OptionItem... items) {
		this.name = name;
		this.tag = tag;
		this.paint = paint;
		this.audio = audio;
		this.items = Arrays.asList(items);
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public String tag() {
		return tag;
	}

	@Override
	public void show() {
		for (OptionItem item : items) {
			item.shown();
		}
	}

	@Override
	public float height(Rectangle page) {
		float h = TOP;
		for (OptionItem item : items) {
			h += item.height();
		}
		return h;
	}

	@Override
	public void draw(Rectangle page, float top, float time) {
		float y = top - TOP;
		for (int i = 0; i < items.size(); i++) {
			OptionItem item = items.get(i);
			y -= item.height();
			item.draw(paint, page.x, y, page.width);
			if (i < items.size() - 1 && item.dividedBelow() && items.get(i + 1).dividedBelow()) {
				paint.rect(page.x + OptionItem.PAD, y, page.width - 2 * OptionItem.PAD, 1, DIVIDER);
			}
		}
	}

	@Override
	public boolean tap(float x, float y) {
		for (OptionItem item : items) {
			if (item.bounds.contains(x, y)) {
				if (item.latches()) {
					audio.play(Audio.Effect.LATCH);
					audio.buzz(Audio.Buzz.TICK);
				}
				item.tap(x, y);
				return false;
			}
		}
		return false;
	}
}
