package com.blackjack.game;

import com.blackjack.history.GameRecord;
import com.blackjack.history.GameRecordRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.random.RandomGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Holds the single player's current hand in memory and persists each hand once it finishes.
 * The balance is the balance stored on the latest record, or the starting balance if none.
 */
@Service
public class GameService {

	private final GameRecordRepository records;
	private final int startingBalance;
	private final RandomGenerator random = new SecureRandom();
	private final Clock clock = Clock.systemUTC();

	private BlackjackRound current;

	public GameService(GameRecordRepository records,
			@Value("${blackjack.starting-balance:1000}") int startingBalance) {
		this.records = records;
		this.startingBalance = startingBalance;
	}

	@Transactional
	public synchronized GameView start(int bet) {
		if (current != null && !current.isFinished()) {
			throw new GameStateException("A hand is already in progress; hit or stand to finish it");
		}
		current = new BlackjackRound(Deck.shuffled(random), bet);
		return afterAction();
	}

	@Transactional
	public synchronized GameView hit() {
		requireActive().hit();
		return afterAction();
	}

	@Transactional
	public synchronized GameView stand() {
		requireActive().stand();
		return afterAction();
	}

	@Transactional(readOnly = true)
	public List<GameRecord> history() {
		return records.findAllByOrderByIdDesc();
	}

	private BlackjackRound requireActive() {
		if (current == null || current.isFinished()) {
			throw new GameStateException("No hand in progress; start a new one");
		}
		return current;
	}

	private GameView afterAction() {
		int balance = currentBalance();
		if (!current.isFinished()) {
			return GameView.of(current, null, balance);
		}
		Outcome outcome = current.outcome();
		int delta = outcome.delta(current.bet());
		int newBalance = balance + delta;
		records.save(new GameRecord(
				current.player().toString(), current.player().score(),
				current.dealer().toString(), current.dealer().score(),
				outcome, current.bet(), delta, newBalance, Instant.now(clock)));
		return GameView.of(current, delta, newBalance);
	}

	private int currentBalance() {
		return records.findFirstByOrderByIdDesc().map(GameRecord::getBalance).orElse(startingBalance);
	}
}
