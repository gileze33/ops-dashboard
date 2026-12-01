#!/usr/bin/env bash
# PreToolUse hook: refuse any Edit/Write/MultiEdit whose target is pom.xml.
# pom.xml dependencies are frozen; a change needs a CHG ticket.
#
# Claude Code pipes the tool call as JSON on stdin, for example:
#   {"tool_name":"Edit","tool_input":{"file_path":"/path/to/pom.xml", ...}}
# Exit 0 lets the tool run. Exit 2 blocks it and returns stderr to Claude.
#
# Try it by hand:
#   echo '{"tool_input":{"file_path":"/x/pom.xml"}}' | .claude/hooks/pom-guard.sh; echo "exit=$?"

set -eu

input="$(cat)"

if command -v jq >/dev/null 2>&1; then
  file_path="$(printf '%s' "$input" | jq -r '.tool_input.file_path // .tool_input.notebook_path // empty')"
else
  # No jq: take the first file_path in the input. tool_input.file_path comes
  # before any file content, so a "file_path" inside the content can't win.
  file_path="$(printf '%s' "$input" | grep -o '"file_path"[[:space:]]*:[[:space:]]*"[^"]*"' | head -n 1 | sed 's/.*:[[:space:]]*"\(.*\)"$/\1/')"
fi

case "$(basename -- "${file_path:-none}")" in
  pom.xml)
    echo "pom.xml dependencies are frozen. A change needs a CHG ticket." >&2
    exit 2
    ;;
esac

exit 0
