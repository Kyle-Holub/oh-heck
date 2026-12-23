package ohheck.table;

import ohheck.rules.Card;

/* One card on the table: its sprite, and how it is to be drawn. */
final class TableCard {

	enum Layer {
		FAN, HAND, TRICK, DEALING, HELD;

		boolean castsShadow() {
			return this != FAN;
		}

		boolean glints(boolean trumpFaceUp) {
			return this == HAND ? trumpFaceUp : this == TRICK || this == HELD;
		}
	}

	final CardSprite sprite;
	Layer layer;
	int order;
	float glintW;
	boolean seen, dim, cuts;

	TableCard(Card card) {
		sprite = new CardSprite(card);
	}
}
