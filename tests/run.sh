#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
pid=""
trap 'if [ -n "$pid" ]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$dest"' EXIT
base=src/pl/calisil/panel
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d "$dest" "$base"/DriveRules.java "$base"/Versions.java "$base"/Frames.java "$base"/Elm.java "$base"/Pids.java "$base"/Faults.java "$base"/Diagnostics.java "$base"/LinePort.java "$base"/TcpObd.java "$base"/Trip.java "$base"/Poller.java tests/RulesTest.java tests/ObdTest.java tests/MoreObdTest.java tests/PidList.java
java -cp "$dest" pl.calisil.panel.RulesTest
java -cp "$dest" pl.calisil.panel.MoreObdTest
java -cp "$dest" pl.calisil.panel.PidList > "$dest/PID.md"
if [ "${UPDATE_PID:-0}" = "1" ]; then cp "$dest/PID.md" docs/PID.md; else cmp "$dest/PID.md" docs/PID.md; fi
python3 tests/elm_sim.py 0 > "$dest/port" &
pid=$!
for i in 1 2 3 4 5 6 7 8 9 10; do test -s "$dest/port" && break; sleep .1; done
java -cp "$dest" pl.calisil.panel.ObdTest "$(head -1 "$dest/port")"
