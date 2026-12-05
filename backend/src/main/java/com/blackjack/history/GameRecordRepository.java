package com.blackjack.history;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GameRecordRepository extends JpaRepository<GameRecord, Long> {

	/** Most recent hand first. */
	List<GameRecord> findAllByOrderByIdDesc();

	/** The latest hand, whose balance is the player's current balance. */
	Optional<GameRecord> findFirstByOrderByIdDesc();
}
