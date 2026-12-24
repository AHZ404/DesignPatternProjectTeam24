#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
find src tests -name '*.java' > out/sources.txt
if command -v javac >/dev/null; then
    javac -encoding UTF-8 -cp 'lib/*' -d out @out/sources.txt
else
    java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -cp "$(printf '%s:' lib/*.jar)" -d out @out/sources.txt
fi
if [ "${1:-}" = test ]; then
    for suite in ProjectTest DonationProxyTest EventFlowTest Phase2Test; do
        java -Djava.awt.headless=true -cp "out:lib/*" "$suite"
    done
    exit 0
fi
exec java -cp 'out:lib/*' Main
