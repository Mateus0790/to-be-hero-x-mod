#!/usr/bin/env bash
# Checks that the Java rules (common/) produce exactly the commands the Rust rules
# (herox-core) produce, for every hero and a grid of Trust/Fear/mode/roll states.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && { pwd -W 2>/dev/null || pwd; })"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
(cd "$root/herox-core" && cargo run --quiet --example golden) > "$out/rust.txt"
javac -encoding UTF-8 -d "$out/classes" "$root"/common/src/main/java/dev/tobeherox/core/*.java "$root"/common/src/test/java/dev/tobeherox/core/Golden.java
java -Dstdout.encoding=UTF-8 -Dfile.encoding=UTF-8 -cp "$out/classes" dev.tobeherox.core.Golden > "$out/java.txt"
if diff -u "$out/rust.txt" "$out/java.txt" > "$out/diff.txt"; then
  echo "parity OK: $(wc -l < "$out/rust.txt") lines identical"
else
  head -60 "$out/diff.txt"
  echo "parity FAILED"
  exit 1
fi
