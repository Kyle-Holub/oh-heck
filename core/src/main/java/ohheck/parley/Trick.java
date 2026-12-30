package ohheck.parley;

import ohheck.rules.Card;

/* A finished trick of a parley: the house's card, what each of you played to it, who led and who took it (NOBODY if the house did). */
public record Trick(Card house, Card yours, Card his, int leader, int taker) {
}
