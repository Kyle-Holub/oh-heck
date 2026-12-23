package ohheck.anim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GlideTest {

	@Test
	public void turningBackHalfwayStartsFromWhereItIs() {
		Glide g = new Glide(Tween.over(1, Ease.LINEAR), 0);
		assertTrue(g.done());
		g.send(1);
		g.update(0.5f);
		assertEquals(0.5f, g.value(), 0.001f);
		g.send(0);
		assertEquals(0.5f, g.value(), 0.001f);
		assertEquals(0, g.target(), 0);
		assertFalse(g.done());
		g.update(1);
		assertTrue(g.done());
		assertEquals(0, g.value(), 0);
	}
}
