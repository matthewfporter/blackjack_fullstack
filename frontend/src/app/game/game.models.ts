/** Mirrors the backend's com.blackjack.game.Outcome. */
export type Outcome = 'WIN' | 'LOSS' | 'PUSH' | 'BLACKJACK';

export type GameStatus = 'IN_PROGRESS' | 'FINISHED';

/** Response from POST /start, /hit and /stand. */
export interface GameView {
  status: GameStatus;
  /** Card codes such as "AS" or "10H"; a hidden dealer card is "??". */
  playerCards: string[];
  playerScore: number;
  dealerCards: string[];
  /** While in progress, counts only the dealer's visible card. */
  dealerScore: number;
  outcome: Outcome | null;
  bet: number;
  delta: number | null;
  balance: number;
}

/** One element of GET /history. */
export interface HistoryEntry {
  id: number;
  /** Space-separated card codes, e.g. "AS 10H". */
  playerHand: string;
  playerScore: number;
  dealerHand: string;
  dealerScore: number;
  outcome: Outcome;
  bet: number;
  delta: number;
  balance: number;
  playedAt: string;
}
