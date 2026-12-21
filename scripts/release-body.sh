#!/usr/bin/env bash
# Builds the stable-latest release body from the real repo sources:
#   - versionName and versionCode from app/build.gradle.kts (defaultConfig)
#   - release notes from release-notes.txt
#
# Usage:
#   scripts/release-body.sh               print the release body
#   scripts/release-body.sh --version-name
#   scripts/release-body.sh --version-code
#   scripts/release-body.sh --notes
#   scripts/release-body.sh --self-test   run the built-in checks
set -euo pipefail

ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
GRADLE_FILE="$ROOT/app/build.gradle.kts"
NOTES_FILE="$ROOT/release-notes.txt"

read_version_name() {
  local file="$1" value count
  count=$(grep -cE '^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"[^"]*"[[:space:]]*$' "$file" || true)
  if [ "$count" -ne 1 ]; then
    echo "Expected one versionName line in $file, found $count." >&2
    return 1
  fi
  value=$(sed -n 's/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"\([^"]*\)"[[:space:]]*$/\1/p' "$file")
  printf '%s\n' "$value"
}

read_version_code() {
  local file="$1" value count
  count=$(grep -cE '^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*[0-9]+[[:space:]]*$' "$file" || true)
  if [ "$count" -ne 1 ]; then
    echo "Expected one versionCode line in $file, found $count." >&2
    return 1
  fi
  value=$(sed -n 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*\([0-9][0-9]*\)[[:space:]]*$/\1/p' "$file")
  printf '%s\n' "$value"
}

read_notes() {
  local file="$1" notes
  if [ ! -s "$file" ]; then
    echo "Release notes file $file is missing or empty." >&2
    return 1
  fi
  notes=$(tr -d '\r' < "$file")
  if [ -z "$notes" ]; then
    echo "Release notes file $file has only blank lines." >&2
    return 1
  fi
  printf '%s\n' "$notes"
}

build_body() {
  local gradle="$1" notes_file="$2"
  local name code notes
  name=$(read_version_name "$gradle") || return 1
  code=$(read_version_code "$gradle") || return 1
  notes=$(read_notes "$notes_file") || return 1
  printf 'Herbarium %s (build %s)\n\n%s\n\nAssets: herbarium-stable.apk, herbarium-stable.aab, version.json.\n' \
    "$name" "$code" "$notes"
}

self_test() {
  local tmp rc=0
  TEST_DIR=$(mktemp -d)
  trap 'rm -rf "$TEST_DIR"' EXIT
  tmp="$TEST_DIR"

  cat > "$tmp/build.gradle.kts" <<'EOF'
android {
    defaultConfig {
        versionCode = 7
        versionName = "9.8.7"
    }
    buildTypes {
        debug {
            versionNameSuffix = "-debug"
        }
    }
}
EOF
  printf 'First line.\r\nSecond line.\n' > "$tmp/release-notes.txt"
  local expected actual
  expected=$(printf 'Herbarium 9.8.7 (build 7)\n\nFirst line.\nSecond line.\n\nAssets: herbarium-stable.apk, herbarium-stable.aab, version.json.')
  actual=$(build_body "$tmp/build.gradle.kts" "$tmp/release-notes.txt") || rc=1
  if [ "$rc" -eq 0 ] && [ "$actual" = "$expected" ]; then
    echo "ok: builds the body from version name, version code and notes"
  else
    echo "FAIL: body text differs from the expected text" >&2
    echo "got: $actual" >&2
    return 1
  fi

  : > "$tmp/empty-notes.txt"
  if build_body "$tmp/build.gradle.kts" "$tmp/empty-notes.txt" >/dev/null 2>&1; then
    echo "FAIL: empty notes must be refused" >&2
    return 1
  fi
  echo "ok: empty notes are refused"

  printf 'android { }\n' > "$tmp/no-version.gradle.kts"
  if build_body "$tmp/no-version.gradle.kts" "$tmp/release-notes.txt" >/dev/null 2>&1; then
    echo "FAIL: missing version must be refused" >&2
    return 1
  fi
  echo "ok: missing version is refused"

  printf 'android {\n defaultConfig {\n  versionCode = 1\n  versionName = "1.0.0"\n }\n}\n' > "$tmp/two.gradle.kts"
  printf 'android {\n defaultConfig {\n  versionCode = 2\n  versionName = "2.0.0"\n }\n}\n' >> "$tmp/two.gradle.kts"
  if build_body "$tmp/two.gradle.kts" "$tmp/release-notes.txt" >/dev/null 2>&1; then
    echo "FAIL: two version lines must be refused" >&2
    return 1
  fi
  echo "ok: two version blocks are refused"

  local name code notes body
  name=$(read_version_name "$GRADLE_FILE")
  code=$(read_version_code "$GRADLE_FILE")
  notes=$(read_notes "$NOTES_FILE")
  body=$(build_body "$GRADLE_FILE" "$NOTES_FILE")
  if [ "$(printf '%s\n' "$body" | head -n 1)" != "Herbarium $name (build $code)" ]; then
    echo "FAIL: real repo body does not start with the real version" >&2
    return 1
  fi
  if ! printf '%s\n' "$body" | grep -Fq "$notes"; then
    echo "FAIL: real repo body does not contain release-notes.txt" >&2
    return 1
  fi
  if ! printf '%s\n' "$body" | grep -Fq "Assets: herbarium-stable.apk, herbarium-stable.aab, version.json."; then
    echo "FAIL: real repo body does not list the three assets" >&2
    return 1
  fi
  echo "ok: real repo files produce Herbarium $name (build $code)"
  echo "release-body self-test passed"
}

case "${1:-}" in
  --version-name)
    read_version_name "$GRADLE_FILE"
    ;;
  --version-code)
    read_version_code "$GRADLE_FILE"
    ;;
  --notes)
    read_notes "$NOTES_FILE"
    ;;
  --self-test)
    self_test
    ;;
  "")
    build_body "$GRADLE_FILE" "$NOTES_FILE"
    ;;
  *)
    echo "Unknown option: $1" >&2
    exit 2
    ;;
esac
