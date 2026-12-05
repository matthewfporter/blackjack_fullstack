package com.blackjack.history;

import com.blackjack.game.Outcome;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** A completed hand. Hands are stored as space-separated card codes, e.g. "AS 10H". */
@Entity
@Table(name = "game_record")
public class GameRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String playerHand;

	@Column(nullable = false)
	private int playerScore;

	@Column(nullable = false)
	private String dealerHand;

	@Column(nullable = false)
	private int dealerScore;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private Outcome outcome;

	@Column(nullable = false)
	private int bet;

	/** Net change to the balance from this hand. */
	@Column(nullable = false)
	private int delta;

	/** Balance after this hand was settled. */
	@Column(nullable = false)
	private int balance;

	@Column(nullable = false)
	private Instant playedAt;

	/** 1 or 2 for the hands of a split round, null for an unsplit round. */
	private Integer splitHand;

	protected GameRecord() {
		// for JPA
	}

	public GameRecord(String playerHand, int playerScore, String dealerHand, int dealerScore,
			Outcome outcome, int bet, int delta, int balance, Instant playedAt) {
		this(playerHand, playerScore, dealerHand, dealerScore, outcome, bet, delta, balance, playedAt, null);
	}

	public GameRecord(String playerHand, int playerScore, String dealerHand, int dealerScore,
			Outcome outcome, int bet, int delta, int balance, Instant playedAt, Integer splitHand) {
		this.playerHand = playerHand;
		this.playerScore = playerScore;
		this.dealerHand = dealerHand;
		this.dealerScore = dealerScore;
		this.outcome = outcome;
		this.bet = bet;
		this.delta = delta;
		this.balance = balance;
		this.playedAt = playedAt;
		this.splitHand = splitHand;
	}

	public Long getId() { return id; }
	public String getPlayerHand() { return playerHand; }
	public int getPlayerScore() { return playerScore; }
	public String getDealerHand() { return dealerHand; }
	public int getDealerScore() { return dealerScore; }
	public Outcome getOutcome() { return outcome; }
	public int getBet() { return bet; }
	public int getDelta() { return delta; }
	public int getBalance() { return balance; }
	public Instant getPlayedAt() { return playedAt; }
	public Integer getSplitHand() { return splitHand; }
}
