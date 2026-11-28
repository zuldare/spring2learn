#!/usr/bin/env bash
# Quick per-lesson check during authoring: unit validation + diagram overlap guard against the dev server (port 4331).
set -e
slug="$1"
python3 scripts/yaml-quote.py src/content/lessons/$slug/es.md src/content/lessons/$slug/en.md
pnpm exec vitest run tests/unit/lessons.test.ts tests/unit/structure.test.ts tests/unit/catalog.test.ts 2>&1 | grep -E "✗|×|FAIL|Error|Tests " | head -30
pnpm exec playwright test diagrams --project desktop -g "${slug}:" 2>&1 | grep -E "✓|✘|passed|failed|^\s+[-+] |Error" | head -40
for l in es en; do curl -s -o /dev/null -w "$l cheatsheet %{http_code}\n" "http://localhost:4331/$l/lessons/$slug/cheatsheet/"; done
