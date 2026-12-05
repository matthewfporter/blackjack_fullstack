package com.blackjack.game;

import java.util.List;

/** One player hand as the client sees it. outcome and delta are null until the round finishes. */
public record PlayerHandView(
		List<String> cards,
		int score,
		int bet,
		Outcome outcome,
		Integer delta) {

	static PlayerHandView of(PlayerHand hand, boolean finished) {
		return new PlayerHandView(hand.hand().cards().stream().map(Card::code).toList(),
				hand.hand().score(), hand.bet(),
				finished ? hand.outcome() : null,
				finished ? hand.delta() : null);
	}
}
