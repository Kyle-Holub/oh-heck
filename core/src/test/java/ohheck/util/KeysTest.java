package ohheck.util;

import static org.junit.Assert.assertEquals;

import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import ohheck.campaign.Badge;
import ohheck.rules.Suit;

public class KeysTest {

	private final Locale usual = Locale.getDefault();

	@Before
	public void speakTurkish() {
		Locale.setDefault(new Locale("tr", "TR"));
	}

	@After
	public void speakAsBefore() {
		Locale.setDefault(usual);
	}

	@Test
	public void picturesKeepTheirFileNamesOnATurkishPhone() {
		assertEquals("first_duel", Keys.of(Badge.FIRST_DUEL));
		assertEquals("diamonds", Keys.of(Suit.DIAMONDS));
	}
}
