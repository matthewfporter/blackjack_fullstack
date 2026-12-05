package com.blackjack.game;

import static com.blackjack.game.Cards.deck;
import static com.blackjack.game.Rank.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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

	// ---- split ----

	@ParameterizedTest
	@CsvSource({"EIGHT, EIGHT", "KING, KING", "TEN, KING", "JACK, QUEEN", "ACE, ACE"})
	void canSplitEqualValuePairs(Rank first, Rank second) {
		BlackjackRound round = new BlackjackRound(deck(first, SEVEN, second, TEN), 10);
		assertThat(round.canSplit()).isTrue();
	}

	@Test
	void cannotSplitUnequalValues() {
		BlackjackRound round = new BlackjackRound(deck(NINE, SEVEN, TEN, TEN), 10);
		assertThat(round.canSplit()).isFalse();
		assertThatThrownBy(round::split).isInstanceOf(GameStateException.class);
	}

	@Test
	void cannotSplitAfterHit() {
		// player 2+2, hits 3 -> 7
		BlackjackRound round = new BlackjackRound(deck(TWO, SEVEN, TWO, TEN, THREE), 10);
		round.hit();
		assertThat(round.canSplit()).isFalse();
		assertThatThrownBy(round::split).isInstanceOf(GameStateException.class);
	}

	@Test
	void cannotSplitWhenNaturalSettled() {
		// dealer natural, player 8-8
		BlackjackRound round = new BlackjackRound(deck(EIGHT, ACE, EIGHT, KING), 10);
		assertThat(round.isFinished()).isTrue();
		assertThat(round.canSplit()).isFalse();
		assertThatThrownBy(round::split).isInstanceOf(GameStateException.class);
	}

	@Test
	void cannotSplitWhenFinished() {
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, SEVEN), 10);
		round.stand();
		assertThat(round.canSplit()).isFalse();
		assertThatThrownBy(round::split).isInstanceOf(GameStateException.class);
	}

	@Test
	void splitDealsSecondCardToHandOneThenHandTwo() {
		// player 8+8, dealer 10+7; draws: 3 -> hand 1, 2 -> hand 2
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, SEVEN, THREE, TWO), 10);
		round.split();
		List<PlayerHand> hands = round.hands();
		assertThat(hands).hasSize(2);
		assertThat(hands.get(0).hand().cards()).extracting(Card::rank).containsExactly(EIGHT, THREE);
		assertThat(hands.get(1).hand().cards()).extracting(Card::rank).containsExactly(EIGHT, TWO);
		assertThat(hands).allSatisfy(h -> {
			assertThat(h.bet()).isEqualTo(10);
			assertThat(h.fromSplit()).isTrue();
			assertThat(h.outcome()).isNull();
		});
		assertThat(round.activeIndex()).isZero();
		assertThat(round.player().score()).isEqualTo(11);
		assertThat(round.isFinished()).isFalse();
	}

	@Test
	void noResplit() {
		// 8-8 split, hand 1 gets another 8
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, SEVEN, EIGHT, TWO), 10);
		round.split();
		assertThat(round.canSplit()).isFalse();
		assertThatThrownBy(round::split).isInstanceOf(GameStateException.class);
	}

	@Test
	void standingOnHandOneAdvancesToHandTwo() {
		// 8-8 split: hand 1 = 8+10 = 18, hand 2 = 8+9 = 17; dealer 10+7
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, SEVEN, TEN, NINE), 10);
		round.split();
		round.stand();
		assertThat(round.isFinished()).isFalse();
		assertThat(round.activeIndex()).isEqualTo(1);
		assertThat(round.player().score()).isEqualTo(17);
		round.stand();
		assertThat(round.isFinished()).isTrue();
		assertThat(round.hands()).extracting(PlayerHand::outcome).containsExactly(Outcome.WIN, Outcome.PUSH);
		assertThat(round.outcome()).isNull();
		assertThat(round.totalDelta()).isEqualTo(10);
	}

	@Test
	void bustOnHandOneAdvancesToHandTwo() {
		// 8-8 split: hand 1 = 8+5 = 13, hand 2 = 8+10 = 18; hand 1 hits K -> 23
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, SEVEN, FIVE, TEN, KING), 10);
		round.split();
		round.hit();
		assertThat(round.hands().get(0).hand().isBust()).isTrue();
		assertThat(round.isFinished()).isFalse();
		assertThat(round.activeIndex()).isEqualTo(1);
	}

	@Test
	void reachingTwentyOneOnHandOneAdvancesToHandTwo() {
		// 8-8 split: hand 1 = 8+3 = 11, hand 2 = 8+2 = 10; hand 1 hits K -> 21
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, SEVEN, THREE, TWO, KING), 10);
		round.split();
		round.hit();
		assertThat(round.isFinished()).isFalse();
		assertThat(round.activeIndex()).isEqualTo(1);
	}

	@Test
	void dealerDrawsNothingWhenBothSplitHandsBust() {
		// 8-8 split: hand 1 = 8+6, hand 2 = 8+6; each hits K; dealer 10+2 = 12 would otherwise draw
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, TWO, SIX, SIX, KING, KING, NINE), 10);
		round.split();
		round.hit();
		round.hit();
		assertThat(round.isFinished()).isTrue();
		assertThat(round.dealer().cards()).hasSize(2);
		assertThat(round.hands()).extracting(PlayerHand::outcome).containsExactly(Outcome.LOSS, Outcome.LOSS);
		assertThat(round.totalDelta()).isEqualTo(-20);
	}

	@Test
	void dealerPlaysOnceAfterAllHandsWhenOneHandBusts() {
		// 8-8 split: hand 1 = 8+6 hits K -> bust; hand 2 = 8+10 = 18 stands; dealer 10+6 draws 5 -> 21
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, SIX, SIX, TEN, KING, FIVE), 10);
		round.split();
		round.hit();
		assertThat(round.dealer().cards()).hasSize(2);
		round.stand();
		assertThat(round.dealer().score()).isEqualTo(21);
		assertThat(round.hands()).extracting(PlayerHand::outcome).containsExactly(Outcome.LOSS, Outcome.LOSS);
	}

	@Test
	void splitTwentyOneWithTwoCardsPaysEvenMoneyNotBlackjack() {
		// K-K split: hand 1 = K+A = 21 (auto-advances), hand 2 = K+7 = 17; dealer 10+8 = 18
		BlackjackRound round = new BlackjackRound(deck(KING, TEN, KING, EIGHT, ACE, SEVEN), 10);
		round.split();
		assertThat(round.activeIndex()).isEqualTo(1);
		round.stand();
		PlayerHand first = round.hands().get(0);
		assertThat(first.outcome()).isEqualTo(Outcome.WIN);
		assertThat(first.delta()).isEqualTo(10);
		assertThat(round.hands().get(1).outcome()).isEqualTo(Outcome.LOSS);
		assertThat(round.totalDelta()).isZero();
	}

	@Test
	void splitAcesGetOneCardEachAndFinishImmediately() {
		// A-A split: hand 1 = A+K = 21, hand 2 = A+5 = 16; dealer 10+7 = 17
		BlackjackRound round = new BlackjackRound(deck(ACE, TEN, ACE, SEVEN, KING, FIVE, NINE), 10);
		round.split();
		assertThat(round.isFinished()).isTrue();
		assertThat(round.hands()).allSatisfy(h -> assertThat(h.hand().cards()).hasSize(2));
		assertThat(round.dealer().cards()).hasSize(2);
		assertThat(round.hands()).extracting(PlayerHand::outcome).containsExactly(Outcome.WIN, Outcome.LOSS);
		assertThat(round.totalDelta()).isZero();
		assertThatThrownBy(round::hit).isInstanceOf(GameStateException.class);
	}

	@Test
	void mixedSplitResultsNetCorrectly() {
		// 9-9 split: hand 1 = 9+10 = 19, hand 2 = 9+8 = 17; dealer 10+8 = 18
		BlackjackRound round = new BlackjackRound(deck(NINE, TEN, NINE, EIGHT, TEN, EIGHT), 25);
		round.split();
		round.stand();
		round.stand();
		assertThat(round.hands()).extracting(PlayerHand::delta).containsExactly(25, -25);
		assertThat(round.totalDelta()).isZero();
		assertThat(round.bet()).isEqualTo(25);
	}

	@Test
	void viewOfUnsplitRoundHasOnePlayerHand() {
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, SEVEN), 10);
		GameView view = GameView.of(round, null, 1000);
		assertThat(view.canSplit()).isTrue();
		assertThat(view.activeHand()).isZero();
		assertThat(view.playerHands()).hasSize(1);
		assertThat(view.playerHands().getFirst().outcome()).isNull();
		assertThat(view.playerHands().getFirst().delta()).isNull();
	}

	@Test
	void viewHidesHoleCardDuringSplit() {
		// 8-8 split, dealer 10 + 7 (hidden)
		BlackjackRound round = new BlackjackRound(deck(EIGHT, TEN, EIGHT, SEVEN, THREE, TWO), 10);
		round.split();
		GameView view = GameView.of(round, null, 1000);
		assertThat(view.status()).isEqualTo(GameView.Status.IN_PROGRESS);
		assertThat(view.dealerCards()).containsExactly("10S", GameView.HIDDEN_CARD);
		assertThat(view.dealerScore()).isEqualTo(10);
		assertThat(view.canSplit()).isFalse();
		assertThat(view.activeHand()).isZero();
		assertThat(view.playerCards()).containsExactly("8S", "3S");
		assertThat(view.playerHands()).hasSize(2);
		assertThat(view.playerHands()).extracting(PlayerHandView::cards)
				.containsExactly(List.of("8S", "3S"), List.of("8S", "2S"));
		assertThat(view.playerHands()).allSatisfy(h -> {
			assertThat(h.bet()).isEqualTo(10);
			assertThat(h.outcome()).isNull();
			assertThat(h.delta()).isNull();
		});
		assertThat(view.outcome()).isNull();
		assertThat(view.delta()).isNull();

		round.stand();
		view = GameView.of(round, null, 1000);
		assertThat(view.activeHand()).isEqualTo(1);
		assertThat(view.playerCards()).containsExactly("8S", "2S");
		assertThat(view.dealerCards()).containsExactly("10S", GameView.HIDDEN_CARD);
	}

	@Test
	void viewOfFinishedSplitRoundRevealsEverything() {
		// 9-9 split: 19 vs 17 against dealer 18
		BlackjackRound round = new BlackjackRound(deck(NINE, TEN, NINE, EIGHT, TEN, EIGHT), 10);
		round.split();
		round.stand();
		round.stand();
		GameView view = GameView.of(round, round.totalDelta(), 1000);
		assertThat(view.status()).isEqualTo(GameView.Status.FINISHED);
		assertThat(view.dealerCards()).containsExactly("10S", "8S");
		assertThat(view.canSplit()).isFalse();
		assertThat(view.activeHand()).isNull();
		assertThat(view.outcome()).isNull();
		assertThat(view.delta()).isZero();
		assertThat(view.playerCards()).containsExactly("9S", "10S");
		assertThat(view.playerHands()).extracting(PlayerHandView::outcome)
				.containsExactly(Outcome.WIN, Outcome.LOSS);
		assertThat(view.playerHands()).extracting(PlayerHandView::delta).containsExactly(10, -10);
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
