package com.blackjack.game;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class Hand {

	private final List<Card> cards = new ArrayList<>();

	public Hand(Card... initial) {
		cards.addAll(List.of(initial));
	}

	public void add(Card card) {
		cards.add(card);
	}

	public List<Card> cards() {
		return List.copyOf(cards);
	}

	/**
	 * Best blackjack total: aces count 1, and one ace is counted as 11 instead
	 * when that keeps the total at 21 or under. (Two aces at 11 would always bust.)
	 */
	public int score() {
		int hard = hardTotal();
		return hasAce() && hard + 10 <= 21 ? hard + 10 : hard;
	}

	/** True when an ace is currently being counted as 11. */
	public boolean isSoft() {
		return hasAce() && hardTotal() + 10 <= 21;
	}

	/** Exactly two cards totalling 21. */
	public boolean isBlackjack() {
		return cards.size() == 2 && score() == 21;
	}

	public boolean isBust() {
		return score() > 21;
	}

	private int hardTotal() {
		return cards.stream().mapToInt(c -> c.rank().value()).sum();
	}

	private boolean hasAce() {
		return cards.stream().anyMatch(c -> c.rank() == Rank.ACE);
	}

	@Override
	public String toString() {
		return cards.stream().map(Card::code).collect(Collectors.joining(" "));
	}
}
