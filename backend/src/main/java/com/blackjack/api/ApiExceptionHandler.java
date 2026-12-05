package com.blackjack.api;

import com.blackjack.game.GameStateException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

	/** e.g. hitting when no hand is in progress, or starting while one is. */
	@ExceptionHandler(GameStateException.class)
	public ProblemDetail gameState(GameStateException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
	}
}
