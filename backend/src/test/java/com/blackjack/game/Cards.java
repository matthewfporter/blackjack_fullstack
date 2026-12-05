package com.blackjack.game;

import java.util.Arrays;
import java.util.List;

/** Test helpers: build cards from ranks; suit doesn't matter for scoring. */
final class Cards {

	private Cards() {
	}

	static Card c(Rank rank) {
		return new Card(rank, Suit.SPADES);
	}

	static Hand hand(Rank... ranks) {
		return new Hand(Arrays.stream(ranks).map(Cards::c).toArray(Card[]::new));
	}

	/** Deck dealing these ranks in order: player, dealer, player, dealer, then draws. */
	static Deck deck(Rank... ranks) {
		return Deck.stacked(List.of(Arrays.stream(ranks).map(Cards::c).toArray(Card[]::new)));
	}
}
