package pokemon.persistence;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class WishlistFile {

    private static final Path FILE = Paths.get("data/wishlist.csv");

    public static String entry(String cardId, boolean holo) {
        if (holo) {
            return cardId + ";holo";
        } else {
            return cardId + ";normal";
        }
    }

    public static Set<String> read() throws IOException {
        Set<String> entries = new TreeSet<>();

        if (Files.exists(FILE)) {
            List<String> lines = Files.readAllLines(FILE);

            for (String line : lines) {
                entries.add(line);
            }
        }

        return entries;
    }

    public static Set<String> setStarred(String key, boolean starred) throws IOException {
        Set<String> entries = read();

        if (starred) {
            entries.add(key);
        } else {
            entries.remove(key);
        }

        write(entries);

        return entries;
    }

    private static void write(Set<String> entries) throws IOException {
        Files.createDirectories(FILE.getParent());

        try (FileWriter writer = new FileWriter(FILE.toFile())) {
            for (String entry : entries) {
                writer.write(entry + "\n");
            }
        }
    }
}