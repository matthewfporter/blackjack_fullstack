package com.blackjack.game;

import java.util.List;

/**
 * What the client sees of a hand. While the hand is in progress the dealer's second
 * (hole) card is hidden as "??" and dealerScore counts only the visible card.
 */
public record GameView(
		Status status,
		List<String> playerCards,
		int playerScore,
		List<String> dealerCards,
		int dealerScore,
		Outcome outcome,
		int bet,
		Integer delta,
		int balance) {

	public enum Status { IN_PROGRESS, FINISHED }

	public static final String HIDDEN_CARD = "??";

	static GameView of(BlackjackRound round, Integer delta, int balance) {
		List<String> player = round.player().cards().stream().map(Card::code).toList();
		if (round.isFinished()) {
			Hand dealer = round.dealer();
			return new GameView(Status.FINISHED, player, round.player().score(),
					dealer.cards().stream().map(Card::code).toList(), dealer.score(),
					round.outcome(), round.bet(), delta, balance);
		}
		Card upCard = round.dealer().cards().getFirst();
		return new GameView(Status.IN_PROGRESS, player, round.player().score(),
				List.of(upCard.code(), HIDDEN_CARD), new Hand(upCard).score(),
				null, round.bet(), null, balance);
	}
}
