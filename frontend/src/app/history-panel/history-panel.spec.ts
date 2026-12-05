import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HistoryEntry } from '../game/game.models';
import { HistoryPanel } from './history-panel';

const base: HistoryEntry = {
  id: 1,
  playerHand: 'AS 6H',
  playerScore: 17,
  dealerHand: 'KD 8C',
  dealerScore: 18,
  outcome: 'LOSS',
  bet: 25,
  delta: -25,
  balance: 975,
  playedAt: '2026-12-05T12:00:00Z',
  splitHand: null,
};

describe('HistoryPanel', () => {
  let fixture: ComponentFixture<HistoryPanel>;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [HistoryPanel] }).compileComponents();
    fixture = TestBed.createComponent(HistoryPanel);
    el = fixture.nativeElement;
  });

  it('tags split hands and leaves normal hands untagged', async () => {
    fixture.componentRef.setInput('entries', [
      {
        ...base,
        id: 3,
        splitHand: 2,
        playerHand: '8H 10C',
        playerScore: 18,
        outcome: 'PUSH',
        delta: 0,
      },
      { ...base, id: 2, splitHand: 1, playerHand: '8S 9D', playerScore: 17 },
      base,
    ]);
    await fixture.whenStable();

    const rows = el.querySelectorAll('.entry');
    expect(rows).toHaveLength(3);
    expect(rows[0].querySelector('[data-testid="split-tag"]')?.textContent?.trim()).toBe(
      'Split 2/2',
    );
    expect(rows[1].querySelector('[data-testid="split-tag"]')?.textContent?.trim()).toBe(
      'Split 1/2',
    );
    expect(rows[2].querySelector('[data-testid="split-tag"]')).toBeNull();
  });
});
