#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
from=app/src/test/screenshots
to=site/public/screens
mkdir -p "$to"
for pair in now:now sunny:now-clear storm:now-storm night:now-night radar:radar alerts:alerts; do
  for theme in light dark; do
    ffmpeg -y -loglevel error -i "$from/${pair#*:}-$theme.png" -vf "scale=564:-2:flags=lanczos" -c:v libwebp -quality 82 "$to/${pair%%:*}-$theme.webp"
  done
done
