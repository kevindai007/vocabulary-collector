#!/usr/bin/env bash
set -euo pipefail

SRC=${1:-lexicon-mark-blue.svg}
OUTDIR=${2:-.}

if ! command -v qlmanage >/dev/null 2>&1; then
  echo "Error: qlmanage not available; cannot rasterize SVG to PNG on macOS." >&2
  echo "Please install a rasterizer (e.g., ImageMagick with rsvg) or run this on macOS with Quick Look." >&2
  exit 1
fi

mkdir -p "$OUTDIR"

base=$(basename "$SRC")          # e.g., lexicon-mark-blue.svg
stem=${base%.*}                    # e.g., lexicon-mark-blue

for sz in 128 48 32 16; do
  qlmanage -t -s "$sz" -o "$OUTDIR" "$SRC" >/dev/null 2>&1 || true
  # qlmanage outputs either stem.png or base.png (occasionally). Prefer stem.png
  cand1="$OUTDIR/${stem}.png"
  cand2="$OUTDIR/${base}.png"
  if [[ -f "$cand1" ]]; then
    mv "$cand1" "$OUTDIR/icon${sz}-${stem}.png"
  elif [[ -f "$cand2" ]]; then
    mv "$cand2" "$OUTDIR/icon${sz}-${stem}.png"
  else
    echo "Failed to locate qlmanage output for size $sz" >&2
    exit 1
  fi
  echo "Wrote $OUTDIR/icon${sz}-${stem}.png"
done
