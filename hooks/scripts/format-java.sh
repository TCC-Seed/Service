#!/usr/bin/env bash
set -euo pipefail
payload="$(cat)"
file_path="$(printf '%s' "$payload" | python3 -c 'import json,sys; print(json.load(sys.stdin).get("tool_input", {}).get("file_path", ""))')"
case "$file_path" in
  *.java)
    project_dir="${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel 2>/dev/null || pwd)}"
    (cd "$project_dir" && make format)
    ;;
esac
