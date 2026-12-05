import { Component, computed, input } from '@angular/core';
import { parseCard } from '../game/cards';

/** Renders one card from its backend code ("AS", "10H"), or a face-down card for "??". */
@Component({
  selector: 'app-playing-card',
  templateUrl: './playing-card.html',
  styleUrl: './playing-card.css',
  host: {
    role: 'img',
    '[attr.aria-label]': 'card()?.label ?? "Face-down card"',
    '[class.face-down]': '!card()',
    '[class.red]': 'card()?.suit?.red',
  },
})
export class PlayingCard {
  readonly code = input.required<string>();
  protected readonly card = computed(() => parseCard(this.code()));
}
