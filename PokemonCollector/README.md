# Pokémon Collector

Keep the launchers, `collector.jar` and `data/` together in this folder. Choose a location where you can save files. No IDE is needed.

## Run the app

Install [Liberica JDK 26 **Full**](https://bell-sw.com/pages/downloads/) for your operating system and processor. The Full edition includes JavaFX. Set `JAVA_HOME` to its installation directory or make it your default Java.

| Platform | Start from this folder |
| --- | --- |
| Windows x64 | Double-click `PokemonCollector.exe`. |
| Linux | Run `./PokemonCollector.sh` in a terminal. |
| macOS | Double-click `PokemonCollector.command` or run `sh PokemonCollector.command` in Terminal. |

On Linux, the launcher also checks IntelliJ's `~/.jdks/liberica-full-26*` installations. You can place a compatible JavaFX runtime in `runtime/` beside `collector.jar` (`runtime/Contents/Home` for a macOS bundle).

## Windows or Wine without a system JDK

The EXE needs Windows Java, even under Wine. If `runtime/bin/javaw.exe` is missing, download the [Azul Zulu 26 Windows x64 JRE with JavaFX](https://cdn.azul.com/zulu/bin/zulu26.32.203-ca-fx-jre26.0.2.1-win_x64.zip). Extract it and rename the extracted JRE folder to `runtime` beside `PokemonCollector.exe`. Then double-click the EXE or run `wine PokemonCollector.exe`.

## Back up your collection

Before replacing this folder, save copies of `data/collection.csv` and `data/wishlist.csv`. Restore them to the new `data/` folder before starting the app.
