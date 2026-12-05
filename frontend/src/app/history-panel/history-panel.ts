import { DatePipe } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';
import { formatHand } from '../game/cards';
import { HistoryEntry, Outcome } from '../game/game.models';

@Component({
  selector: 'app-history-panel',
  imports: [DatePipe],
  templateUrl: './history-panel.html',
  styleUrl: './history-panel.css',
})
export class HistoryPanel {
  readonly entries = input.required<HistoryEntry[]>();
  readonly balance = input<number | null>(null);
  readonly loading = input(false);
  readonly error = input<string | null>(null);
  readonly refresh = output<void>();

  protected readonly formatHand = formatHand;

  protected readonly labels: Record<Outcome, string> = {
    WIN: 'Win',
    LOSS: 'Loss',
    PUSH: 'Push',
    BLACKJACK: 'Blackjack',
  };

  protected readonly tally = computed(() => {
    const counts = { wins: 0, losses: 0, pushes: 0 };
    for (const e of this.entries()) {
      if (e.outcome === 'WIN' || e.outcome === 'BLACKJACK') counts.wins++;
      else if (e.outcome === 'LOSS') counts.losses++;
      else counts.pushes++;
    }
    return counts;
  });
}
