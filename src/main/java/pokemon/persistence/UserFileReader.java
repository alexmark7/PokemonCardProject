package pokemon.persistence;

import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.collection.CollectionCardDetails;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class UserFileReader {

    // Keep the user's collection next to the card data so both files travel together.
    private static final Path COLLECTION_FILE = Path.of("data/collection.csv");
    private static final String COLLECTION_HEADER = "Name;CardNumber;Quantity";

    // Writes the collection to a CSV file, one row per entry.
    public static boolean exportToCSV(List<CollectionCardDetails> cards) {
        List<String> lines = new ArrayList<>();
        lines.add(COLLECTION_HEADER);

        for (CollectionCardDetails entry : cards) {
            // Use the catalogue ID to distinguish cards with the same name and number.
            lines.add(entry.getCard().getName() + ";" + entry.getCardId() + ";" + entry.getQuantity());
        }

        try {
            Files.write(COLLECTION_FILE, lines);
            return true;
        } catch (IOException e) {
            System.err.println("Could not export collection: " + e.getMessage());
            return false;
        }
    }

    // Reads the CSV file and matches each row to a card in the catalogue.
    public static ArrayList<CollectionCardDetails> importFromCSV(CardCatalogue catalogue) {
        return importFromCSV(catalogue, false);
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
            if (rejectMalformed && !COLLECTION_HEADER.equals(header)) {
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
                if (fields.length != 3 || fields[0].isBlank() || fields[1].isBlank()) {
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
                    continue;
                }

                cards.add(new CollectionCardDetails(matches.getFirst(), quantity, null));
            }
        } catch (IOException e) {
            System.err.println("Could not import collection: " + e.getMessage());
            cards.clear();
        }

        return cards;
    }
}
