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
};

const finished: GameView = {
  ...inProgress,
  status: 'FINISHED',
  dealerCards: ['KD', '8C'],
  dealerScore: 18,
  outcome: 'LOSS',
  delta: -25,
  balance: 975,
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
});
