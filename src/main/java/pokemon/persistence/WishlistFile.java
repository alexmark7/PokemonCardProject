package pokemon.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.TreeSet;

public final class WishlistFile {
    private static final Path FILE = Path.of("data", "wishlist.csv");

    private WishlistFile() {}

    public static String entry(String cardId, boolean holo) {
        return cardId + ";" + (holo ? "holo" : "normal");
    }

    public static Set<String> read() throws IOException {
        return Files.notExists(FILE) ? Set.of() : Set.copyOf(Files.readAllLines(FILE));
    }

    public static synchronized Set<String> setStarred(String key, boolean starred) throws IOException {
        Set<String> entries = new TreeSet<>(read());
        if (!(starred ? entries.add(key) : entries.remove(key))) {
            return entries;
        }
        Files.createDirectories(FILE.getParent());
        Path temporary = Files.createTempFile(FILE.getParent(), "wishlist-", ".tmp");
        try {
            Files.write(temporary, entries);
            Files.move(temporary, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
        return entries;
    }
}
