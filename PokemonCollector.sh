#!/bin/sh
set -eu
cd "$(dirname "$0")"
java=java
if [ -n "${JAVA_HOME:-}" ]; then java="$JAVA_HOME/bin/java"; fi
if [ -x ./runtime/bin/java ]; then java=./runtime/bin/java; fi
if [ "$(uname -s)" = Darwin ]; then
    if [ -x ./runtime/Contents/Home/bin/java ]; then java=./runtime/Contents/Home/bin/java; fi
    set -- "-Xdock:name=Pokémon Collector" "-Xdock:icon=data/app-icon.png"
else
    set --
fi
if ! "$java" --list-modules 2>/dev/null | grep -q '^javafx.fxml@'; then
    echo "Install Liberica JDK 26 Full (with JavaFX) and set JAVA_HOME to its installation directory." >&2
    exit 1
fi
exec "$java" "$@" --add-modules=javafx.controls,javafx.fxml \
    --enable-native-access=javafx.graphics -cp collector.jar pokemon.Main
