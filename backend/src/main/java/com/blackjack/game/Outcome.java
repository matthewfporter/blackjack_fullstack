package com.blackjack.game;

public enum Outcome {
	/** Player wins, paid 1:1. */
	WIN,
	/** Player loses the bet. */
	LOSS,
	/** Tie, bet returned. */
	PUSH,
	/** Player natural blackjack, paid 3:2. */
	BLACKJACK;

	/** Net change to the player's balance for a hand with the given bet. */
	public int delta(int bet) {
		return switch (this) {
			case WIN -> bet;
			case LOSS -> -bet;
			case PUSH -> 0;
			case BLACKJACK -> bet * 3 / 2; // rounds down for odd bets
		};
	}
}
