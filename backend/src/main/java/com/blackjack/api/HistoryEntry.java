package com.blackjack.api;

import com.blackjack.game.Outcome;
import com.blackjack.history.GameRecord;
import java.time.Instant;

public record HistoryEntry(
		long id,
		String playerHand,
		int playerScore,
		String dealerHand,
		int dealerScore,
		Outcome outcome,
		int bet,
		int delta,
		int balance,
		Instant playedAt,
		Integer splitHand) {

	static HistoryEntry from(GameRecord r) {
		return new HistoryEntry(r.getId(), r.getPlayerHand(), r.getPlayerScore(), r.getDealerHand(),
				r.getDealerScore(), r.getOutcome(), r.getBet(), r.getDelta(), r.getBalance(), r.getPlayedAt(),
				r.getSplitHand());
	}
}
