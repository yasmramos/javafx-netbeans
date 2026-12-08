#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

mvn -B -pl javafx-support-app -am package

APP="javafx-support-app/target/javafxsupport/bin/javafxsupport"
JVM_FLAGS=(
    "-J-Djava.security.manager=allow"
    "-J--add-opens=java.base/java.net=ALL-UNNAMED"
    "-J--add-opens=java.base/java.lang=ALL-UNNAMED"
    "-J--add-opens=java.base/java.lang.reflect=ALL-UNNAMED"
    "-J--add-opens=java.base/java.io=ALL-UNNAMED"
    "-J--add-opens=java.base/java.util=ALL-UNNAMED"
    "-J--add-opens=java.base/java.text=ALL-UNNAMED"
    "-J--add-opens=java.desktop/java.awt.font=ALL-UNNAMED"
    "-J--add-opens=java.desktop/sun.awt=ALL-UNNAMED"
    "-J--add-opens=java.desktop/sun.java2d=ALL-UNNAMED"
    "-J--add-opens=java.desktop/javax.swing=ALL-UNNAMED"
    "-J--add-opens=java.desktop/javax.swing.text=ALL-UNNAMED"
    "-J--add-opens=java.prefs/java.util.prefs=ALL-UNNAMED"
    "-J--add-opens=java.base/sun.nio.ch=ALL-UNNAMED"
)

if [ -z "${DISPLAY:-}" ] && command -v xvfb-run >/dev/null 2>&1; then
    exec xvfb-run -a "$APP" "${JVM_FLAGS[@]}" "$@"
fi

exec "$APP" "${JVM_FLAGS[@]}" "$@"
