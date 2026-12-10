package pokemon.persistence;

import pokemon.domain.card.CardDetails;
import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.Category;
import pokemon.domain.card.EvolutionStage;
import pokemon.domain.card.PokemonType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Loads cards from a CSV file into a catalogue
public class CardFileReader {

    private static final String PLACEHOLDER_IMAGE_PATH = "data/pokemon-card-images/placeholder.jpg";
    private static final String LEGACY_HEADER = "id,name,number,setId,setName,series,category,hp,types,"
            + "evolutionStage,retreatCost,rarity,variants,imagePath";
    private static final String DATED_HEADER = LEGACY_HEADER + ",releaseDate";
    private static final String YEAR_HEADER = LEGACY_HEADER + ",releaseYear";

    public static CardCatalogue load(String filePath) {

        CardCatalogue catalogue = new CardCatalogue();

        try {

            // Read each line of the CSV
            List<String> lines = Files.readAllLines(Paths.get(filePath));

            // Check if the CSV file is empty
            if (lines.isEmpty()) {
                IO.println("CSV file is empty.");
                return catalogue;
            }

            String header = lines.getFirst();
            if (header.startsWith("\uFEFF")) {
                header = header.substring(1);
            }
            boolean hasLegacyDate = DATED_HEADER.equals(header);
            boolean hasReleaseYear = YEAR_HEADER.equals(header) || hasLegacyDate;
            if (!hasReleaseYear && !LEGACY_HEADER.equals(header)) {
                IO.println("Invalid card CSV header: expected " + LEGACY_HEADER
                        + " with an optional releaseYear or legacy releaseDate column at the end.");
                return catalogue;
            }
            int expectedFields = header.split(",", -1).length;
            var evolutions = readEvolutions(Paths.get(filePath).resolveSibling("card-evolutions.tsv"));

            // Keep track of any rows we skip
            int skippedRows = 0;

            // Start at index 1 to skip the header
            for (int i = 1; i < lines.size(); i++) {

                String line = lines.get(i);

                // Skip empty lines
                if (line.isBlank()) {
                    continue;
                }

                // Keep trailing empty fields, such as a missing image path or release year.
                String[] values = line.split(",", -1);

                if (values.length != expectedFields) {
                    IO.println("Invalid CSV at row " + (i + 1) + ": Expected " + expectedFields
                            + " fields from the header, found " + values.length);
                    skippedRows++;
                    continue;
                }

                // Check required fields
                if (values[0].isBlank() || values[1].isBlank()) {
                    IO.println("Missing card ID or name at row: " + (i + 1));
                    skippedRows++;
                    continue;
                }

                String imagePath = values[13].trim();
                Integer releaseYear = hasReleaseYear
                        ? parseReleaseYear(values[14], hasLegacyDate, i + 1)
                        : null;

                if (imagePath.isBlank()) {
                    imagePath = PLACEHOLDER_IMAGE_PATH;
                } else {
                    imagePath = Paths.get(filePath).toAbsolutePath().getParent()
                            .resolve(imagePath).toString();
                }

                // The first finish is the historical default for this card.
                String[] finishes = values[12].split("\\|", -1);
                boolean defaultHolo = finishes[0].trim().equalsIgnoreCase("holo");
                boolean bothFinishes = finishes.length == 2
                        && finishes[1].trim().equalsIgnoreCase(defaultHolo ? "normal" : "holo")
                        && finishes[0].trim().equalsIgnoreCase(defaultHolo ? "holo" : "normal");
                CardDetails card = new CardDetails(
                        values[0],                                                // ID
                        values[1],                                                // Name
                        values[2],                                                // Number
                        values[3],                                                // Set ID
                        values[4],                                                // Set name
                        values[5],                                                // Series
                        Category.parse(values[6]),                                // Category
                        parseNullableInteger(values[7], "HP", i + 1),              // HP
                        PokemonType.parseList(values[8]),                         // Types
                        EvolutionStage.parse(values[9]),                          // Evolution stage
                        parseNullableInteger(values[10], "Retreat cost", i + 1),   // Retreat cost
                        values[11],                                               // Rarity
                        defaultHolo,
                        imagePath,                                                // Image path
                        releaseYear,
                        bothFinishes,
                        evolutions.getOrDefault(values[0], CardDetails.Evolution.NONE)
                );
                // Save it in the catalogue
                catalogue.addCard(card);
            }

            // Show how many rows were skipped
            if (skippedRows > 0) {
                IO.println("Skipped " + skippedRows + " invalid rows.");
            }

        } catch (IOException e) {

            // Show an error if the file couldn't be read
            IO.println("Error reading CSV file: " + e.getMessage());
        }

        return catalogue;
    }

    private static Map<String, CardDetails.Evolution> readEvolutions(Path file) {
        Map<String, CardDetails.Evolution> evolutions = new HashMap<>();
        if (Files.notExists(file)) {
            return evolutions;
        }
        try (var rows = Files.lines(file)) {
            rows.filter(row -> !row.startsWith("#")).forEach(row -> {
                String[] fields = row.split("\t", -1);
                if (fields.length == 3 && !fields[0].isBlank()) {
                    evolutions.put(fields[0], new CardDetails.Evolution(fields[1], fields[2]));
                }
            });
        } catch (IOException | java.io.UncheckedIOException exception) {
            System.err.println("Could not read card evolutions: " + exception.getMessage());
        }
        return evolutions;
    }

    private static Integer parseReleaseYear(String value, boolean legacyDate, int rowNumber) {
        if (value.isBlank()) return null;
        String year = value.strip();
        int separator = year.indexOf('-');
        if (legacyDate && separator >= 0) {
            year = year.substring(0, separator);
        }
        if (!year.matches("[0-9]{4}")) {
            throw new IllegalArgumentException("Invalid release year at row " + rowNumber + ": " + value);
        }
        return Integer.valueOf(year);
    }

    // Turns HP or retreat cost into a number, or null if it can't
    private static Integer parseNullableInteger(
            String value,
            String fieldName,
            int rowNumber) {

        // Blank cells have no number
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Integer.parseInt(value.trim());

        } catch (NumberFormatException e) {
            // Bad number? Show which row it came from
            IO.println("Invalid " + fieldName
                    + " at row " + rowNumber
                    + ": " + e.getMessage());
            return null;
        }
    }

}
