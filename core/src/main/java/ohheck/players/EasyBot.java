package ohheck.players;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ohheck.rules.Card;
import ohheck.rules.TableView;

/*
 * A Normal player that loses count, misjudges its bid now and then, and plays loosely: often
 * another card that does the same job (another winner, another loser), never a careless one.
 * A misjudged bid stays believable (see Bot), and one that would fall to zero beside a strong trump overshoots instead. A poised player, a champion in their own games,
 * never misjudges a bid.
 */
final class EasyBot implements Bot {

	private static final double BID_SLIP = 0.8, LOOSE_PLAY = 0.5;
	static final int TRICKS_REMEMBERED = 0;

	private final NormalBot normal = new NormalBot();
	private final Random rng;
	private final boolean poised;

	EasyBot(Random rng, boolean poised) {
		this.rng = rng;
		this.poised = poised;
	}

	@Override
	public int chooseBid(TableView v) {
		int b = normal.chooseBid(v);
		if (rng.nextDouble() < BID_SLIP && !poised) {
			int off = b + (rng.nextBoolean() ? 1 : -1);
			if (off == 0 && Bot.holdsAStrongTrump(v)) {
				off = b + 1;
			}
			if (off >= 0 && off <= v.handSize() && v.isLegalBid(off) && Bot.believable(v, off)) {
				return Bot.neverZeroWithAStrongTrump(v, off);
			}
		}
		return b;
	}

	@Override
	public Card choosePlay(TableView v) {
		TableView remembered = v.forgetting(TRICKS_REMEMBERED);
		Card card = normal.choosePlay(remembered);
		if (rng.nextDouble() >= LOOSE_PLAY || NormalBot.isSure(remembered, card)) {
			return card;
		}
		List<Card> alike = alike(remembered, card);
		return alike.get(rng.nextInt(alike.size()));
	}

	static List<Card> alike(TableView v, Card chosen) {
		List<Card> alike = new ArrayList<Card>();
		for (Card c : v.legalPlays()) {
			if (sameJob(v, c, chosen)) {
				alike.add(c);
			}
		}
		return alike;
	}

	private static boolean sameJob(TableView v, Card c, Card chosen) {
		if (v.trick().isEmpty()) {
			boolean wantsTricks = v.need() > 0;
			return wantsTricks ? c.rank().strength() >= chosen.rank().strength()
					: c.rank().strength() <= chosen.rank().strength();
		}
		return winsNow(v, c) == winsNow(v, chosen);
	}

	static boolean winsNow(TableView v, Card c) {
		Card winning = v.trick().get(v.rules().trickWinner(v.trick(), v.trump()));
		return v.rules().beats(c, winning, v.trump());
	}
}
