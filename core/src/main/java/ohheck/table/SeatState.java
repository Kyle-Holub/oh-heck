package ohheck.table;

import ohheck.rules.Match;

/* What a placard shows. */
public final class SeatState {

	static final int NO_BID = Match.NO_BID, NO_BAGS = -1;
	private static final float LONG = 99;

	String name = "";
	int score, bid = NO_BID, won, handSize = 1, bags = NO_BAGS;
	boolean turn, dealer;
	boolean plain, cracked, level, slammed;
	float pulse, gilt, stamp, flip = 1;
	float sinceLanded = LONG, sinceStruck = LONG, sinceShone = LONG;

	public SeatState reset() {
		name = "";
		score = won = 0;
		bid = NO_BID;
		handSize = 1;
		bags = NO_BAGS;
		turn = dealer = plain = cracked = level = slammed = false;
		pulse = gilt = stamp = 0;
		flip = 1;
		sinceLanded = sinceStruck = sinceShone = LONG;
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

	SeatState landed(float since, boolean level, boolean slammed) {
		sinceLanded = since;
		this.level = level;
		this.slammed = slammed;
		return this;
	}

	SeatState struck(float since) {
		sinceStruck = since;
		return this;
	}

	SeatState shone(float since) {
		sinceShone = since;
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
