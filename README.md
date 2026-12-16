# Pokémon Collector

Clone this repository and keep `collector.jar`, the launchers and `data/` together in a writable folder.

Install [Liberica JDK 26 **Full**](https://bell-sw.com/pages/downloads/) for your operating system and processor. The Full edition includes JavaFX. Set `JAVA_HOME` to its installation directory or make it your default Java.

| Platform | Start the app |
| --- | --- |
| Windows x64 | Double-click `PokemonCollector.exe`. |
| Linux | Run `./PokemonCollector.sh` in a terminal. |
| macOS | Double-click `PokemonCollector.command` or run `sh PokemonCollector.command` in Terminal. |

The launchers also accept a local JavaFX runtime in `runtime/` beside `collector.jar` (`runtime/Contents/Home` for a macOS bundle). No IDE is needed.

The app reads and writes `data/collection.csv` and `data/wishlist.csv`. Back up your copies before replacing the project folder.

## Rebuild

On Linux with a JavaFX-enabled JDK 26 on `PATH`, MinGW-w64 and ImageMagick installed, run `./packaging/build.sh` to rebuild `collector.jar` and `PokemonCollector.exe`.
