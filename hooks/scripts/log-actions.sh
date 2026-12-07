#!/usr/bin/env bash
set -euo pipefail
payload="$(cat)"
project_dir="${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel 2>/dev/null || pwd)}"
log_file="${HOOK_ACTION_LOG:-$project_dir/hooks/actions.log}"
export HOOK_ACTION_LOG="$log_file"
printf '%s' "$payload" | python3 -c '
import datetime, json, os, sys
data = json.load(sys.stdin)
tool_input = data.get("tool_input", {})
path = ""
if isinstance(tool_input, dict):
    path = tool_input.get("file_path") or tool_input.get("path") or ""
    if not path and isinstance(tool_input.get("command"), str):
        path = "(comando shell)"
record = {"timestamp": datetime.datetime.now(datetime.timezone.utc).isoformat(), "tool": data.get("tool_name", "unknown"), "path": path}
with open(os.environ["HOOK_ACTION_LOG"], "a", encoding="utf-8") as log:
    log.write(json.dumps(record, ensure_ascii=False) + "\n")
'
