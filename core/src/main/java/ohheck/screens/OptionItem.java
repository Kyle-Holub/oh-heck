package ohheck.screens;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;

import ohheck.ui.Numbers;
import ohheck.ui.Painter;
import ohheck.ui.Palette;

/* One setting on an options page: its name and a line on what it does, with a control on the right. */
abstract class OptionItem {

	static final float ROW_H = 66, PAD = 22;
	private static final float PILL_W = 150, PILL_H = 38, PILL_TEXT = 1.25f;
	private static final float LABEL_TEXT = 1.3f, DETAIL_TEXT = 0.85f, LABEL_DROP = 10, DETAIL_DROP = 38;

	final String label, detail;
	final Rectangle bounds = new Rectangle();
	private BooleanSupplier off = () -> false, showing = () -> true;

	OptionItem(String label, String detail) {
		this.label = label;
		this.detail = detail;
	}

	static OptionItem toggle(String label, String detail, BooleanSupplier on, Runnable flip) {
		return new Choice(label, detail, () -> on.getAsBoolean() ? "On" : "Off", on, flip);
	}

	static OptionItem choice(String label, String detail, Supplier<String> value, Runnable next) {
		return new Choice(label, detail, value, () -> true, next);
	}

	static OptionItem confirmed(String label, String detail, Runnable act) {
		return new Confirmed(label, detail, act);
	}

	static OptionItem copy(String label, String detail, Supplier<String> text) {
		return new Copy(label, detail, text);
	}

	static OptionItem license(String label, String detail, String text) {
		return new License(label, detail, text);
	}

	static OptionItem volume(String label, String detail, Supplier<Float> level, Consumer<Float> set) {
		return new Volume(label, detail, level, set);
	}

	OptionItem unless(BooleanSupplier off) {
		this.off = off;
		return this;
	}

	OptionItem onlyIf(BooleanSupplier showing) {
		this.showing = showing;
		return this;
	}

	boolean showing() {
		return showing.getAsBoolean();
	}

	boolean active() {
		return !off.getAsBoolean();
	}

	void update(float dt) {
	}

	float height() {
		return ROW_H;
	}

	void draw(Painter paint, float x, float y, float w) {
		bounds.set(x, y, w, height());
		drawRow(paint, x, y, w, height());
	}

	void drawRow(Painter paint, float x, float y, float w, float h) {
		float top = y + h;
		paint.serif(LABEL_TEXT, Palette.CREAM).draw(paint.batch, label, x + PAD, top - LABEL_DROP);
		paint.ui(DETAIL_TEXT, Palette.MUTED).draw(paint.batch, detail, x + PAD, top - DETAIL_DROP);
		drawControl(paint, x + w - PAD, y, h);
	}

	private static Rectangle pillArea(Painter paint, float right, float y, float h) {
		return paint.box(right - PILL_W, y + (h - PILL_H) / 2, PILL_W, PILL_H);
	}

	private static void pill(Painter paint, Rectangle area, String label, boolean lit) {
		paint.frame(lit ? paint.assets.button : paint.assets.buttonAlt, area.x, area.y, area.width, area.height);
		paint.textIn(paint.ui(PILL_TEXT, Palette.CREAM), label, area);
	}

	abstract void drawControl(Painter paint, float right, float y, float h);

	abstract void tap(float x, float y);

	boolean latches() {
		return false;
	}

	boolean grabs(float x, float y) {
		return false;
	}

	void dragTo(float x) {
	}

	boolean dividedBelow() {
		return true;
	}

	void shown() {
	}

	private static final class Volume extends OptionItem {
		private static final float TRACK_W = 200, KNOB = 26, STEPS = 10;
		private final Supplier<Float> level;
		private final Consumer<Float> set;
		private final Rectangle track = new Rectangle();

		Volume(String label, String detail, Supplier<Float> level, Consumer<Float> set) {
			super(label, detail);
			this.level = level;
			this.set = set;
		}

		@Override
		void drawControl(Painter paint, float right, float y, float h) {
			float x0 = right - TRACK_W, cy = y + h / 2, v = level.get(), knobX = x0 + v * TRACK_W;
			track.set(x0 - KNOB, y, TRACK_W + 2 * KNOB, h);
			paint.rect(x0, cy - 2, TRACK_W, 4, Palette.MUTED);
			paint.rect(x0, cy - 2, knobX - x0, 4, Palette.GOLD);
			paint.frame(v > 0 ? paint.assets.button : paint.assets.buttonOff, knobX - KNOB / 2, cy - KNOB / 2, KNOB, KNOB);
			paint.text(paint.ui(0.85f, Palette.MUTED), Numbers.text(Math.round(v * 100)), x0 - KNOB - 18, cy + 8, true);
		}

		@Override
		void tap(float x, float y) {
			if (track.contains(x, y)) {
				dragTo(x);
			}
		}

		@Override
		boolean grabs(float x, float y) {
			return track.contains(x, y);
		}

		@Override
		void dragTo(float x) {
			float v = Math.round(Math.max(0, Math.min(1, (x - (track.x + KNOB)) / TRACK_W)) * STEPS) / STEPS;
			if (v != level.get()) {
				set.accept(v);
			}
		}
	}

	private static final class Confirmed extends OptionItem {
		private final Runnable act;
		private boolean armed;

		Confirmed(String label, String detail, Runnable act) {
			super(label, detail);
			this.act = act;
		}

		@Override
		void drawControl(Painter paint, float right, float y, float h) {
			pill(paint, pillArea(paint, right, y, h), armed ? "Sure?" : "Reset", armed);
		}

		@Override
		void tap(float x, float y) {
			if (armed) {
				armed = false;
				act.run();
			} else {
				armed = true;
			}
		}

		@Override
		void shown() {
			armed = false;
		}
	}

	private static final class Copy extends OptionItem {
		private final Supplier<String> text;
		private boolean copied;

		Copy(String label, String detail, Supplier<String> text) {
			super(label, detail);
			this.text = text;
		}

		@Override
		void drawControl(Painter paint, float right, float y, float h) {
			pill(paint, pillArea(paint, right, y, h), copied ? "Copied" : "Copy", copied);
		}

		@Override
		void tap(float x, float y) {
			Gdx.app.getClipboard().setContents(text.get());
			copied = true;
		}

		@Override
		boolean latches() {
			return true;
		}

		@Override
		void shown() {
			copied = false;
		}
	}

	private static class Choice extends OptionItem {
		private final Supplier<String> value;
		private final BooleanSupplier lit;
		private final Runnable next;

		Choice(String label, String detail, Supplier<String> value, BooleanSupplier lit, Runnable next) {
			super(label, detail);
			this.value = value;
			this.lit = lit;
			this.next = next;
		}

		@Override
		void drawControl(Painter paint, float right, float y, float h) {
			boolean on = lit.getAsBoolean();
			Rectangle area = pillArea(paint, right, y, h);
			paint.frame(on ? paint.assets.button : paint.assets.buttonOff, area.x, area.y, area.width, area.height);
			paint.textIn(paint.ui(PILL_TEXT, on ? Palette.CREAM : Palette.MUTED), value.get(), area);
		}

		@Override
		void tap(float x, float y) {
			next.run();
		}

		@Override
		boolean latches() {
			return true;
		}
	}

	private static final class License extends OptionItem {
		private static final float TEXT_SIZE = 0.75f;
		private final String text;
		private final GlyphLayout layout = new GlyphLayout();
		private float laidWidth = -1;
		private boolean open;

		License(String label, String detail, String text) {
			super(label, detail);
			this.text = text;
		}

		@Override
		float height() {
			return open && laidWidth > 0 ? ROW_H + layout.height + PAD : ROW_H;
		}

		@Override
		void draw(Painter paint, float x, float y, float w) {
			float h = height(), row = y + h - ROW_H;
			bounds.set(x, y, w, h);
			drawRow(paint, x, row, w, ROW_H);
			if (!open) {
				return;
			}
			BitmapFont font = paint.ui(TEXT_SIZE, Palette.CREAM);
			if (laidWidth != w) {
				laidWidth = w;
				layout.setText(font, text, Palette.CREAM, w - 2 * PAD, Align.left, true);
			}
			font.draw(paint.batch, layout, x + PAD, row);
		}

		@Override
		void drawControl(Painter paint, float right, float y, float h) {
			pill(paint, pillArea(paint, right, y, h), open ? "Hide" : "License", open);
		}

		@Override
		void tap(float x, float y) {
			if (y >= bounds.y + bounds.height - ROW_H) {
				open = !open;
			}
		}

		@Override
		void shown() {
			open = false;
		}
	}
}
