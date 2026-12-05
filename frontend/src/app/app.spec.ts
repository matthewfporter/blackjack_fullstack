import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { App } from './app';
import { GameView, HistoryEntry } from './game/game.models';

const API = '/api/game';

const inProgress: GameView = {
  status: 'IN_PROGRESS',
  playerCards: ['AS', '6H'],
  playerScore: 17,
  dealerCards: ['KD', '??'],
  dealerScore: 10,
  outcome: null,
  bet: 25,
  delta: null,
  balance: 1000,
  canSplit: false,
  playerHands: [{ cards: ['AS', '6H'], score: 17, bet: 25, outcome: null, delta: null }],
  activeHand: 0,
};

const finished: GameView = {
  ...inProgress,
  status: 'FINISHED',
  dealerCards: ['KD', '8C'],
  dealerScore: 18,
  outcome: 'LOSS',
  delta: -25,
  balance: 975,
  playerHands: [{ cards: ['AS', '6H'], score: 17, bet: 25, outcome: 'LOSS', delta: -25 }],
  activeHand: null,
};

const pair: GameView = {
  ...inProgress,
  playerCards: ['8S', '8H'],
  playerScore: 16,
  canSplit: true,
  playerHands: [{ cards: ['8S', '8H'], score: 16, bet: 25, outcome: null, delta: null }],
};

const splitInProgress: GameView = {
  ...pair,
  playerCards: ['8H', '3C'],
  playerScore: 11,
  canSplit: false,
  playerHands: [
    { cards: ['8S', 'KC'], score: 18, bet: 25, outcome: null, delta: null },
    { cards: ['8H', '3C'], score: 11, bet: 25, outcome: null, delta: null },
  ],
  activeHand: 1,
};

const splitFinished: GameView = {
  ...splitInProgress,
  status: 'FINISHED',
  playerCards: ['8S', 'KC'],
  playerScore: 18,
  dealerCards: ['KD', '7C'],
  dealerScore: 17,
  outcome: null,
  delta: 0,
  balance: 1000,
  playerHands: [
    { cards: ['8S', 'KC'], score: 18, bet: 25, outcome: 'WIN', delta: 25 },
    { cards: ['8H', '3C', '9D', '5S'], score: 25, bet: 25, outcome: 'LOSS', delta: -25 },
  ],
  activeHand: null,
};

const entry: HistoryEntry = {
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

describe('App', () => {
  let fixture: ComponentFixture<App>;
  let http: HttpTestingController;
  let el: HTMLElement;

  const button = (label: string) =>
    [...el.querySelectorAll('button')].find((b) => b.textContent?.trim() === label)!;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(App);
    el = fixture.nativeElement;
  });

  afterEach(() => http.verify());

  it('loads history and shows the latest balance', async () => {
    http.expectOne(`${API}/history`).flush([entry]);
    await fixture.whenStable();

    expect(el.querySelector('[data-testid="balance"]')?.textContent).toContain('975');
    expect(el.querySelector('.entry')?.textContent).toContain('A♠ 6♥');
    expect(button('Hit').disabled).toBe(true);
    expect(button('New Hand').disabled).toBe(false);
  });

  it('deals a hand with the selected bet and hides the hole card', async () => {
    http.expectOne(`${API}/history`).flush([]);
    await fixture.whenStable();

    button('25').click();
    button('New Hand').click();
    const req = http.expectOne(`${API}/start`);
    expect(req.request.body).toEqual({ bet: 25 });
    req.flush(inProgress);
    await fixture.whenStable();

    expect(el.querySelectorAll('app-playing-card')).toHaveLength(4);
    expect(el.querySelector('app-playing-card.face-down')).not.toBeNull();
    expect(el.querySelector('[data-testid="player-score"]')?.textContent?.trim()).toBe('17');
    expect(button('Hit').disabled).toBe(false);
    expect(button('New Hand').disabled).toBe(true);
  });

  it('standing settles the hand and refreshes history', async () => {
    http.expectOne(`${API}/history`).flush([]);
    button('New Hand').click();
    http.expectOne(`${API}/start`).flush(inProgress);
    await fixture.whenStable();

    button('Stand').click();
    http.expectOne(`${API}/stand`).flush(finished);
    http.expectOne(`${API}/history`).flush([entry]);
    await fixture.whenStable();

    expect(el.querySelector('.status')?.textContent).toContain('Dealer wins (-25)');
    expect(el.querySelector('app-playing-card.face-down')).toBeNull();
    expect(button('New Hand').disabled).toBe(false);
  });

  it('lets the player finish a hand left open on the server', async () => {
    http.expectOne(`${API}/history`).flush([]);
    button('New Hand').click();
    http
      .expectOne(`${API}/start`)
      .flush({ detail: 'A hand is already in progress' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('still open');
    expect(button('Stand').disabled).toBe(false);
  });

  it('explains when the backend is unreachable', async () => {
    http.expectOne(`${API}/history`).error(new ProgressEvent('error'));
    await fixture.whenStable();

    expect(el.textContent).toContain("Can't reach the game server");
  });

  describe('split', () => {
    const deal = async (view: GameView) => {
      http.expectOne(`${API}/history`).flush([]);
      button('New Hand').click();
      http.expectOne(`${API}/start`).flush(view);
      await fixture.whenStable();
    };

    it('enables Split only when the server allows it', async () => {
      await deal(inProgress);
      expect(button('Split').disabled).toBe(true);

      fixture.componentInstance['game'].set(pair);
      await fixture.whenStable();
      expect(button('Split').disabled).toBe(false);
    });

    it('posts to /split and renders both hands with the active one highlighted', async () => {
      await deal(pair);

      button('Split').click();
      const req = http.expectOne(`${API}/split`);
      expect(req.request.method).toBe('POST');
      req.flush(splitInProgress);
      await fixture.whenStable();

      const hands = el.querySelectorAll('[data-testid="player-hand"]');
      expect(hands).toHaveLength(2);
      expect(hands[0].textContent).toContain('Hand 1');
      expect(hands[1].textContent).toContain('Hand 2');
      expect(hands[0].querySelectorAll('app-playing-card')).toHaveLength(2);
      expect(hands[0].querySelector('[data-testid="hand-score"]')?.textContent?.trim()).toBe('18');
      expect(hands[0].classList.contains('active')).toBe(false);
      expect(hands[1].classList.contains('active')).toBe(true);
      expect(hands[1].getAttribute('aria-current')).toBe('true');
      expect(el.querySelector('.status')?.textContent).toContain(
        'Playing hand 2 of 2. Hit or stand?',
      );
      expect(button('Split').disabled).toBe(true);
    });

    it('summarizes each hand when a split round finishes', async () => {
      await deal(splitInProgress);

      button('Stand').click();
      http.expectOne(`${API}/stand`).flush(splitFinished);
      http.expectOne(`${API}/history`).flush([]);
      await fixture.whenStable();

      const msg = el.querySelector('.status .message.result');
      expect(msg?.textContent?.trim()).toBe('Hand 1: Win +25 · Hand 2: Bust -25 · Net 0');
      expect(msg?.classList.contains('push')).toBe(true);
      const results = [...el.querySelectorAll('[data-testid="hand-result"]')].map((r) =>
        r.textContent?.trim(),
      );
      expect(results).toEqual(['Win +25', 'Bust -25']);
      expect(el.querySelector('.hand.active')).toBeNull();
      expect(button('New Hand').disabled).toBe(false);
    });

    it('shows a 409 detail when the split is rejected', async () => {
      await deal(pair);

      button('Split').click();
      http
        .expectOne(`${API}/split`)
        .flush({ detail: 'Cannot split this hand' }, { status: 409, statusText: 'Conflict' });
      await fixture.whenStable();

      expect(el.querySelector('[role="alert"]')?.textContent).toContain('Cannot split this hand');
    });

    it('falls back to playerCards when playerHands is missing', async () => {
      const legacy = { ...inProgress } as Partial<GameView>;
      delete legacy.playerHands;
      await deal(legacy as GameView);

      expect(el.querySelector('[data-testid="player-score"]')?.textContent?.trim()).toBe('17');
      expect(el.querySelectorAll('app-playing-card')).toHaveLength(4);
    });
  });
});
