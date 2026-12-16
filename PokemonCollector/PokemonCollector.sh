#!/bin/sh
set -eu
cd "$(dirname "$0")"
if [ "$(uname -s)" = Darwin ]; then
    set -- "-Xdock:name=Pokémon Collector" "-Xdock:icon=data/app-icon.png"
else
    set --
fi

# IntelliJ can have a JavaFX-enabled JDK even when the desktop's Java lacks it.
for java in ./runtime/Contents/Home/bin/java ./runtime/bin/java \
    "${JAVA_HOME:+$JAVA_HOME/bin/java}" "$(command -v java || true)" \
    "$HOME"/.jdks/liberica-full-26*/bin/java; do
    [ -x "$java" ] || continue
    modules=$("$java" --list-modules 2>/dev/null) || continue
    printf '%s\n' "$modules" | grep -Eq '^java\.base@(2[6-9]|[3-9][0-9])([.]|$)' || continue
    printf '%s\n' "$modules" | grep -q '^javafx.fxml@' || continue
    exec "$java" "$@" --add-modules=javafx.controls,javafx.fxml \
        --enable-native-access=javafx.graphics -cp collector.jar pokemon.Main
done

message="Pokémon Collector needs Java 26 with JavaFX. Install Liberica JDK 26 Full and set JAVA_HOME to its installation directory."
echo "$message" >&2
if [ ! -t 2 ] && [ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ]; then
    if command -v kdialog >/dev/null; then
        kdialog --error "$message"
    elif command -v zenity >/dev/null; then
        zenity --error --text="$message"
    fi
fi
exit 1
