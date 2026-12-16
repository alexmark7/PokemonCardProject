# Pokémon Collector

The app is in [PokemonCollector/](PokemonCollector/). Copy that entire folder to a writable location and open it. The launchers, `collector.jar` and `data/` must stay together. The source and build folders are not required.

Install [Liberica JDK 26 **Full**](https://bell-sw.com/pages/downloads/) for your operating system and processor. The Full edition includes JavaFX. Set `JAVA_HOME` to its installation directory or make it your default Java. On Linux, the launcher also checks IntelliJ's `~/.jdks/liberica-full-26*` installations.

| Platform | Start the app |
| --- | --- |
| Windows x64 | Double-click `PokemonCollector.exe`. |
| Linux | Run `./PokemonCollector.sh` in a terminal. |
| macOS | Double-click `PokemonCollector.command` or run `sh PokemonCollector.command` in Terminal. |

The launchers also accept a local JavaFX runtime in `runtime/` beside `collector.jar` (`runtime/Contents/Home` for a macOS bundle). No IDE is needed.

The app reads and writes `data/collection.csv` and `data/wishlist.csv`. Back up your copies before replacing the project folder.

### Windows or Wine without a system JDK

The EXE needs Windows Java, even under Wine. Download the [Azul Zulu 26 Windows x64 JRE with JavaFX](https://cdn.azul.com/zulu/bin/zulu26.32.203-ca-fx-jre26.0.2.1-win_x64.zip). Extract it and rename the extracted JRE folder to `runtime` beside `PokemonCollector.exe`. Check that `runtime/bin/javaw.exe` exists, then double-click the EXE or run `wine PokemonCollector.exe`. This local runtime is not tracked by Git.

## Rebuild

From the repository root on Linux with a JavaFX-enabled JDK 26 on `PATH`, MinGW-w64 and ImageMagick installed, run `./packaging/build.sh` to rebuild `collector.jar` and `PokemonCollector.exe` inside `PokemonCollector/`.
