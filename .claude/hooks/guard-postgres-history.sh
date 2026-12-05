#!/usr/bin/env bash
# PreToolUse hook (Bash|Edit|Write): protects the local `blackjack` database and its Spring config.
# Blocks (exit 2, reason on stderr):
#   - destructive SQL (DROP TABLE / DROP DATABASE / TRUNCATE, or `dropdb`) aimed at blackjack or game_record
#   - setting Hibernate ddl-auto to create / create-drop
#   - an application.yml/.yaml that would contain an unquoted `username: blackjack_admin`
set -uo pipefail

input=$(cat)
tool=$(jq -r '.tool_name // ""' <<<"$input")
file=$(jq -r '.tool_input.file_path // ""' <<<"$input")
proj="${CLAUDE_PROJECT_DIR:-$(pwd)}"

case "$tool" in
  Bash)  text=$(jq -r '.tool_input.command // ""' <<<"$input") ;;
  Write) text=$(jq -r '.tool_input.content // ""' <<<"$input") ;;
  Edit)  text=$(jq -r '.tool_input.new_string // ""' <<<"$input") ;;
  *)     exit 0 ;;
esac

# The hook scripts themselves contain these patterns; let them be maintained.
case "$file" in "$proj"/.claude/hooks/*|.claude/hooks/*) exit 0 ;; esac

block() {
  echo "BLOCKED by .claude/hooks/guard-postgres-history.sh: $1" >&2
  exit 2
}

base=$(basename -- "$file")
is_spring_config=false
case "$base" in application*.yml|application*.yaml|application*.properties) is_spring_config=true ;; esac

# Lower-cased, single-line copy without shell escapes, so SQL split across lines
# or quoted inside a shell string (psql -c "drop table \"game_record\"") is still caught.
flat=$(printf '%s' "$text" | tr '\n' ' ' | tr -d '\\' | tr '[:upper:]' '[:lower:]')
S='[[:space:]]'
END='([^a-z0-9_]|$)'
TARGET="(\"?[a-z0-9_]+\"?\\.)?\"?(blackjack|game_record)\"?${END}"
LIST="([a-z0-9_.\"]+${S}*,${S}*)*"

# 1. Destructive SQL against the blackjack database or the game_record history table.
if grep -Eq "(drop${S}+(table|database)(${S}+if${S}+exists)?|truncate(${S}+table)?(${S}+only)?)${S}+${LIST}${TARGET}" <<<"$flat" \
  || { [ "$tool" = Bash ] && grep -Eq "(^|[;&|[:space:]])dropdb${S}([^;&|]*${S})?\"?blackjack\"?${END}" <<<"$flat"; }; then
  block "destructive SQL (DROP TABLE / DROP DATABASE / TRUNCATE) targeting blackjack or game_record. \
This would erase the stored game history and the player's balance chain. Use read-only queries, or show the exact SQL \
to the user and get explicit approval before running anything destructive (see the postgres-blackjack-db skill)."
fi

# 2. Hibernate ddl-auto=create / create-drop (wipes tables on startup) in Spring config, or passed on a command line.
if [ "$is_spring_config" = true ] || [ "$tool" = Bash ]; then
  if grep -Eq "(ddl-auto|ddl_auto|ddlauto|hbm2ddl\\.auto)[\"']?${S}*[:=]${S}*[\"']?create(-drop)?([^a-z_-]|$)" <<<"$flat"; then
    block "spring.jpa.hibernate.ddl-auto must stay 'update' (CLAUDE.md). 'create'/'create-drop' drops game_record and \
deletes all history on startup. For schema changes, follow the postgres-blackjack-db skill (explicit ALTER SQL approved by the user)."
  fi
fi

# 3. application.yml/.yaml must not end up with an unquoted blackjack_admin username.
#    (.properties is skipped: quotes there become part of the value and would break the login.)
USER_RE="username${S}*:${S}*blackjack_admin([^A-Za-z0-9_]|$)"
user_msg="unquoted 'username: blackjack_admin' in Spring YAML config. Write it quoted, e.g. username: \"blackjack_admin\"."
case "$base" in
  application*.yml|application*.yaml)
    if [ "$tool" = Edit ] && [ -f "$file" ]; then
      # Check the file as it would look after the edit.
      result=$(python3 -c '
import json, sys
t = json.load(sys.stdin)["tool_input"]
s = open(t["file_path"], encoding="utf-8").read()
o, n = t.get("old_string", ""), t.get("new_string", "")
sys.stdout.write(s.replace(o, n) if t.get("replace_all") else s.replace(o, n, 1))
' <<<"$input") || result="$text"
    else
      result="$text"
    fi
    grep -Eq "$USER_RE" <<<"$result" && block "$user_msg"
    ;;
esac
if [ "$tool" = Bash ] && grep -Eq 'application[a-z0-9_-]*\.ya?ml' <<<"$text" && grep -Eq "$USER_RE" <<<"$text"; then
  block "$user_msg"
fi

exit 0
