package com.blackjack.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.blackjack.game.GameService;
import com.blackjack.game.GameStateException;
import com.blackjack.game.GameView;
import com.blackjack.game.PlayerHandView;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GameController.class)
class GameControllerTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private GameService game;

	@Test
	void splitReturnsGameViewWithPlayerHands() throws Exception {
		GameView view = new GameView(GameView.Status.IN_PROGRESS, List.of("8S", "3H"), 11,
				List.of("10D", GameView.HIDDEN_CARD), 10, null, 10, null, 990, false,
				List.of(new PlayerHandView(List.of("8S", "3H"), 11, 10, null, null),
						new PlayerHandView(List.of("8C", "2D"), 10, 10, null, null)),
				0);
		when(game.split()).thenReturn(view);

		mvc.perform(post("/api/game/split"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.canSplit").value(false))
				.andExpect(jsonPath("$.activeHand").value(0))
				.andExpect(jsonPath("$.dealerCards[1]").value("??"))
				.andExpect(jsonPath("$.playerHands.length()").value(2))
				.andExpect(jsonPath("$.playerHands[1].cards[0]").value("8C"))
				.andExpect(jsonPath("$.playerHands[1].score").value(10))
				.andExpect(jsonPath("$.playerHands[1].bet").value(10))
				.andExpect(jsonPath("$.playerHands[1].outcome").isEmpty())
				.andExpect(jsonPath("$.playerHands[1].delta").isEmpty());
	}

	@Test
	void illegalSplitIsConflict() throws Exception {
		when(game.split()).thenThrow(new GameStateException("This hand cannot be split"));

		mvc.perform(post("/api/game/split"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("This hand cannot be split"));
	}
}
