#!/usr/bin/env bash
set -euo pipefail
version="$1"
cd "$(dirname "$0")/.."
grep -qF "versionName = \"$version\"" app/build.gradle.kts || { echo "::error::versionName in app/build.gradle.kts is not $version" >&2; exit 1; }
notes=$(awk -v head="## $version " 'index($0, head) == 1 { found = 1; next } /^## / { found = 0 } found' CHANGELOG.md | sed '/./,$!d')
[ -n "${notes//[[:space:]]/}" ] || { echo "::error::CHANGELOG.md has no section for $version" >&2; exit 1; }
printf '%s\n\nAndroid 8.0 or later. Compare the APK with SHA256SUMS.txt before you install it.\n' "$notes"
