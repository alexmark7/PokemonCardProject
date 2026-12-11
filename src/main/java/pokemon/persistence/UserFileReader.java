package pokemon.persistence;

import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.collection.Condition;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UserFileReader {

    private static final Path COLLECTION_FILE =
            Path.of("data/collection.csv");

    private static final String HEADER =
            "Name;CardNumber;Quantity;Finish;Condition";

    // Export the entire collection
    public static boolean exportToCSV(List<CollectionCardDetails> cards) {
        ArrayList<String> lines = new ArrayList<>();
        lines.add(HEADER);

        for (CollectionCardDetails card : cards) {
            lines.add(formatEntry(card));
        }

        return writeCollection(lines);
    }

    // Add cards to the existing collection
    public static boolean addToCSV(List<CollectionCardDetails> additions) {
        ArrayList<String> lines = new ArrayList<>();

        try {
            if (Files.exists(COLLECTION_FILE)) {
                lines.addAll(Files.readAllLines(COLLECTION_FILE));
            }

            if (lines.isEmpty()) {
                lines.add(HEADER);
            } else if (!lines.get(0).equals(HEADER)) {
                return false;
            }

            for (CollectionCardDetails card : additions) {
                lines.add(formatEntry(card));
            }

            return writeCollection(lines);

        } catch (IOException e) {
            System.err.println(e.getMessage());
            return false;
        }
    }

    // Convert a card into a CSV line
    private static String formatEntry(CollectionCardDetails card) {
        String finish = "normal";
        String condition = "";

        if (card.isHolo()) {
            finish = "holo";
        }

        if (card.getCondition() != null) {
            condition = card.getCondition().toString();
        }

        return card.getCard().getName() + ";"
                + card.getCardId() + ";"
                + card.getQuantity() + ";"
                + finish + ";"
                + condition;
    }

    // Write lines to the collection file
    private static boolean writeCollection(List<String> lines) {
        try {
            Files.createDirectories(COLLECTION_FILE.getParent());

            try (FileWriter writer = new FileWriter(
                    COLLECTION_FILE.toFile(), StandardCharsets.UTF_8)) {

                for (String line : lines) {
                    writer.write(line + "\n");
                }
            }

            return true;

        } catch (IOException e) {
            System.err.println(e.getMessage());
            return false;
        }
    }

    // Import all valid cards
    public static ArrayList<CollectionCardDetails> importFromCSV(
            CardCatalogue catalogue) {
        return readCollection(catalogue, false);
    }

    // Only import if the entire collection is valid
    public static ArrayList<CollectionCardDetails> importCompleteCollection(
            CardCatalogue catalogue) {
        return readCollection(catalogue, true);
    }

    // Read the collection file
    private static ArrayList<CollectionCardDetails> readCollection(
            CardCatalogue catalogue, boolean rejectMalformed) {

        ArrayList<CollectionCardDetails> cards = new ArrayList<>();

        try {
            if (!Files.exists(COLLECTION_FILE)) {
                return cards;
            }

            List<String> lines = Files.readAllLines(COLLECTION_FILE);

            if (lines.isEmpty() || !lines.get(0).equals(HEADER)) {
                return cards;
            }

            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);

                if (line.isBlank()) {
                    continue;
                }

                CollectionCardDetails card = parseEntry(line, catalogue);

                if (card != null) {
                    cards.add(card);
                } else {
                    System.err.println("Invalid card at row " + (i + 1));

                    if (rejectMalformed) {
                        return new ArrayList<>();
                    }
                }
            }

        } catch (IOException e) {
            System.err.println(e.getMessage());
            cards.clear();
        }

        return cards;
    }

    // Convert a CSV line into a collection card
    private static CollectionCardDetails parseEntry(
            String line, CardCatalogue catalogue) {

        String[] fields = line.split(";", -1);

        if (fields.length != 5) {
            return null;
        }

        String name = fields[0].trim();
        String cardId = fields[1].trim();
        String finish = fields[3].trim();

        int quantity;

        try {
            quantity = Integer.parseInt(fields[2].trim());
        } catch (NumberFormatException e) {
            return null;
        }

        if (quantity <= 0) {
            return null;
        }

        CardDetails card = findCard(catalogue, name, cardId);

        if (card == null) {
            return null;
        }

        boolean holo;

        if (finish.equalsIgnoreCase("holo")) {
            holo = true;
        } else if (finish.equalsIgnoreCase("normal")) {
            holo = false;
        } else {
            return null;
        }

        if (!card.hasFinish(holo)) {
            return null;
        }

        Condition condition = Condition.parse(fields[4]);

        if (!fields[4].isBlank() && condition == null) {
            return null;
        }

        return new CollectionCardDetails(card, quantity, condition, holo);
    }

    // Find a card using its unique catalogue ID
    private static CardDetails findCard(
            CardCatalogue catalogue, String name, String cardId) {

        for (CardDetails card : catalogue.getCards()) {
            if (card.getName().equalsIgnoreCase(name)
                    && card.getId().equalsIgnoreCase(cardId)) {
                return card;
            }
        }

        return null;
    }

    // Return the unique IDs of all collected cards
    public static Set<String> readCollectedCardIds(CardCatalogue catalogue) {
        Set<String> cardIds = new HashSet<>();

        for (CollectionCardDetails card : importCompleteCollection(catalogue)) {
            cardIds.add(card.getCardId());
        }

        return cardIds;
    }
}