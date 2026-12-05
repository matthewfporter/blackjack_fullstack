#!/usr/bin/env bash
# Stop hook: before Claude finishes, run backend tests and a frontend dev build.
# Exits 2 with failure details on stderr so Claude keeps working and fixes them.
# Skips when stop_hook_active is true, so it can block at most once per stop.
set -uo pipefail

input=$(cat)
if [ "$(jq -r '.stop_hook_active // false' <<<"$input")" = "true" ]; then
  exit 0
fi

proj="${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel 2>/dev/null || pwd)}"
failed=0
report=""

if [ -f "$proj/backend/pom.xml" ]; then
  cd "$proj/backend"
  mvn_cmd=./mvnw; [ -x ./mvnw ] || mvn_cmd=mvn
  if ! out=$("$mvn_cmd" -q test 2>&1); then
    failed=1
    errs=$(grep -E '^\[ERROR\]|Tests run:.*(Failures: [1-9]|Errors: [1-9])' <<<"$out" | head -60)
    [ -z "$errs" ] && errs=$(tail -n 60 <<<"$out")
    report+=$'Backend tests failed (cd backend && ./mvnw test -q):\n'"$errs"$'\n\n'
  fi
fi

if [ -f "$proj/frontend/angular.json" ]; then
  cd "$proj/frontend"
  if ! out=$(NO_COLOR=1 NG_CLI_ANALYTICS=false npx ng build --configuration development 2>&1); then
    failed=1
    report+=$'Frontend build failed (cd frontend && npx ng build --configuration development):\n'"$(tail -n 60 <<<"$out")"$'\n'
  fi
fi

if [ "$failed" -ne 0 ]; then
  {
    echo "Final readiness check failed; fix these before finishing."
    echo "If a failure is environmental (e.g. PostgreSQL not running for BackendApplicationTests), say so instead of disabling tests."
    echo
    printf '%s' "$report"
  } >&2
  exit 2
fi

exit 0
