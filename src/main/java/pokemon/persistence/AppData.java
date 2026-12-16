package pokemon.persistence;

import java.nio.file.Files;
import java.nio.file.Path;

public final class AppData {
    // Main can also be started from the project root in an IDE.
    private static final Path PROJECT_DATA = Path.of("PokemonCollector", "data");
    public static final Path DIRECTORY = Files.isRegularFile(PROJECT_DATA.resolve("cards.csv"))
            ? PROJECT_DATA : Path.of("data");
    public static final String PLACEHOLDER = DIRECTORY.resolve("pokemon-card-images/placeholder.jpg").toString();

    private AppData() {}
}
