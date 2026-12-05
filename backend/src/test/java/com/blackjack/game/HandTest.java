package com.blackjack.game;

import static com.blackjack.game.Cards.c;
import static com.blackjack.game.Cards.hand;
import static com.blackjack.game.Rank.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class HandTest {

	@Test
	void emptyHandScoresZero() {
		assertThat(new Hand().score()).isZero();
	}

	@Test
	void numberCardsScoreFaceValue() {
		assertThat(hand(TWO, NINE).score()).isEqualTo(11);
		assertThat(hand(FIVE, SIX, SEVEN).score()).isEqualTo(18);
	}

	@ParameterizedTest
	@EnumSource(value = Rank.class, names = {"TEN", "JACK", "QUEEN", "KING"})
	void tensAndFaceCardsScoreTen(Rank rank) {
		assertThat(hand(rank, TWO).score()).isEqualTo(12);
	}

	@Test
	void singleAceCountsElevenWhenItFits() {
		Hand h = hand(ACE, SIX);
		assertThat(h.score()).isEqualTo(17);
		assertThat(h.isSoft()).isTrue();
	}

	@Test
	void aceDropsToOneToAvoidBust() {
		Hand h = hand(ACE, SIX, NINE);
		assertThat(h.score()).isEqualTo(16);
		assertThat(h.isSoft()).isFalse();
	}

	@Test
	void softHandBecomesHardAfterHit() {
		Hand h = hand(ACE, FIVE); // soft 16
		assertThat(h.score()).isEqualTo(16);
		assertThat(h.isSoft()).isTrue();

		h.add(c(KING)); // 1 + 5 + 10
		assertThat(h.score()).isEqualTo(16);
		assertThat(h.isSoft()).isFalse();
		assertThat(h.isBust()).isFalse();
	}

	@Test
	void twoAcesScoreTwelve() {
		Hand h = hand(ACE, ACE);
		assertThat(h.score()).isEqualTo(12);
		assertThat(h.isSoft()).isTrue();
	}

	@Test
	void twoAcesAndNineIsTwentyOne() {
		assertThat(hand(ACE, ACE, NINE).score()).isEqualTo(21);
	}

	@Test
	void fourAcesScoreFourteen() {
		assertThat(hand(ACE, ACE, ACE, ACE).score()).isEqualTo(14);
	}

	@Test
	void manyAcesFallBackToAllOnes() {
		Hand h = hand(ACE, ACE, ACE, KING, NINE); // 1+1+1+10+9
		assertThat(h.score()).isEqualTo(22);
		assertThat(h.isSoft()).isFalse();
		assertThat(h.isBust()).isTrue();
	}

	@Test
	void softTwentyOneWithThreeCards() {
		Hand h = hand(ACE, FIVE, FIVE);
		assertThat(h.score()).isEqualTo(21);
		assertThat(h.isSoft()).isTrue();
		assertThat(h.isBlackjack()).isFalse();
	}

	@ParameterizedTest
	@EnumSource(value = Rank.class, names = {"TEN", "JACK", "QUEEN", "KING"})
	void aceAndTenValueCardIsBlackjack(Rank rank) {
		assertThat(hand(ACE, rank).isBlackjack()).isTrue();
		assertThat(hand(rank, ACE).isBlackjack()).isTrue();
	}

	@Test
	void threeCardTwentyOneIsNotBlackjack() {
		assertThat(hand(SEVEN, SEVEN, SEVEN).isBlackjack()).isFalse();
	}

	@Test
	void overTwentyOneIsBust() {
		assertThat(hand(KING, QUEEN, TWO).isBust()).isTrue();
		assertThat(hand(KING, QUEEN, ACE).isBust()).isFalse();
	}

	@Test
	void toStringListsCardCodes() {
		Hand h = new Hand(new Card(ACE, Suit.SPADES), new Card(TEN, Suit.HEARTS));
		assertThat(h).hasToString("AS 10H");
	}
}
