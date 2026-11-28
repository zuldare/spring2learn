#!/usr/bin/env bash
# Quick per-lesson check during authoring: YAML quoting, unit validation and the diagram overlap
# guard against the dev server (port 4331). Exits non-zero when anything fails.
slug="$1"
fail=0
python3 scripts/yaml-quote.py "src/content/lessons/$slug/es.md" "src/content/lessons/$slug/en.md"
unit=$(pnpm exec vitest run tests/unit/lessons.test.ts tests/unit/structure.test.ts tests/unit/catalog.test.ts 2>&1)
echo "$unit" | grep -E "✗|×|FAIL|Error|Tests " | head -30
echo "$unit" | grep -q "failed" && fail=1
e2e=$(pnpm exec playwright test diagrams --project desktop -g "${slug}:" 2>&1)
echo "$e2e" | grep -E "✓|✘|passed|failed|^\s+[-+] |Error" | head -40
echo "$e2e" | grep -q " passed" || fail=1
for l in es en; do
  code=$(curl -s -o /dev/null -w "%{http_code}" "http://localhost:4331/$l/lessons/$slug/cheatsheet/")
  echo "$l cheatsheet $code"; [ "$code" = 200 ] || fail=1
done
exit $fail
