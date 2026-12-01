#!/usr/bin/env bash
# Compiles every Java source that does not use Android or JNA, plus tests/TravelTests.java, and runs the tests.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
out="$(mktemp -d)"
mapfile -t src < <(grep -L -E '^import (android|androidx|com\.google|com\.sun\.jna|org\.json)' "$root"/app/src/main/java/kr/travel/hitokoto/*.java "$root"/cameratranslate/src/main/java/kr/travel/hitokoto/*.java)
javac -encoding UTF-8 --release 11 -d "$out" "${src[@]}" "$root/tests/TravelTests.java"
java -cp "$out" TravelTests
