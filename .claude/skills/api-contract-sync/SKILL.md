---
name: api-contract-sync
description: Keeps the REST contract between the Spring backend (GameController, GameView, HistoryEntry, StartRequest, ApiExceptionHandler) and the Angular client (game.models.ts, game-api.ts) in sync. Use whenever an endpoint path, HTTP method, request body, response field, enum value, or error format changes on either side, or when auditing the two sides for drift.
---

# API contract sync

The backend defines the contract; the frontend mirrors it exactly. Backend side is owned by `spring-backend-dev`, frontend side by `angular-frontend-dev`. When one agent changes the contract, it must report the change so the other side is updated in the same piece of work.

## Contract map (backend ⇄ frontend)

| Backend (`backend/src/main/java/com/blackjack/`) | Frontend (`frontend/src/app/game/`) |
|---|---|
| `api/GameController` paths + methods | `game-api.ts` `GameApi` methods |
| `game/GameView` record (+ nested `Status`) | `game.models.ts` `GameView`, `GameStatus` |
| `game/PlayerHandView` record (`GameView.playerHands[]`) | `game.models.ts` `PlayerHandView` |
| `api/HistoryEntry` record | `game.models.ts` `HistoryEntry` |
| `game/Outcome` enum | `game.models.ts` `Outcome` union |
| `api/StartRequest` (`bet`, default 10, `@Positive @Max(1_000_000)`) | `GameApi.start(bet)` body `{ bet }` |
| `GameView.HIDDEN_CARD = "??"`, `Card.code()` format (`"AS"`, `"10H"`) | `cards.ts` `HIDDEN_CARD`, `parseCard` |
| `ApiExceptionHandler`: `GameStateException` → 409 `ProblemDetail` (`detail` = message) | error handling in components |

### Type mapping rules
- Java `int`/`long` → `number`; boxed `Integer` (nullable) → `number | null`.
- Java enum → TS string-literal union with identical names.
- `Instant` → ISO-8601 `string` (don't type it as `Date`).
- `List<T>` → `T[]`. Field names are identical (Jackson default camelCase).
- Fields that are null while `IN_PROGRESS` (`outcome`, `delta`, `playerHands[].outcome`, `playerHands[].delta`) must be `| null` in TS. `activeHand` is null when `FINISHED`. `GameView.outcome` is also null for finished split rounds.

### Split fields (`GameView`)
- `canSplit: boolean` (false when finished); `activeHand: number | null` (0-based).
- `playerHands: { cards: string[]; score: number; bet: number; outcome: Outcome | null; delta: number | null }[]` — always present, 1 entry normally, 2 after a split.
- `playerCards`/`playerScore` = active hand while in progress, first hand when finished; `bet` = original per-hand bet; `delta` = net across all hands.
- `HistoryEntry.splitHand: number | null` (1 or 2 for split hands).

## Required layout (from CLAUDE.md)
- All endpoints under `/api/game/**`: `POST /start`, `POST /hit`, `POST /stand`, `POST /split` (no body), `GET /history` (past results/scores). Do not introduce `/api/history`.
- Frontend calls relative `/api/...` URLs; `ng serve` proxies `/api` to `http://localhost:8081` via `frontend/proxy.conf.json` (wired as `serve.options.proxyConfig` in `angular.json`). `GAME_API_URL` defaults to `/api/game`.

### Known drift to resolve (verify before relying on this list)
_None currently._ Add items here when an audit finds a mismatch; remove them once fixed.

## Checklist: making a contract change
1. **Backend first**
   - [ ] Update controller/DTO/enum. Never expose JPA entities; map via records (`HistoryEntry.from`).
   - [ ] Keep the hole card hidden in any new `IN_PROGRESS` response.
   - [ ] Add/adjust a controller test (e.g., `@WebMvcTest` + `MockMvc` asserting JSON field names, status codes, 409 on illegal actions).
   - [ ] `cd backend && ./mvnw test`
2. **Write down the delta** — exact path, method, request JSON, response JSON, nullability, and new error cases.
3. **Frontend mirror**
   - [ ] Update `game.models.ts` (and doc comments) to match field-for-field; don't add fields the backend doesn't send.
   - [ ] Update `GameApi` methods in `game-api.ts`; use relative `/api/...` paths.
   - [ ] Update components that consume the changed fields; handle 409 `ProblemDetail.detail` messages.
   - [ ] Update specs using `provideHttpClientTesting()` / `HttpTestingController` with the new URL and payload shapes.
   - [ ] `cd frontend && npx ng build && npx ng test --watch=false`
4. **Verify end-to-end** (optional but recommended)
   - [ ] `./mvnw spring-boot:run`, then `curl -s -X POST localhost:8081/api/game/start -H 'Content-Type: application/json' -d '{"bet":25}'` and compare to the TS interface.

## Checklist: drift audit (no changes requested)
- [ ] Diff every field in `GameView`/`HistoryEntry` records against the TS interfaces (name, type, nullability).
- [ ] Diff `Outcome`/`Status` enum constants against the TS unions.
- [ ] Diff controller mappings against every URL used in `game-api.ts`.
- [ ] Confirm all endpoints sit under `/api/game/**` (history at `/api/game/history`).
- [ ] Report mismatches as a table; don't edit unless asked.
