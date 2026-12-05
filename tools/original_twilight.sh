#!/bin/sh
# Generates a rectangle of Twilight Forest chunks on the original Hexxit 1.5.2 server (.cache/original/hexxit, see
# tools/original_server.sh) and compares them with the port's core:
#   tools/original_twilight.sh <seconds> <x0> <z0> <x1> <z1>     (chunks; then tools/compare_original.py ... twilight)
# Builds tools/original/TFGenMod.java against the server jar into mods/TFGen.jar, removes the old DIM7 first.
set -e
ROOT=$(cd "$(dirname "$0")/.." && pwd)
DIR="$ROOT/.cache/original/hexxit"
JDK="$ROOT/.cache/original/jdk8"
[ -x "$JDK/bin/javac" ] || { echo "run tools/original_server.sh once first (downloads Java 8)" >&2; exit 1; }
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
OUT=$(mktemp -d)
"$JDK/bin/javac" -nowarn -source 1.6 -target 1.6 -cp "$DIR/server.jar" -d "$OUT" "$ROOT/tools/original/TFGenMod.java" 2>&1 | grep -v "bootstrap\|^1 warning" || true
(cd "$OUT" && "$JDK/bin/jar" cf "$DIR/mods/TFGen.jar" *.class)
rm -rf "$OUT" "$DIR/world/DIM7"
"$ROOT/tools/original_server.sh" hexxit "$1" "-Dtfgen.x0=$2" "-Dtfgen.z0=$3" "-Dtfgen.x1=$4" "-Dtfgen.z1=$5"
grep "TFGEN" "$DIR/run.log" || { echo "no TFGEN line in run.log" >&2; exit 1; }
