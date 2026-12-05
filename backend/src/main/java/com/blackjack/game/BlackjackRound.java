package com.blackjack.game;

import java.util.ArrayList;
import java.util.List;

/**
 * One round of blackjack between the player and the dealer, using a single deck.
 * Dealer hits on 16 or less and stands on all 17s (including soft 17).
 *
 * <p>The player starts with one hand and may split an initial pair of equal-value cards
 * into two hands (no re-splitting). Hands are played in order; the dealer plays once
 * after every hand is done.
 */
public class BlackjackRound {

	public static final int DEALER_STANDS_ON = 17;

	private final Deck deck;
	private final int bet;
	private final List<PlayerHand> hands = new ArrayList<>();
	private final Hand dealer = new Hand();
	private int activeIndex;
	private boolean finished;

	/** Deals two cards each (player, dealer, player, dealer) and settles naturals immediately. */
	public BlackjackRound(Deck deck, int bet) {
		if (bet <= 0) {
			throw new IllegalArgumentException("Bet must be positive");
		}
		this.deck = deck;
		this.bet = bet;
		Hand player = new Hand();
		hands.add(new PlayerHand(player, bet, false));
		player.add(deck.draw());
		dealer.add(deck.draw());
		player.add(deck.draw());
		dealer.add(deck.draw());

		if (player.isBlackjack() || dealer.isBlackjack()) {
			hands.getFirst().settle(player.isBlackjack() && dealer.isBlackjack() ? Outcome.PUSH
					: player.isBlackjack() ? Outcome.BLACKJACK
					: Outcome.LOSS);
			finished = true;
		}
	}

	/** Player takes a card on the active hand. Busting or reaching 21 moves on to the next hand. */
	public void hit() {
		requireInProgress();
		Hand hand = active().hand();
		hand.add(deck.draw());
		if (hand.isBust()) {
			active().settle(Outcome.LOSS);
			advance();
		} else if (hand.score() == 21) {
			advance();
		}
	}

	/** Player stands on the active hand; after the last hand the dealer plays and the round is settled. */
	public void stand() {
		requireInProgress();
		advance();
	}

	/**
	 * True when the player may split: the round is in progress, there has been no split yet,
	 * and the hand is the initial two cards of equal blackjack value (e.g. 8-8, K-K, 10-K, A-A).
	 */
	public boolean canSplit() {
		if (finished || hands.size() != 1) {
			return false;
		}
		List<Card> cards = hands.getFirst().hand().cards();
		return cards.size() == 2 && cards.get(0).rank().value() == cards.get(1).rank().value();
	}

	/**
	 * Splits the initial pair into two hands, each carrying the original bet. Hand 1 receives its
	 * second card first, then hand 2. Split aces get one card each and the round settles at once.
	 */
	public void split() {
		requireInProgress();
		if (!canSplit()) {
			throw new GameStateException("This hand cannot be split");
		}
		List<Card> pair = hands.getFirst().hand().cards();
		Hand first = new Hand(pair.get(0));
		Hand second = new Hand(pair.get(1));
		first.add(deck.draw());
		second.add(deck.draw());
		hands.clear();
		hands.add(new PlayerHand(first, bet, true));
		hands.add(new PlayerHand(second, bet, true));
		activeIndex = 0;

		if (pair.get(0).rank() == Rank.ACE) {
			finishRound();
		} else if (first.score() == 21) {
			advance();
		}
	}

	/** Moves to the next unfinished hand (skipping hands already at 21), or finishes the round. */
	private void advance() {
		activeIndex++;
		while (activeIndex < hands.size() && hands.get(activeIndex).hand().score() == 21) {
			activeIndex++;
		}
		if (activeIndex >= hands.size()) {
			finishRound();
		}
	}

	/** Dealer draws to 17 unless every hand busted, then each unsettled hand is settled. */
	private void finishRound() {
		boolean anyLive = hands.stream().anyMatch(h -> !h.hand().isBust());
		if (anyLive) {
			while (dealer.score() < DEALER_STANDS_ON) {
				dealer.add(deck.draw());
			}
		}
		int d = dealer.score();
		for (PlayerHand h : hands) {
			if (h.outcome() != null) {
				continue;
			}
			int p = h.hand().score();
			h.settle(h.hand().isBust() ? Outcome.LOSS
					: dealer.isBust() || p > d ? Outcome.WIN
					: p < d ? Outcome.LOSS
					: Outcome.PUSH);
		}
		finished = true;
	}

	public boolean isFinished() {
		return finished;
	}

	public boolean isSplit() {
		return hands.size() > 1;
	}

	/**
	 * The result of an unsplit round, or null while in progress. Always null for a split round;
	 * use {@link #hands()} for per-hand outcomes.
	 */
	public Outcome outcome() {
		return isSplit() ? null : hands.getFirst().outcome();
	}

	/** Net change to the balance across all hands, or null while in progress. */
	public Integer totalDelta() {
		if (!finished) {
			return null;
		}
		return hands.stream().mapToInt(PlayerHand::delta).sum();
	}

	/** The original per-hand bet. */
	public int bet() {
		return bet;
	}

	/** The active hand while in progress; the first hand once finished. */
	public Hand player() {
		return finished ? hands.getFirst().hand() : active().hand();
	}

	public List<PlayerHand> hands() {
		return List.copyOf(hands);
	}

	/** 0-based index of the hand being played. Only meaningful while in progress. */
	public int activeIndex() {
		return activeIndex;
	}

	public Hand dealer() {
		return dealer;
	}

	private PlayerHand active() {
		return hands.get(activeIndex);
	}

	private void requireInProgress() {
		if (isFinished()) {
			throw new GameStateException("This hand is already finished");
		}
	}
}
