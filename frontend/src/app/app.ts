import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { finalize, Observable } from 'rxjs';
import { GAME_API_URL, GameApi } from './game/game-api';
import { GameView, HistoryEntry, Outcome, PlayerHandView } from './game/game.models';
import { HistoryPanel } from './history-panel/history-panel';
import { PlayingCard } from './playing-card/playing-card';

@Component({
  selector: 'app-root',
  imports: [PlayingCard, HistoryPanel],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  private readonly api = inject(GameApi);
  private readonly apiUrl = inject(GAME_API_URL);

  protected readonly betOptions = [5, 10, 25, 50, 100];
  protected readonly bet = signal(10);

  protected readonly game = signal<GameView | null>(null);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  /**
   * The server still has an unfinished hand we can't see (e.g. the page was reloaded
   * mid-hand), so Hit/Stand are allowed in order to finish it.
   */
  protected readonly serverHandOpen = signal(false);

  protected readonly history = signal<HistoryEntry[]>([]);
  protected readonly historyLoading = signal(false);
  protected readonly historyError = signal<string | null>(null);

  protected readonly inProgress = computed(
    () => this.game()?.status === 'IN_PROGRESS' || this.serverHandOpen(),
  );

  protected readonly balance = computed(
    () => this.game()?.balance ?? this.history()[0]?.balance ?? null,
  );

  /** The player's hands as sent by the server; falls back to the single-hand fields if absent. */
  protected readonly hands = computed<PlayerHandView[]>(() => {
    const g = this.game();
    if (!g) return [];
    if (g.playerHands?.length) return g.playerHands;
    return [
      {
        cards: g.playerCards,
        score: g.playerScore,
        bet: g.bet,
        outcome: g.outcome,
        delta: g.delta,
      },
    ];
  });

  protected readonly isSplit = computed(() => this.hands().length > 1);

  /** Index of the hand being played, only while the round is in progress. */
  protected readonly activeHand = computed(() => {
    const g = this.game();
    return g?.status === 'IN_PROGRESS' ? (g.activeHand ?? null) : null;
  });

  protected readonly canSplit = computed(() => !!this.game()?.canSplit && !this.busy());

  protected readonly handLabels: Record<Outcome, string> = {
    WIN: 'Win',
    LOSS: 'Loss',
    PUSH: 'Push',
    BLACKJACK: 'Blackjack',
  };

  protected readonly resultMessage = computed(() => {
    const g = this.game();
    if (!g || g.status !== 'FINISHED') return null;
    if (!g.outcome) {
      if (!this.isSplit()) return null;
      const parts = this.hands().map(
        (h, i) =>
          `Hand ${i + 1}: ${this.handResult(h)}${h.delta ? ` ${this.signed(h.delta)}` : ''}`,
      );
      return [...parts, `Net ${this.signed(g.delta ?? 0)}`].join(' · ');
    }
    const amount = g.delta ? ` (${g.delta > 0 ? '+' : ''}${g.delta})` : '';
    switch (g.outcome) {
      case 'BLACKJACK':
        return `Blackjack! You win${amount}`;
      case 'WIN':
        return g.dealerScore > 21 ? `Dealer busts, you win${amount}` : `You win${amount}`;
      case 'PUSH':
        return 'Push: your bet is returned';
      case 'LOSS':
        return g.playerScore > 21 ? `Bust! You lose${amount}` : `Dealer wins${amount}`;
    }
  });

  /** CSS class for the result message; split rounds have no overall outcome, so use the net delta. */
  protected readonly resultClass = computed(() => {
    const g = this.game();
    if (!g) return '';
    if (g.outcome) return g.outcome.toLowerCase();
    const net = g.delta ?? 0;
    return net > 0 ? 'win' : net < 0 ? 'loss' : 'push';
  });

  constructor() {
    this.loadHistory();
  }

  protected newHand(): void {
    this.act(this.api.start(this.bet()), 'start');
  }

  protected hit(): void {
    this.act(this.api.hit(), 'move');
  }

  protected stand(): void {
    this.act(this.api.stand(), 'move');
  }

  protected split(): void {
    this.act(this.api.split(), 'move');
  }

  /** Display label for a finished hand's server-provided outcome. */
  protected handResult(hand: PlayerHandView): string {
    if (!hand.outcome) return '';
    return hand.outcome === 'LOSS' && hand.score > 21 ? 'Bust' : this.handLabels[hand.outcome];
  }

  protected signed(n: number): string {
    return `${n > 0 ? '+' : ''}${n}`;
  }

  protected loadHistory(): void {
    this.historyLoading.set(true);
    this.historyError.set(null);
    this.api
      .history()
      .pipe(finalize(() => this.historyLoading.set(false)))
      .subscribe({
        next: (entries) => this.history.set(entries),
        error: (err) => this.historyError.set(this.describe(err)),
      });
  }

  private act(request: Observable<GameView>, kind: 'start' | 'move'): void {
    this.busy.set(true);
    this.error.set(null);
    request.pipe(finalize(() => this.busy.set(false))).subscribe({
      next: (view) => {
        this.game.set(view);
        this.serverHandOpen.set(false);
        if (view.status === 'FINISHED') this.loadHistory();
      },
      error: (err: unknown) => {
        if (err instanceof HttpErrorResponse && err.status === 409) {
          if (kind === 'start') {
            this.serverHandOpen.set(true);
            this.error.set(
              'A hand from earlier is still open on the server. Hit or Stand to finish it.',
            );
            return;
          }
          this.serverHandOpen.set(false);
        }
        this.error.set(this.describe(err));
      },
    });
  }

  private describe(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 0)
        return `Can't reach the game server at ${this.apiUrl}. Is the backend running?`;
      const detail = (err.error as { detail?: string } | null)?.detail;
      return detail ?? `Request failed (${err.status} ${err.statusText})`;
    }
    return 'Something went wrong.';
  }
}
