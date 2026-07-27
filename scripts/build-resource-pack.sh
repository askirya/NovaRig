#!/usr/bin/env bash
# Regenerate NovaRig.zip from resource-pack/ sources.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/server/resource-pack"
mkdir -p "$OUT"
rm -f "$OUT/NovaRig.zip"
(cd "$ROOT/resource-pack" && zip -r -q "$OUT/NovaRig.zip" pack.mcmeta pack.png assets README.md)
echo "Wrote $OUT/NovaRig.zip"
sha1sum "$OUT/NovaRig.zip"
