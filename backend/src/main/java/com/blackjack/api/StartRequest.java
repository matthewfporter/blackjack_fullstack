package com.blackjack.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;

/** Body for POST /api/game/start. bet defaults to 10 when omitted. */
public record StartRequest(@Positive @Max(1_000_000) Integer bet) {

	public static final int DEFAULT_BET = 10;

	public int betOrDefault() {
		return bet == null ? DEFAULT_BET : bet;
	}
}
