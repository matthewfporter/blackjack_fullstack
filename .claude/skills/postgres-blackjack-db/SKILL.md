---
name: postgres-blackjack-db
description: Connection details, current schema, safe query recipes, and change checklists for the local PostgreSQL `blackjack` database behind the game history (game_record table, GameRecord entity, ddl-auto update). Use when inspecting or querying stored hands and balances, changing the GameRecord entity or repository, planning schema changes/migrations/indexes, or debugging datasource connection errors.
---

# Postgres: `blackjack` database

Owner: `postgres-dba` (schema, queries, entity mappings). `spring-backend-dev` owns repository/service code that uses the data.

## Connection (local dev only)
| Host | Port | Database | User | Password |
|---|---|---|---|---|
| `localhost` | `5432` | `blackjack` | `blackjack_admin` | `postgres` |

```bash
PGPASSWORD=postgres psql -h localhost -p 5432 -U blackjack_admin -d blackjack
```
These credentials live only in `backend/src/main/resources/application.yml` and CLAUDE.md. Never copy them into new files or any shared/deployed config.

## Schema (managed by Hibernate, `ddl-auto: update`)
Entity `com.blackjack.history.GameRecord` → table `game_record`, one row per **completed player hand** (a split round writes two rows, hand 1 then hand 2, sharing the dealer hand):

| Column | Type (expected) | Notes |
|---|---|---|
| `id` | `bigint` identity PK | insertion order = play order |
| `player_hand`, `dealer_hand` | `varchar(255)` not null | space-separated card codes, e.g. `AS 10H` |
| `player_score`, `dealer_score` | `integer` not null | final totals |
| `outcome` | `varchar(16)` not null | `Outcome` enum as STRING: WIN/LOSS/PUSH/BLACKJACK |
| `bet`, `delta`, `balance` | `integer` not null | `balance` = balance **after** this hand |
| `played_at` | `timestamp(6) with time zone` not null | from `Instant` |
| `split_hand` | `integer` nullable | 1 or 2 for split-round hands, null otherwise (added via `ddl-auto: update`) |

**Invariants:** the current balance is `balance` of the row with the highest `id` (else 1000, `blackjack.starting-balance`); `delta = Outcome.delta(bet)`; each row's `balance` = previous row's `balance` + `delta` (split rows chain too: row 1 carries the balance after hand 1, row 2 after both). In-progress hands are kept in memory only, never persisted.

Always verify against the live DB (`\d+ game_record`) before asserting the schema; update this table if it drifted.

## Safe query recipes (read-only)
```sql
\dt
\d+ game_record
SELECT * FROM game_record ORDER BY id DESC LIMIT 20;
SELECT balance FROM game_record ORDER BY id DESC LIMIT 1;
SELECT outcome, count(*), sum(delta) FROM game_record GROUP BY outcome;
-- balance chain integrity: should return 0 rows
SELECT id FROM (
  SELECT id, balance, delta, lag(balance) OVER (ORDER BY id) AS prev FROM game_record
) t WHERE prev IS NOT NULL AND prev + delta <> balance;
```

## Checklist: changing the entity / schema
- [ ] Change `GameRecord` (and `GameRecordRepository` if needed); keep enums `@Enumerated(EnumType.STRING)` and widen `length` if a new `Outcome` name exceeds 16 chars.
- [ ] Classify the change: **additive** (new nullable column, new table) is handled by `ddl-auto: update`. **Non-additive** (rename, drop, type change, new NOT NULL column on existing rows) is NOT — `update` silently leaves the old column.
- [ ] For non-additive changes: write the exact `ALTER`/backfill SQL, show it to the user, and get approval before running; or propose adding Flyway (ask before adding a dependency).
- [ ] Update `HistoryEntry` and follow `api-contract-sync` if the change is visible in the API.
- [ ] Restart the backend (`./mvnw spring-boot:run`) and re-check `\d+ game_record`.
- [ ] Run `cd backend && ./mvnw test` (`BackendApplicationTests` needs Postgres up).
- [ ] Update the schema table above.

## Checklist: running SQL
- [ ] Read-only (`SELECT`, `\d`, `EXPLAIN`, catalog queries): run freely.
- [ ] Anything that writes (`INSERT/UPDATE/DELETE/TRUNCATE/ALTER/DROP/CREATE INDEX`, grants): show the SQL and get user confirmation first; wrap data fixes in `BEGIN; … ; COMMIT;` and check row counts before committing.
- [ ] Never drop the `blackjack` database or `blackjack_admin` role. Deleting history resets the balance chain — call that out explicitly.
- [ ] Before suggesting an index, run `EXPLAIN (ANALYZE, BUFFERS)` on the real query; the hot paths are "latest row by id" and "all rows by id desc", both served by the PK.
- [ ] No stored procedures/triggers for game rules or scoring — that logic belongs in Java (`blackjack-rules`).

## Troubleshooting connection errors
- [ ] `pg_isready -h localhost -p 5432`
- [ ] `PGPASSWORD=postgres psql -h localhost -U blackjack_admin -d blackjack -c 'select 1'` — distinguishes auth vs. missing DB vs. server down.
- [ ] Compare against `spring.datasource.*` in `application.yml`. Report the cause; don't change credentials or disable tests to make the build pass.
