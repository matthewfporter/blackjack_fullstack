package com.blackjack.game;

import static com.blackjack.game.Cards.deck;
import static com.blackjack.game.Rank.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blackjack.history.GameRecord;
import com.blackjack.history.GameRecordRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class GameServiceTest {

	private GameRecordRepository records;

	@BeforeEach
	void setUp() {
		records = mock(GameRecordRepository.class);
		when(records.findFirstByOrderByIdDesc()).thenReturn(Optional.empty());
	}

	private GameService serviceDealing(Deck deck) {
		return new GameService(records, 1000, () -> deck);
	}

	@Test
	void splitRoundSavesOneRecordPerHandWithRunningBalance() {
		// 9-9 split: hand 1 = 9+10 = 19 (WIN), hand 2 = 9+8 = 17 (LOSS) vs dealer 10+8 = 18; bet 25
		GameService game = serviceDealing(deck(NINE, TEN, NINE, EIGHT, TEN, EIGHT));
		game.start(25);
		GameView view = game.split();
		assertThat(view.status()).isEqualTo(GameView.Status.IN_PROGRESS);
		assertThat(view.activeHand()).isZero();
		verify(records, never()).save(any());

		game.stand();
		view = game.stand();

		ArgumentCaptor<GameRecord> saved = ArgumentCaptor.forClass(GameRecord.class);
		verify(records, org.mockito.Mockito.times(2)).save(saved.capture());
		List<GameRecord> rows = saved.getAllValues();
		assertThat(rows).extracting(GameRecord::getSplitHand).containsExactly(1, 2);
		assertThat(rows).extracting(GameRecord::getPlayerHand).containsExactly("9S 10S", "9S 8S");
		assertThat(rows).extracting(GameRecord::getOutcome).containsExactly(Outcome.WIN, Outcome.LOSS);
		assertThat(rows).extracting(GameRecord::getDelta).containsExactly(25, -25);
		assertThat(rows).extracting(GameRecord::getBalance).containsExactly(1025, 1000);
		assertThat(rows).extracting(GameRecord::getDealerHand).containsOnly("10S 8S");
		assertThat(rows).extracting(GameRecord::getBet).containsOnly(25);

		assertThat(view.status()).isEqualTo(GameView.Status.FINISHED);
		assertThat(view.delta()).isZero();
		assertThat(view.balance()).isEqualTo(1000);
		assertThat(view.outcome()).isNull();
	}

	@Test
	void unsplitRoundSavesOneRecordWithoutSplitHand() {
		GameService game = serviceDealing(deck(TEN, TEN, EIGHT, SEVEN));
		game.start(10);
		GameView view = game.stand();

		ArgumentCaptor<GameRecord> saved = ArgumentCaptor.forClass(GameRecord.class);
		verify(records).save(saved.capture());
		assertThat(saved.getValue().getSplitHand()).isNull();
		assertThat(saved.getValue().getBalance()).isEqualTo(1010);
		assertThat(view.outcome()).isEqualTo(Outcome.WIN);
		assertThat(view.playerHands()).hasSize(1);
	}

	@Test
	void splitWithoutHandInProgressIsRejected() {
		GameService game = serviceDealing(deck(TEN, TEN, EIGHT, SEVEN));
		assertThatThrownBy(game::split).isInstanceOf(GameStateException.class);
	}
}
