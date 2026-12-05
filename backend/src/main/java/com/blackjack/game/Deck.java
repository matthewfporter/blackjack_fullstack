package com.blackjack.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.random.RandomGenerator;

/** A single 52-card deck, shuffled once on creation. */
public class Deck {

	private final Deque<Card> cards;

	/** A fresh 52-card deck shuffled with the given random source. */
	public static Deck shuffled(RandomGenerator random) {
		List<Card> all = new ArrayList<>(52);
		for (Suit suit : Suit.values()) {
			for (Rank rank : Rank.values()) {
				all.add(new Card(rank, suit));
			}
		}
		Collections.shuffle(all, random);
		return new Deck(all);
	}

	/** A deck that deals the given cards in order (first element is dealt first). */
	public static Deck stacked(List<Card> cardsInDealOrder) {
		return new Deck(cardsInDealOrder);
	}

	private Deck(List<Card> cardsInDealOrder) {
		this.cards = new ArrayDeque<>(cardsInDealOrder);
	}

	public Card draw() {
		Card card = cards.pollFirst();
		if (card == null) {
			throw new IllegalStateException("Deck is empty");
		}
		return card;
	}

	public int remaining() {
		return cards.size();
	}
}
