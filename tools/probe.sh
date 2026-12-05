#!/usr/bin/env bash
# Decompiled-source probe: grep the Minecraft 26.3 sources Loom produced.
# Output: build/api-probe.txt (small, committed to the ci-artifacts branch by CI).
set -uo pipefail

SRC=$(find .gradle build ~/.gradle -path '*minecraft*sources*.jar' 2>/dev/null | head -1)
OUT=build/api-probe.txt
REPORT=$(mktemp -d)

if [ -z "$SRC" ]; then
  echo "No decompiled Minecraft sources jar found." > "$OUT"
  exit 0
fi

echo "sources: $SRC" > "$OUT"
echo >> "$OUT"

unzip -q -o "$SRC" -d "$REPORT"

grep -vE '^\s*(#|$)' tools/probe.txt | while IFS= read -r pattern; do
  echo "=== $pattern ===" >> "$OUT"
  grep -rInE --include='*.java' "$pattern" "$REPORT" 2>/dev/null | head -n 12 >> "$OUT" || echo "(no match)" >> "$OUT"
  echo >> "$OUT"
done

echo "--- sources file list ---" >> "$OUT"
find "$REPORT" -name '*.java' | sed "s|$REPORT/||" | sort | head -n 8000 >> "$OUT"

rm -rf "$REPORT"
echo "probe written to $OUT"
