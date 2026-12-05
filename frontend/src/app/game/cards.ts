export const HIDDEN_CARD = '??';

export interface SuitInfo {
  symbol: string;
  name: string;
  red: boolean;
}

export const SUITS: Record<string, SuitInfo> = {
  S: { symbol: '♠', name: 'spades', red: false },
  H: { symbol: '♥', name: 'hearts', red: true },
  D: { symbol: '♦', name: 'diamonds', red: true },
  C: { symbol: '♣', name: 'clubs', red: false },
};

const RANK_NAMES: Record<string, string> = { A: 'Ace', K: 'King', Q: 'Queen', J: 'Jack' };

export interface ParsedCard {
  rank: string;
  suit: SuitInfo;
  /** e.g. "Ace of spades", for screen readers. */
  label: string;
}

/** Parses a backend card code such as "AS" or "10H". Returns null for the hidden card. */
export function parseCard(code: string): ParsedCard | null {
  if (code === HIDDEN_CARD) return null;
  const rank = code.slice(0, -1);
  const suit = SUITS[code.slice(-1)];
  if (!rank || !suit) throw new Error(`Unknown card code: ${code}`);
  return { rank, suit, label: `${RANK_NAMES[rank] ?? rank} of ${suit.name}` };
}

/** "AS 10H" -> "A♠ 10♥" */
export function formatHand(hand: string): string {
  return hand
    .split(' ')
    .filter(Boolean)
    .map((code) => {
      const card = parseCard(code);
      return card ? card.rank + card.suit.symbol : code;
    })
    .join(' ');
}
