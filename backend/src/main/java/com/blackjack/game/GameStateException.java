package com.blackjack.game;

/** An action was attempted that isn't valid in the current game state. */
public class GameStateException extends RuntimeException {

	public GameStateException(String message) {
		super(message);
	}
}
