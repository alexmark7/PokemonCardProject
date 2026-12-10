package pokemon.persistence;

import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.collection.Condition;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class UserFileReader {

    // Keep the user's collection next to the card data so both files travel together.
    private static final Path COLLECTION_FILE = Path.of("data/collection.csv");
    private static final String COLLECTION_HEADER = "Name;CardNumber;Quantity";
    private static final String FINISH_HEADER = COLLECTION_HEADER + ";Finish;Condition";

    // Writes the collection to a CSV file, one row per entry.
    public static synchronized boolean exportToCSV(List<CollectionCardDetails> cards) {
        List<String> lines = new ArrayList<>();
        boolean extended = cards.stream().anyMatch(entry -> entry.getCondition() != null
                || entry.isHolo() != entry.getCard().isHolo());
        lines.add(extended ? FINISH_HEADER : COLLECTION_HEADER);

        for (CollectionCardDetails entry : cards) {
            lines.add(formatEntry(entry, extended));
        }

        try {
            writeCollection(lines);
            return true;
        } catch (IOException e) {
            System.err.println("Could not export collection: " + e.getMessage());
            return false;
        }
    }

    public static synchronized boolean addToCSV(List<CollectionCardDetails> additions) {
        try {
            List<String> lines;
            try {
                lines = new ArrayList<>(Files.readAllLines(COLLECTION_FILE));
            } catch (java.nio.file.NoSuchFileException e) {
                lines = new ArrayList<>();
            }
            if (lines.isEmpty()) {
                lines.add(FINISH_HEADER);
            } else if (COLLECTION_HEADER.equals(lines.getFirst())) {
                lines.set(0, FINISH_HEADER);
                for (int i = 1; i < lines.size(); i++) {
                    if (!lines.get(i).isBlank()) {
                        lines.set(i, lines.get(i) + ";;");
                    }
                }
            } else if (!FINISH_HEADER.equals(lines.getFirst())) {
                return false;
            }
            for (CollectionCardDetails entry : additions) {
                lines.add(formatEntry(entry, true));
            }
            writeCollection(lines);
            return true;
        } catch (IOException e) {
            System.err.println("Could not add to collection: " + e.getMessage());
            return false;
        }
    }

    private static String formatEntry(CollectionCardDetails entry, boolean extended) {
        String row = entry.getCard().getName() + ";" + entry.getCardId() + ";" + entry.getQuantity();
        if (!extended) {
            return row;
        }
        String condition = entry.getCondition() == null ? "" : entry.getCondition().toString();
        return row + ";" + (entry.isHolo() ? "holo" : "normal") + ";" + condition;
    }

    private static void writeCollection(List<String> lines) throws IOException {
        Path temporary = Files.createTempFile(COLLECTION_FILE.getParent(), "collection-", ".tmp");
        try {
            Files.write(temporary, lines);
            Files.move(temporary, COLLECTION_FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    // Reads the CSV file and matches each row to a card in the catalogue.
    public static ArrayList<CollectionCardDetails> importFromCSV(CardCatalogue catalogue) {
        return importFromCSV(catalogue, false);
    }

    public static ArrayList<CollectionCardDetails> importCompleteCollection(CardCatalogue catalogue) {
        return importFromCSV(catalogue, true);
    }

    // A malformed file should not hide cards from the catalogue.
    public static Set<String> readCollectedCardIds(CardCatalogue catalogue) {
        return importFromCSV(catalogue, true).stream()
                .map(CollectionCardDetails::getCardId)
                .collect(Collectors.toSet());
    }

    private static ArrayList<CollectionCardDetails> importFromCSV(CardCatalogue catalogue, boolean rejectMalformed) {
        ArrayList<CollectionCardDetails> cards = new ArrayList<>();
        List<CardDetails> catalogueCards = catalogue.getCards();

        try (BufferedReader reader = Files.newBufferedReader(COLLECTION_FILE)) {
            String header = reader.readLine();
            boolean extended = FINISH_HEADER.equals(header);
            if (rejectMalformed && !extended && !COLLECTION_HEADER.equals(header)) {
                return cards;
            }
            int rowNumber = 1;
            String line;

            while ((line = reader.readLine()) != null) {
                rowNumber++;
                if (line.isBlank()) {
                    continue;
                }

                String[] fields = line.split(";", -1);
                if (fields.length != (extended ? 5 : 3) || fields[0].isBlank() || fields[1].isBlank()) {
                    System.err.println("Invalid collection fields at row " + rowNumber);
                    if (rejectMalformed) {
                        return new ArrayList<>();
                    }
                    continue;
                }

                int quantity;
                try {
                    quantity = Integer.parseInt(fields[2].trim());
                } catch (NumberFormatException e) {
                    System.err.println("Invalid quantity at row " + rowNumber);
                    if (rejectMalformed) {
                        return new ArrayList<>();
                    }
                    continue;
                }
                if (quantity <= 0) {
                    System.err.println("Quantity must be positive at row " + rowNumber);
                    if (rejectMalformed) {
                        return new ArrayList<>();
                    }
                    continue;
                }

                String name = fields[0].trim();
                String cardNumber = fields[1].trim();
                List<CardDetails> matches = catalogueCards.stream()
                        .filter(card -> name.equalsIgnoreCase(card.getName()))
                        .filter(card -> cardNumber.equalsIgnoreCase(card.getNumber())
                                || cardNumber.equalsIgnoreCase(card.getId()))
                        .limit(2)
                        .toList();

                if (matches.size() != 1) {
                    System.err.println("Expected one matching card at row " + rowNumber
                            + ". Use the catalogue ID if the card number is ambiguous.");
                    if (rejectMalformed) {
                        return new ArrayList<>();
                    }
                    continue;
                }

                CardDetails card = matches.getFirst();
                String finish = extended ? fields[3].trim() : "";
                boolean holo = finish.isEmpty() ? card.isHolo() : finish.equalsIgnoreCase("holo");
                Condition condition = extended ? Condition.parse(fields[4]) : null;
                if ((!finish.isEmpty() && !holo && !finish.equalsIgnoreCase("normal"))
                        || !card.hasFinish(holo) || (extended && !fields[4].isBlank() && condition == null)) {
                    System.err.println("Invalid finish or condition at row " + rowNumber);
                    if (rejectMalformed) {
                        return new ArrayList<>();
                    }
                    continue;
                }
                cards.add(new CollectionCardDetails(card, quantity, condition, holo));
            }
        } catch (IOException e) {
            System.err.println("Could not import collection: " + e.getMessage());
            cards.clear();
        }

        return cards;
    }
}
