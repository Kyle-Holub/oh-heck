package ohheck.ui;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Rectangle;

import ohheck.anim.Ease;
import ohheck.anim.Tween;

/*
 * The tab column down the left of a menu screen, with the panel beside it for the chosen tab:
 * where both go, how the tabs look, and which one a tap picks. A screen may take a bar across the bottom of both,
 * which the panel then stops above. For a screen that clears them away,
 * leave slides the tabs off to the left, one after another, and the panel off to the right.
 */
public final class SideTabs {

	private static final float MAX_W = 940, MARGIN = 24, GAP = 18, W = 210, H = 50, TAB_GAP = 8;

	private static final Tween LEAVING = Tween.over(0.5f, Ease.SMOOTH);
	private static final float STAGGER = 0.04f;

	private final Painter paint;
	private final String[] names;
	private final List<Rectangle> areas = new ArrayList<Rectangle>();
	private int chosen;
	private float leavingFor;

	public SideTabs(Painter paint, String[] names) {
		this.paint = paint;
		this.names = names;
		for (int i = 0; i < names.length; i++) {
			areas.add(new Rectangle());
		}
	}

	public int chosen() {
		return chosen;
	}

	public void choose(int tab) {
		chosen = tab;
	}

	public void leave(float leavingFor) {
		this.leavingFor = leavingFor;
	}

	public int tabAt(float x, float y) {
		for (int i = 0; i < areas.size(); i++) {
			if (areas.get(i).contains(x, y)) {
				return i;
			}
		}
		return -1;
	}

	public Rectangle footer(Rectangle area, Rectangle panel, float height) {
		float left = areas.get(0).x;
		area.set(left, MARGIN, panel.x + panel.width - left, height);
		panel.y += height + GAP;
		panel.height -= height + GAP;
		return area;
	}

	public void draw(float w, float h, Rectangle panel) {
		float width = Math.min(MAX_W, w - 2 * MARGIN), left = (w - width) / 2;
		float top = h - MenuChrome.HEADER_H - GAP;
		panel.set(left + W + GAP + w * LEAVING.progress(leavingFor), MARGIN, width - W - GAP, top - MARGIN);
		float y = top;
		for (int i = 0; i < names.length; i++) {
			Rectangle tab = areas.get(i).set(left - (left + W) * LEAVING.progress(leavingFor - i * STAGGER), y - H, W, H);
			boolean on = i == chosen;
			paint.frame(on ? paint.assets.button : paint.assets.buttonAlt, tab.x, tab.y, tab.width, tab.height);
			BitmapFont f = paint.serif(1.3f, on ? Palette.CREAM : Palette.MUTED);
			paint.textIn(f, names[i], tab);
			y -= H + TAB_GAP;
		}
	}
}
