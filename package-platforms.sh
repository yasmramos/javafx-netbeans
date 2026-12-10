#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
DIST_DIR="$ROOT_DIR/dist"
PLATFORMS=(linux linux-aarch64 mac mac-aarch64 win)
VERSION=$(cd "$ROOT_DIR" && mvn -q -DforceStdout help:evaluate -Dexpression=project.version)

rm -rf "$DIST_DIR"
mkdir -p "$DIST_DIR"

mvn -B -f "$ROOT_DIR/pom.xml" -pl javafx-support package
cp "$ROOT_DIR/javafx-support/target/javafx-support-$VERSION.nbm" \
    "$DIST_DIR/javafx-support-$VERSION.nbm"

for platform in "${PLATFORMS[@]}"; do
    echo "==> Building javafx-designer for $platform"
    mvn -B -f "$ROOT_DIR/pom.xml" -pl javafx-designer -am clean package \
        -DskipTests -Djavafx.platform="$platform"

    nbm="$ROOT_DIR/javafx-designer/target/javafx-designer-$VERSION.nbm"
    if ! jar tf "$nbm" | grep -q "/javafx-graphics-$platform.jar"; then
        echo "error: $nbm does not contain the $platform JavaFX native JAR" >&2
        exit 1
    fi
    cp "$nbm" "$DIST_DIR/javafx-designer-$VERSION-$platform.nbm"
done

ls -1 "$DIST_DIR"/*.nbm
