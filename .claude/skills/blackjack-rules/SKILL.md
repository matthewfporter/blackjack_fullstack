---
name: blackjack-rules
description: The authoritative blackjack rules this project implements (dealing order, ace scoring, naturals, dealer stands on all 17s, payouts, hidden hole card) and a checklist for changing or testing them. Use when adding or modifying game logic in backend/src/main/java/com/blackjack/game, writing HandTest/BlackjackRoundTest cases, or reviewing whether any code (especially frontend) is computing game rules it shouldn't.
---

# Blackjack rules (project source of truth)

All rules live in the **backend** (`backend/src/main/java/com/blackjack/game/`). The frontend never computes any of them; it only renders `GameView` and sends `start`/`hit`/`stand`. Owner: `spring-backend-dev`.

## Current rules

| Rule | Implementation |
|---|---|
| Single 52-card deck, shuffled once per hand | `Deck.shuffled(RandomGenerator)`; `GameService` uses `SecureRandom` |
| Deal order: player, dealer, player, dealer | `BlackjackRound` constructor |
| Card values: 2–10 face value, J/Q/K = 10, A = 1 | `Rank.value()` |
| One ace upgrades to 11 if total stays ≤ 21 ("soft") | `Hand.score()`, `Hand.isSoft()` |
| Natural = exactly two cards totalling 21 | `Hand.isBlackjack()` |
| Naturals settle immediately: both → PUSH, player → BLACKJACK, dealer → LOSS | `BlackjackRound` constructor |
| Player bust → LOSS immediately | `BlackjackRound.hit()` |
| Player reaching exactly 21 auto-stands | `BlackjackRound.hit()` |
| Dealer hits ≤ 16, **stands on all 17s including soft 17** (S17) | `BlackjackRound.stand()`, `DEALER_STANDS_ON = 17` |
| Dealer bust or higher player total → WIN; lower → LOSS; equal → PUSH | `BlackjackRound.stand()` |
| Payouts: WIN +bet, LOSS −bet, PUSH 0, BLACKJACK +bet·3/2 (**integer, rounds down for odd bets**) | `Outcome.delta(int)` |
| Bet must be positive; API default 10, max 1,000,000 | `BlackjackRound`, `StartRequest` |
| Starting balance 1000 (`blackjack.starting-balance`); balance = latest `GameRecord.balance` | `GameService` |
| One hand at a time; acting on a finished/missing hand → `GameStateException` → HTTP 409 | `GameService`, `ApiExceptionHandler` |
| While in progress, dealer's hole card is `"??"` and `dealerScore` counts only the up card | `GameView.of` |

**Not implemented:** double down, split, insurance, surrender, dealer peek nuances, multi-deck shoe. Treat any of these as a new feature requiring the checklist below.

## Checklist: changing a rule
- [ ] Confirm the desired rule with the user if it's ambiguous (e.g., H17 vs S17, 6:5 vs 3:2, rounding of odd-bet payouts).
- [ ] Change only domain code in `game/` (plain Java, no Spring). Keep `GameService` orchestration-only.
- [ ] Add or update a test **first** in `HandTest` or `BlackjackRoundTest`, using `Cards.deck(...)` (deals player, dealer, player, dealer, then draws) and `Cards.hand(...)` for deterministic hands. Never rely on a shuffled deck for rule tests.
- [ ] Cover edge cases: multiple aces (A+A=12, A+A+9=21, four aces=14), soft→hard after hit, dealer soft 17, naturals on both sides, odd-bet blackjack payout.
- [ ] Check `GameView.of` still hides the hole card while `IN_PROGRESS` and reveals everything when `FINISHED`.
- [ ] If the rule adds a player action or a new response field, follow the `api-contract-sync` skill.
- [ ] If the rule changes what gets persisted (e.g., new outcome value, split hands), follow the `postgres-blackjack-db` skill — `Outcome` is stored as a `varchar(16)` STRING.
- [ ] Update this table in SKILL.md so it stays the source of truth.
- [ ] Run `cd backend && ./mvnw test -Dtest='HandTest,BlackjackRoundTest'`, then `./mvnw test`.

## Checklist: reviewing for rule leakage
- [ ] `frontend/src/app/**` contains no scoring, ace handling, bust/blackjack detection, dealer logic, or payout math. `cards.ts` may only parse card codes for display.
- [ ] UI decisions (show Hit/Stand buttons, show outcome) are driven by `GameView.status` / `outcome`, not client calculations.
- [ ] No response leaks the hole card or remaining deck order before the hand finishes.
