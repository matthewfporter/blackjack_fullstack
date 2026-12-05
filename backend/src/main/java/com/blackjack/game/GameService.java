package com.blackjack.game;

import com.blackjack.history.GameRecord;
import com.blackjack.history.GameRecordRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import org.springframework.beans.factory.annotation.Autowired;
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
	private final Supplier<Deck> decks;
	private final Clock clock = Clock.systemUTC();

	private BlackjackRound current;

	@Autowired
	public GameService(GameRecordRepository records,
			@Value("${blackjack.starting-balance:1000}") int startingBalance) {
		this(records, startingBalance, shuffledDecks(new SecureRandom()));
	}

	/** For tests: supply stacked decks so rounds are deterministic. */
	GameService(GameRecordRepository records, int startingBalance, Supplier<Deck> decks) {
		this.records = records;
		this.startingBalance = startingBalance;
		this.decks = decks;
	}

	private static Supplier<Deck> shuffledDecks(RandomGenerator random) {
		return () -> Deck.shuffled(random);
	}

	@Transactional
	public synchronized GameView start(int bet) {
		if (current != null && !current.isFinished()) {
			throw new GameStateException("A hand is already in progress; hit or stand to finish it");
		}
		current = new BlackjackRound(decks.get(), bet);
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

	@Transactional
	public synchronized GameView split() {
		requireActive().split();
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
		// One record per player hand, in hand order, each carrying the running balance.
		Instant now = Instant.now(clock);
		List<PlayerHand> hands = current.hands();
		int newBalance = balance;
		for (int i = 0; i < hands.size(); i++) {
			PlayerHand hand = hands.get(i);
			int delta = hand.delta();
			newBalance += delta;
			records.save(new GameRecord(
					hand.hand().toString(), hand.hand().score(),
					current.dealer().toString(), current.dealer().score(),
					hand.outcome(), hand.bet(), delta, newBalance, now,
					hand.fromSplit() ? i + 1 : null));
		}
		return GameView.of(current, current.totalDelta(), newBalance);
	}

	private int currentBalance() {
		return records.findFirstByOrderByIdDesc().map(GameRecord::getBalance).orElse(startingBalance);
	}
}
