#!/usr/bin/env bash
# PostToolUse hook (Edit|Write): compiles the side of the stack that was just edited.
#   backend/**/*.java          -> ./mvnw test-compile -q
#   frontend/**/*.ts|*.html    -> npx ng build --configuration development
# On failure prints the errors to stderr and exits 2 so Claude fixes them.
set -uo pipefail

input=$(cat)
file=$(jq -r '.tool_input.file_path // .tool_response.filePath // ""' <<<"$input")
[ -z "$file" ] && exit 0

proj="${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel 2>/dev/null || pwd)}"
rel="${file#"$proj"/}"

case "$rel" in
  backend/*.java)
    cd "$proj/backend" || exit 0
    mvn_cmd=./mvnw; [ -x ./mvnw ] || mvn_cmd=mvn
    if ! out=$("$mvn_cmd" -q test-compile 2>&1); then
      errs=$(grep -E '^\[ERROR\]' <<<"$out" | head -40)
      {
        echo "Backend compile failed after editing $rel (./mvnw test-compile -q):"
        if [ -n "$errs" ]; then echo "$errs"; else tail -n 40 <<<"$out"; fi
      } >&2
      exit 2
    fi
    ;;
  frontend/node_modules/*) ;;
  frontend/*.ts|frontend/*.html)
    cd "$proj/frontend" || exit 0
    if ! out=$(NO_COLOR=1 NG_CLI_ANALYTICS=false npx ng build --configuration development 2>&1); then
      {
        echo "Frontend build failed after editing $rel (npx ng build --configuration development):"
        tail -n 60 <<<"$out"
      } >&2
      exit 2
    fi
    ;;
esac

exit 0
