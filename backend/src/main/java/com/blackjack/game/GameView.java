package com.blackjack.game;

import java.util.List;

/**
 * What the client sees of a round. While the round is in progress the dealer's second
 * (hole) card is hidden as "??" and dealerScore counts only the visible card.
 *
 * <p>playerCards/playerScore describe the active hand while in progress and the first hand
 * once finished. outcome is null for split rounds (see playerHands); delta is the net for
 * all hands; bet is the original per-hand bet. activeHand is null once finished.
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
		int balance,
		boolean canSplit,
		List<PlayerHandView> playerHands,
		Integer activeHand) {

	public enum Status { IN_PROGRESS, FINISHED }

	public static final String HIDDEN_CARD = "??";

	static GameView of(BlackjackRound round, Integer delta, int balance) {
		boolean finished = round.isFinished();
		List<String> player = round.player().cards().stream().map(Card::code).toList();
		List<PlayerHandView> hands = round.hands().stream()
				.map(h -> PlayerHandView.of(h, finished))
				.toList();
		if (finished) {
			Hand dealer = round.dealer();
			return new GameView(Status.FINISHED, player, round.player().score(),
					dealer.cards().stream().map(Card::code).toList(), dealer.score(),
					round.outcome(), round.bet(), delta, balance,
					false, hands, null);
		}
		Card upCard = round.dealer().cards().getFirst();
		return new GameView(Status.IN_PROGRESS, player, round.player().score(),
				List.of(upCard.code(), HIDDEN_CARD), new Hand(upCard).score(),
				null, round.bet(), null, balance,
				round.canSplit(), hands, round.activeIndex());
	}
}
