#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
DIST_DIR="$ROOT_DIR/dist"
PLATFORMS=(linux linux-aarch64 mac mac-aarch64 win)
JAVAFX_MODULES=(base graphics controls fxml swing web)
SUPPORT_MODULE_JAR="netbeans/modules/com-github-yasmramos-javafx-netbeans.jar"
VERSION=$(cd "$ROOT_DIR" && mvn -q -DforceStdout help:evaluate -Dexpression=project.version)

nbm_contains() {
    local nbm=$1
    local jar=$2
    local entry=$3
    local tmp
    tmp=$(mktemp -d)
    if ! (cd "$tmp" && jar xf "$nbm" "$jar"); then
        rm -rf "$tmp"
        return 1
    fi
    if jar tf "$tmp/$jar" | grep -q "$entry"; then
        rm -rf "$tmp"
        return 0
    fi
    rm -rf "$tmp"
    return 1
}

write_checksums() {
    if command -v sha256sum >/dev/null 2>&1; then
        (cd "$DIST_DIR" && sha256sum *.nbm > SHA256SUMS)
    elif command -v shasum >/dev/null 2>&1; then
        (cd "$DIST_DIR" && shasum -a 256 *.nbm > SHA256SUMS)
    else
        echo "warning: neither sha256sum nor shasum found; skipping checksums" >&2
    fi
}

rm -rf "$DIST_DIR"
mkdir -p "$DIST_DIR"

mvn -B -f "$ROOT_DIR/pom.xml" -pl javafx-support -am clean package
support_nbm="$ROOT_DIR/javafx-support/target/javafx-support-$VERSION.nbm"
cp "$support_nbm" "$DIST_DIR/javafx-support-$VERSION.nbm"
for entry in \
    "generator/AntProjectLayout.class" \
    "generator/ProjectLayout.class" \
    "project/JavaFxCommandBuilder.class"; do
    if ! nbm_contains "$support_nbm" "$SUPPORT_MODULE_JAR" "$entry"; then
        echo "error: $support_nbm does not contain $entry" >&2
        exit 1
    fi
done

for platform in "${PLATFORMS[@]}"; do
    echo "==> Building javafx-designer for $platform"
    mvn -B -f "$ROOT_DIR/pom.xml" -pl javafx-designer -am clean package \
        -DskipTests -Djavafx.platform="$platform"

    nbm="$ROOT_DIR/javafx-designer/target/javafx-designer-$VERSION.nbm"
    listing=$(mktemp)
    jar tf "$nbm" > "$listing"
    for module in "${JAVAFX_MODULES[@]}"; do
        if ! grep -q "/javafx-$module-$platform.jar" "$listing"; then
            echo "error: $nbm does not contain the $platform JavaFX $module JAR" >&2
            rm -f "$listing"
            exit 1
        fi
    done
    for other in "${PLATFORMS[@]}"; do
        if [[ "$other" != "$platform" ]] && grep -qE "/javafx-[a-z]+-$other\\.jar" "$listing"; then
            echo "error: $nbm contains a $other JavaFX JAR" >&2
            rm -f "$listing"
            exit 1
        fi
    done
    rm -f "$listing"
    cp "$nbm" "$DIST_DIR/javafx-designer-$VERSION-$platform.nbm"
done

write_checksums
ls -1 "$DIST_DIR"/*.nbm
if [[ -f "$DIST_DIR/SHA256SUMS" ]]; then
    cat "$DIST_DIR/SHA256SUMS"
fi
