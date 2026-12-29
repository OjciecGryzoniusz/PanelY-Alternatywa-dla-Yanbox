#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
trap 'rm -rf "$dest"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d "$dest" src/pl/calisil/panel/DriveRules.java src/pl/calisil/panel/Versions.java tests/RulesTest.java
java -cp "$dest" pl.calisil.panel.RulesTest
