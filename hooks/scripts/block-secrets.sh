#!/usr/bin/env bash
set -euo pipefail
payload="$(cat)"
if printf '%s' "$payload" | python3 -c '
import json, re, sys
data = json.load(sys.stdin)
blocked = re.compile(r"(^|[/\\\s\"\x27])\.env(?:[.][^/\\\s\"\x27]*)?(?=$|[/\\\s\"\x27])", re.I)
def walk(value):
    if isinstance(value, dict):
        for item in value.values(): yield from walk(item)
    elif isinstance(value, list):
        for item in value: yield from walk(item)
    elif isinstance(value, str): yield value
raise SystemExit(1 if any(blocked.search(value) for value in walk(data.get("tool_input", {}))) else 0)
'; then
  :
else
  echo "Acesso a arquivos .env bloqueado pelo hook block-secrets.sh." >&2
  exit 2
fi
