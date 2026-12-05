import { HttpClient } from '@angular/common/http';
import { inject, Injectable, InjectionToken } from '@angular/core';
import { Observable } from 'rxjs';
import { GameView, HistoryEntry } from './game.models';

/** Base URL of the backend game API. Relative: `ng serve` proxies /api to the backend (see proxy.conf.json). */
export const GAME_API_URL = new InjectionToken<string>('GAME_API_URL', {
  providedIn: 'root',
  factory: () => '/api/game',
});

@Injectable({ providedIn: 'root' })
export class GameApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(GAME_API_URL);

  start(bet: number): Observable<GameView> {
    return this.http.post<GameView>(`${this.baseUrl}/start`, { bet });
  }

  hit(): Observable<GameView> {
    return this.http.post<GameView>(`${this.baseUrl}/hit`, null);
  }

  stand(): Observable<GameView> {
    return this.http.post<GameView>(`${this.baseUrl}/stand`, null);
  }

  split(): Observable<GameView> {
    return this.http.post<GameView>(`${this.baseUrl}/split`, null);
  }

  history(): Observable<HistoryEntry[]> {
    return this.http.get<HistoryEntry[]>(`${this.baseUrl}/history`);
  }
}
