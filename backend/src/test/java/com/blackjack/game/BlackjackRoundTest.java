package com.blackjack.game;

import static com.blackjack.game.Cards.deck;
import static com.blackjack.game.Rank.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;

/** Deal order: player, dealer, player, dealer, then further draws in order. */
class BlackjackRoundTest {

	@Test
	void dealerHitsOnSixteen() {
		// player 10+8=18, dealer 10+6=16, dealer draws 5 -> 21
		BlackjackRound round = new BlackjackRound(deck(TEN, TEN, EIGHT, SIX, FIVE), 10);
		round.stand();
		assertThat(round.dealer().score()).isEqualTo(21);
		assertThat(round.outcome()).isEqualTo(Outcome.LOSS);
	}

	@Test
	void dealerStandsOnHardSeventeen() {
		// player 10+8=18, dealer 10+7=17
		BlackjackRound round = new BlackjackRound(deck(TEN, TEN, EIGHT, SEVEN, FIVE), 10);
		round.stand();
		assertThat(round.dealer().cards()).hasSize(2);
		assertThat(round.outcome()).isEqualTo(Outcome.WIN);
	}

	@Test
	void dealerStandsOnSoftSeventeen() {
		// player 10+7=17, dealer A+6 = soft 17
		BlackjackRound round = new BlackjackRound(deck(TEN, ACE, SEVEN, SIX, FIVE), 10);
		round.stand();
		assertThat(round.dealer().cards()).hasSize(2);
		assertThat(round.outcome()).isEqualTo(Outcome.PUSH);
	}

	@Test
	void dealerBustMeansPlayerWins() {
		// player 10+2=12, dealer 10+6=16, dealer draws K -> 26
		BlackjackRound round = new BlackjackRound(deck(TEN, TEN, TWO, SIX, KING), 10);
		round.stand();
		assertThat(round.dealer().isBust()).isTrue();
		assertThat(round.outcome()).isEqualTo(Outcome.WIN);
	}

	@Test
	void playerBustEndsHandAsLoss() {
		// player 10+6=16, dealer 10+7, player hits K -> 26
		BlackjackRound round = new BlackjackRound(deck(TEN, TEN, SIX, SEVEN, KING), 10);
		round.hit();
		assertThat(round.isFinished()).isTrue();
		assertThat(round.outcome()).isEqualTo(Outcome.LOSS);
		assertThatThrownBy(round::hit).isInstanceOf(GameStateException.class);
	}

	@Test
	void hittingToTwentyOneStandsAutomatically() {
		// player 10+6=16, dealer 10+7=17, player hits 5 -> 21
		BlackjackRound round = new BlackjackRound(deck(TEN, TEN, SIX, SEVEN, FIVE), 10);
		round.hit();
		assertThat(round.outcome()).isEqualTo(Outcome.WIN);
	}

	@Test
	void playerNaturalPaysThreeToTwo() {
		BlackjackRound round = new BlackjackRound(deck(ACE, TEN, KING, NINE), 10);
		assertThat(round.outcome()).isEqualTo(Outcome.BLACKJACK);
		assertThat(round.outcome().delta(round.bet())).isEqualTo(15);
	}

	@Test
	void dealerNaturalBeatsPlayerImmediately() {
		BlackjackRound round = new BlackjackRound(deck(TEN, ACE, NINE, KING), 10);
		assertThat(round.outcome()).isEqualTo(Outcome.LOSS);
	}

	@Test
	void bothNaturalsPush() {
		BlackjackRound round = new BlackjackRound(deck(ACE, ACE, KING, QUEEN), 10);
		assertThat(round.outcome()).isEqualTo(Outcome.PUSH);
	}

	@Test
	void shuffledDeckHasFiftyTwoUniqueCards() {
		Deck d = Deck.shuffled(RandomGenerator.of("L64X128MixRandom"));
		var seen = new java.util.HashSet<Card>();
		while (d.remaining() > 0) {
			seen.add(d.draw());
		}
		assertThat(seen).hasSize(52);
	}
}
