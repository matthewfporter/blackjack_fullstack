package com.blackjack.api;

import com.blackjack.game.GameService;
import com.blackjack.game.GameView;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/game")
public class GameController {

	private final GameService game;

	public GameController(GameService game) {
		this.game = game;
	}

	/** Deals a new hand. Body is optional: {"bet": 25}. */
	@PostMapping("/start")
	public GameView start(@Valid @RequestBody(required = false) StartRequest request) {
		int bet = request == null ? StartRequest.DEFAULT_BET : request.betOrDefault();
		return game.start(bet);
	}

	@PostMapping("/hit")
	public GameView hit() {
		return game.hit();
	}

	@PostMapping("/stand")
	public GameView stand() {
		return game.stand();
	}

	/** Splits an initial pair into two hands. 409 if no hand is in progress or it can't be split. */
	@PostMapping("/split")
	public GameView split() {
		return game.split();
	}

	/** Completed hands, most recent first. */
	@GetMapping("/history")
	public List<HistoryEntry> history() {
		return game.history().stream().map(HistoryEntry::from).toList();
	}
}
