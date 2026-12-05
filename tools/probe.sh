#!/usr/bin/env bash
# Decompiled-source probe: greps the Minecraft 26.3 sources Loom produced.
# 26.x ships split jars (minecraft-common + minecraft-client + minecraft-server),
# so every sources jar is unpacked before searching.
# Output: build/api-probe.txt (published on the ci-artifacts branch by CI).
set -uo pipefail

OUT=build/api-probe.txt
WORK=$(mktemp -d)

mapfile -t JARS < <(find .gradle ~/.gradle -name 'minecraft-*-sources.jar' 2>/dev/null | sort -u)

if [ ${#JARS[@]} -eq 0 ]; then
  echo "No decompiled Minecraft sources jar found." > "$OUT"
  exit 0
fi

printf 'sources jars:\n' > "$OUT"
printf '  %s\n' "${JARS[@]}" >> "$OUT"

for jar in "${JARS[@]}"; do
  unzip -q -o "$jar" -d "$WORK"
done

echo >> "$OUT"

while IFS= read -r pattern; do
  case "$pattern" in
    ""|"#"*) continue ;;
  esac
  echo "=== $pattern ===" >> "$OUT"
  matches=$(grep -rInE --include='*.java' "$pattern" "$WORK" 2>/dev/null | head -n 14)
  if [ -n "$matches" ]; then
    printf '%s\n' "$matches" >> "$OUT"
  else
    echo "(no match)" >> "$OUT"
  fi
  echo >> "$OUT"
done < tools/probe.txt

echo "--- client source tree (net/minecraft/client) ---" >> "$OUT"
find "$WORK/net/minecraft/client" -name '*.java' 2>/dev/null | sed "s|$WORK/||" | sort >> "$OUT"

rm -rf "$WORK"
echo "probe written to $OUT"
