package ohheck.table;

/* What a placard shows. */
public final class SeatState {

	static final int NO_BID = ohheck.rules.Match.NO_BID, NO_BAGS = -1;

	String name = "";
	int score, bid = NO_BID, won, handSize = 1, bags = NO_BAGS;
	boolean turn, dealer;
	boolean plain, cracked;
	float pulse, gilt, stamp, flip = 1;

	public SeatState reset() {
		name = "";
		score = won = 0;
		bid = NO_BID;
		handSize = 1;
		bags = NO_BAGS;
		turn = dealer = plain = cracked = false;
		pulse = gilt = stamp = 0;
		flip = 1;
		return this;
	}

	public SeatState named(String n) {
		name = n;
		return this;
	}

	public SeatState score(int points) {
		score = points;
		return this;
	}

	public SeatState bid(int b) {
		bid = b;
		return this;
	}

	public SeatState won(int tricks) {
		won = tricks;
		return this;
	}

	public SeatState cards(int n) {
		handSize = n;
		return this;
	}

	public SeatState bags(int count) {
		bags = count;
		return this;
	}

	public SeatState turn(boolean t) {
		turn = t;
		return this;
	}

	public SeatState dealer(boolean d) {
		dealer = d;
		return this;
	}

	public SeatState accents(float pulse, float gilt, boolean cracked) {
		this.pulse = pulse;
		this.gilt = gilt;
		this.cracked = cracked;
		return this;
	}

	public SeatState appear(float stamp, float flip) {
		this.stamp = stamp;
		this.flip = flip;
		return this;
	}

	public SeatState plain(boolean p) {
		plain = p;
		return this;
	}

	boolean showsBags() {
		return bags != NO_BAGS;
	}

	boolean hasBid() {
		return bid != NO_BID;
	}

	boolean waiting() {
		return !hasBid() && !plain;
	}
}
