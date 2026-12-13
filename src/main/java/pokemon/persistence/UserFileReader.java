package pokemon.persistence;

import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.collection.Condition;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class UserFileReader {

    private static final Path COLLECTION_FILE =
            Path.of("data/collection.csv");

    private static final String LEGACY_HEADER = "Name;CardNumber;Quantity";
    private static final String FINISH_HEADER = LEGACY_HEADER + ";Finish;Condition";
    private static final String HEADER = FINISH_HEADER + ";DateAdded";

    public static List<CollectionCardDetails> readCollection(CardCatalogue catalogue) throws IOException {
        return new ArrayList<>(readRows(readLines(), catalogue, null).values());
    }

    public static List<CollectionCardDetails> readImport(CardCatalogue catalogue, Path file)
            throws IOException {
        if (collectionExists() && Files.isSameFile(file, COLLECTION_FILE)) {
            throw new IOException("Select a CSV other than the current collection file.");
        }
        List<String> lines = Files.readAllLines(file);
        if (lines.isEmpty()) {
            throw new IOException("The selected CSV has no collection header.");
        }
        List<CollectionCardDetails> rows = new ArrayList<>(readRows(lines, catalogue, null).values());
        if (rows.isEmpty()) {
            throw new IOException("The selected file contains no cards.");
        }
        return rows;
    }

    public static List<CollectionCardDetails> readCardEntries(CardCatalogue catalogue, CardDetails card)
            throws IOException {
        return new ArrayList<>(readRows(readLines(), catalogue, card).values());
    }

    public static void exportToCSV(CardCatalogue catalogue, List<CollectionCardDetails> cards) throws IOException {
        List<CollectionCardDetails> saved = readCollection(catalogue);
        if (!saved.isEmpty() && !saved.equals(cards)) {
            throw new IOException("The saved collection changed. Import it again before exporting.");
        }

        replaceCollection(cards);
    }

    public static void replaceCollection(List<CollectionCardDetails> cards) throws IOException {
        writeCollection(formatRows(cards));
    }

    public static List<CollectionCardDetails> mergeCollections(List<CollectionCardDetails> current,
                                                                List<CollectionCardDetails> imported)
            throws IOException {
        List<CollectionCardDetails> merged = new ArrayList<>();
        List<CollectionCardDetails> allRows = new ArrayList<>(current);
        allRows.addAll(imported);
        for (CollectionCardDetails incoming : allRows) {
            int matching = findMatchingEntry(merged, incoming);
            if (matching < 0) {
                merged.add(incoming);
                continue;
            }
            CollectionCardDetails existing = merged.get(matching);
            long quantity = (long) existing.getQuantity() + incoming.getQuantity();
            if (quantity > Integer.MAX_VALUE) {
                throw new IOException("The merged quantity is too large for " + existing.getCard().getName() + ".");
            }
            merged.set(matching, new CollectionCardDetails(existing.getCard(), (int) quantity,
                    existing.getCondition(), existing.isHolo(), existing.getDateAdded()));
        }
        return merged;
    }

    public static void copyCollectionTo(Path file) throws IOException {
        if (Files.exists(file) && Files.isSameFile(file, COLLECTION_FILE)) {
            throw new IOException("Choose a destination other than the current collection file.");
        }
        Files.copy(COLLECTION_FILE, file, StandardCopyOption.REPLACE_EXISTING);
    }

    public static boolean collectionExists() {
        return Files.exists(COLLECTION_FILE);
    }

    public static boolean replaceCardEntries(CardCatalogue catalogue, CardDetails card,
                                             List<CollectionCardDetails> expected,
                                             List<CollectionCardDetails> replacements) throws IOException {
        List<String> lines = readLines();
        Map<Integer, CollectionCardDetails> matching = readRows(lines, catalogue, card);
        if (!new ArrayList<>(matching.values()).equals(expected)) {
            return false;
        }

        List<String> updated = new ArrayList<>();
        updated.add(HEADER);
        boolean upgradeHeader = !lines.isEmpty() && !HEADER.equals(lines.getFirst());
        for (int i = 1; i < lines.size(); i++) {
            if (!matching.containsKey(i)) {
                String line = lines.get(i);
                if (upgradeHeader) {
                    // Pad legacy rows without inventing a finish, condition, or date.
                    int columns = line.split(";", -1).length;
                    if (columns == 3) {
                        line += ";;;";
                    } else if (columns == 5) {
                        line += ";";
                    }
                }
                updated.add(line);
            }
        }
        for (CollectionCardDetails entry : replacements) {
            updated.add(formatEntry(entry, HEADER));
        }
        writeCollection(updated);
        return true;
    }

    private static List<String> formatRows(List<CollectionCardDetails> cards) {
        String header = LEGACY_HEADER;
        for (CollectionCardDetails card : cards) {
            if (card.getDateAdded() != null) {
                header = HEADER;
                break;
            }
            if (card.getCondition() != null || card.isHolo() != card.getCard().isHolo()) {
                header = FINISH_HEADER;
            }
        }

        List<String> lines = new ArrayList<>();
        lines.add(header);
        for (CollectionCardDetails card : cards) {
            lines.add(formatEntry(card, header));
        }
        return lines;
    }

    private static int findMatchingEntry(List<CollectionCardDetails> entries, CollectionCardDetails target) {
        for (int index = 0; index < entries.size(); index++) {
            CollectionCardDetails entry = entries.get(index);
            if (entry.getCardId().equals(target.getCardId())
                    && entry.getCondition() == target.getCondition()
                    && entry.isHolo() == target.isHolo()
                    && Objects.equals(entry.getDateAdded(), target.getDateAdded())) {
                return index;
            }
        }
        return -1;
    }

    private static List<String> readLines() throws IOException {
        try {
            return Files.readAllLines(COLLECTION_FILE);
        } catch (NoSuchFileException e) {
            return List.of();
        }
    }

    private static Map<Integer, CollectionCardDetails> readRows(List<String> lines, CardCatalogue catalogue,
                                                               CardDetails selected) throws IOException {
        Map<Integer, CollectionCardDetails> rows = new LinkedHashMap<>();
        if (lines.isEmpty()) {
            return rows;
        }
        validateHeader(lines);

        Map<String, List<CardDetails>> cardsByName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (CardDetails card : catalogue.getCards()) {
            cardsByName.computeIfAbsent(card.getName(), name -> new ArrayList<>()).add(card);
        }
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            String[] fields = line.split(";", -1);
            if (selected != null && !couldMatch(fields, selected)) {
                continue;
            }
            List<CardDetails> candidates = cardsByName.getOrDefault(fields[0].trim(), List.of());
            CollectionCardDetails entry = parseEntry(fields, candidates);
            if (entry == null) {
                throw new IOException("Invalid collection entry at row " + (i + 1) + ".");
            }
            if (selected == null || selected.getId().equals(entry.getCardId())) {
                rows.put(i, entry);
            }
        }
        return rows;
    }

    private static void validateHeader(List<String> lines) throws IOException {
        String header = lines.getFirst();
        if (!header.equals(HEADER) && !header.equals(FINISH_HEADER) && !header.equals(LEGACY_HEADER)) {
            throw new IOException("Invalid collection header");
        }
    }

    private static boolean couldMatch(String[] fields, CardDetails card) {
        if (fields.length < 2) {
            return true;
        }
        String id = fields[1].trim();
        return id.equalsIgnoreCase(card.getId()) || (fields[0].trim().equalsIgnoreCase(card.getName())
                && id.equalsIgnoreCase(card.getNumber()));
    }

    // Convert a CSV line into a collection card
    private static CollectionCardDetails parseEntry(String[] fields, List<CardDetails> catalogueCards) {

        if (fields.length != 3 && fields.length != 5 && fields.length != 6) {
            return null;
        }
        boolean extended = fields.length >= 5;

        String cardId = fields[1].trim();
        String finish = extended ? fields[3].trim() : "";

        int quantity;

        try {
            quantity = Integer.parseInt(fields[2].trim());
        } catch (NumberFormatException e) {
            return null;
        }

        if (quantity <= 0) {
            return null;
        }

        CardDetails card = findCard(catalogueCards, cardId);

        if (card == null) {
            return null;
        }

        boolean holo;

        if (finish.isEmpty()) {
            holo = card.isHolo();
        } else if (finish.equalsIgnoreCase("holo")) {
            holo = true;
        } else if (finish.equalsIgnoreCase("normal")) {
            holo = false;
        } else {
            return null;
        }

        if (!card.hasFinish(holo)) {
            return null;
        }

        Condition condition = extended ? Condition.parse(fields[4]) : null;

        if (extended && !fields[4].isBlank() && condition == null) {
            return null;
        }

        LocalDate dateAdded = null;
        if (fields.length == 6 && !fields[5].isBlank()) {
            String date = fields[5].trim();
            if (date.length() != 10) {
                return null;
            }
            try {
                dateAdded = LocalDate.parse(date);
            } catch (DateTimeParseException e) {
                return null;
            }
        }

        return new CollectionCardDetails(card, quantity, condition, holo, dateAdded);
    }

    // A legacy card number is usable only when it matches one printing of this name.
    private static CardDetails findCard(List<CardDetails> catalogueCards, String cardId) {
        CardDetails numberMatch = null;
        boolean ambiguousNumber = false;
        for (CardDetails card : catalogueCards) {
            if (card.getId().equalsIgnoreCase(cardId)) {
                return card;
            }
            if (cardId.equalsIgnoreCase(card.getNumber())) {
                if (numberMatch != null) {
                    ambiguousNumber = true;
                }
                numberMatch = card;
            }
        }

        return ambiguousNumber ? null : numberMatch;
    }

    private static String formatEntry(CollectionCardDetails card, String header) {
        String line = card.getCard().getName() + ";" + card.getCardId() + ";" + card.getQuantity();
        if (header.equals(LEGACY_HEADER)) {
            return line;
        }
        String finish = card.isHolo() ? "holo" : "normal";
        String condition = "";
        if (card.getCondition() != null) {
            condition = card.getCondition().toString();
        }
        line += ";" + finish + ";" + condition;
        if (header.equals(HEADER)) {
            line += ";";
            if (card.getDateAdded() != null) {
                line += card.getDateAdded();
            }
        }
        return line;
    }

    private static void writeCollection(List<String> lines) throws IOException {
        Files.createDirectories(COLLECTION_FILE.getParent());
        // Replace the saved file only after the entire new file has been written.
        Path temporary = Files.createTempFile(COLLECTION_FILE.getParent(), "collection-", ".tmp");
        try {
            Files.write(temporary, lines);
            Files.move(temporary, COLLECTION_FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
