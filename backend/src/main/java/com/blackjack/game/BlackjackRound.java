package com.blackjack.game;

/**
 * One hand of blackjack between the player and the dealer, using a single deck.
 * Dealer hits on 16 or less and stands on all 17s (including soft 17).
 */
public class BlackjackRound {

	public static final int DEALER_STANDS_ON = 17;

	private final Deck deck;
	private final int bet;
	private final Hand player = new Hand();
	private final Hand dealer = new Hand();
	private Outcome outcome;

	/** Deals two cards each (player, dealer, player, dealer) and settles naturals immediately. */
	public BlackjackRound(Deck deck, int bet) {
		if (bet <= 0) {
			throw new IllegalArgumentException("Bet must be positive");
		}
		this.deck = deck;
		this.bet = bet;
		player.add(deck.draw());
		dealer.add(deck.draw());
		player.add(deck.draw());
		dealer.add(deck.draw());

		if (player.isBlackjack() || dealer.isBlackjack()) {
			outcome = player.isBlackjack() && dealer.isBlackjack() ? Outcome.PUSH
					: player.isBlackjack() ? Outcome.BLACKJACK
					: Outcome.LOSS;
		}
	}

	/** Player takes a card. Busting ends the round; reaching 21 stands automatically. */
	public void hit() {
		requireInProgress();
		player.add(deck.draw());
		if (player.isBust()) {
			outcome = Outcome.LOSS;
		} else if (player.score() == 21) {
			stand();
		}
	}

	/** Player stands; the dealer draws to 17 and the round is settled. */
	public void stand() {
		requireInProgress();
		while (dealer.score() < DEALER_STANDS_ON) {
			dealer.add(deck.draw());
		}
		int p = player.score();
		int d = dealer.score();
		outcome = dealer.isBust() || p > d ? Outcome.WIN
				: p < d ? Outcome.LOSS
				: Outcome.PUSH;
	}

	public boolean isFinished() {
		return outcome != null;
	}

	/** The result, or null while the round is still in progress. */
	public Outcome outcome() {
		return outcome;
	}

	public int bet() {
		return bet;
	}

	public Hand player() {
		return player;
	}

	public Hand dealer() {
		return dealer;
	}

	private void requireInProgress() {
		if (isFinished()) {
			throw new GameStateException("This hand is already finished");
		}
	}
}
