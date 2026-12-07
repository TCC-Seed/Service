#!/usr/bin/env bash
set -euo pipefail
payload="$(cat)"
command="$(printf '%s' "$payload" | python3 -c 'import json,sys; print(json.load(sys.stdin).get("tool_input", {}).get("command", ""))')"
if printf '%s' "$command" | grep -Eiq '(^|[;&|[:space:]])rm[[:space:]]+([^;&|]*[[:space:]])?-r[fF]?[[:space:]]|(^|[;&|[:space:]])rm[[:space:]]+-[fF]?[rR][[:space:]]|git[[:space:]]+push([[:space:]].*)?--force(-with-lease)?|git[[:space:]]+(-C[[:space:]]+[^[:space:]]+[[:space:]]+)?reset[[:space:]]+--hard|(^|[;&|[:space:]])DROP[[:space:]]+(DATABASE|SCHEMA|TABLE|INDEX|VIEW|TRIGGER|FUNCTION|SEQUENCE)'; then
  echo "Comando bloqueado pelo hook block-destructive.sh." >&2
  exit 2
fi
