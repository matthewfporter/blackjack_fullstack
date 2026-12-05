package com.blackjack.game;

public record Card(Rank rank, Suit suit) {

	/** Compact code such as "AS" (ace of spades) or "10H" (ten of hearts). */
	public String code() {
		return rank.label() + suit.symbol();
	}

	@Override
	public String toString() {
		return code();
	}
}
