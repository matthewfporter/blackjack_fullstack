/** Mirrors the backend's com.blackjack.game.Outcome. */
export type Outcome = 'WIN' | 'LOSS' | 'PUSH' | 'BLACKJACK';

export type GameStatus = 'IN_PROGRESS' | 'FINISHED';

/** One of the player's hands. A round has one hand, or two after a split. */
export interface PlayerHandView {
  cards: string[];
  score: number;
  bet: number;
  /** Null until the round finishes. */
  outcome: Outcome | null;
  /** Null until the round finishes. */
  delta: number | null;
}

/** Response from POST /start, /hit, /stand and /split. */
export interface GameView {
  status: GameStatus;
  /** Active hand's cards (first hand when finished). Codes such as "AS" or "10H"; a hidden dealer card is "??". */
  playerCards: string[];
  /** Active hand's score (first hand when finished). */
  playerScore: number;
  dealerCards: string[];
  /** While in progress, counts only the dealer's visible card. */
  dealerScore: number;
  /** Null while in progress, and for finished split rounds (see playerHands[].outcome). */
  outcome: Outcome | null;
  /** Original per-hand bet. */
  bet: number;
  /** Net total for the round; null while in progress. */
  delta: number | null;
  balance: number;
  canSplit: boolean;
  /** Always present: one hand normally, two after a split. */
  playerHands: PlayerHandView[];
  /** 0-based index of the hand being played; null when finished. */
  activeHand: number | null;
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
  /** 1 or 2 for a hand from a split round (each split hand is its own row); null otherwise. */
  splitHand: number | null;
}
