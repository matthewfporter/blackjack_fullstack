package com.blackjack.game;

/**
 * One of the player's hands in a round: its cards, the bet riding on it and, once settled,
 * its outcome. A hand created by a split can never be a natural blackjack.
 */
public class PlayerHand {

	private final Hand hand;
	private final int bet;
	private final boolean fromSplit;
	private Outcome outcome;

	PlayerHand(Hand hand, int bet, boolean fromSplit) {
		this.hand = hand;
		this.bet = bet;
		this.fromSplit = fromSplit;
	}

	public Hand hand() {
		return hand;
	}

	public int bet() {
		return bet;
	}

	/** True when this hand was created by splitting a pair. */
	public boolean fromSplit() {
		return fromSplit;
	}

	/** The result, or null until the round is settled. */
	public Outcome outcome() {
		return outcome;
	}

	/** Net change to the balance for this hand, or null until settled. */
	public Integer delta() {
		return outcome == null ? null : outcome.delta(bet);
	}

	void settle(Outcome outcome) {
		this.outcome = outcome;
	}
}
