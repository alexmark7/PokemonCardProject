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

    private static final String PLACEHOLDER_IMAGE_PATH =
            "data/pokemon-card-images/placeholder.jpg";

    private static final String HEADER =
            "id,name,number,setId,setName,series,category,hp,types,"
                    + "evolutionStage,retreatCost,rarity,variants,imagePath,releaseYear";

    public static CardCatalogue load(String filePath) {

        CardCatalogue catalogue = new CardCatalogue();
        Path path = Paths.get(filePath).toAbsolutePath();

        try {

            // Read the CSV file
            List<String> lines = Files.readAllLines(path);

            if (lines.isEmpty()) {
                IO.println("CSV file is empty.");
                return catalogue;
            }

            // Check the CSV header
            String header = lines.get(0);

            if (header.startsWith("\uFEFF")) {
                header = header.substring(1);
            }

            if (!header.equals(HEADER)) {
                IO.println("Invalid CSV header.");
                return catalogue;
            }

            // Read the evolution data
            Path evolutionPath = path.resolveSibling("card-evolutions.tsv");

            Map<String, CardDetails.Evolution> evolutions =
                    readEvolutions(evolutionPath);

            int skippedRows = 0;

            // Start at index 1 to skip the header
            for (int i = 1; i < lines.size(); i++) {

                String line = lines.get(i);

                if (line.isBlank()) {
                    continue;
                }

                String[] values = line.split(",", -1);

                // Check that the row contains all 15 fields
                if (values.length != 15) {
                    IO.println("Invalid CSV at row " + (i + 1));
                    skippedRows++;
                    continue;
                }

                // Check required fields
                if (values[0].isBlank() || values[1].isBlank()) {
                    IO.println("Missing card ID or name at row " + (i + 1));
                    skippedRows++;
                    continue;
                }

                // Read the card's numerical values
                Integer hp = parseNullableInteger(values[7], "HP", i + 1);

                Integer retreatCost = parseNullableInteger(
                        values[10], "Retreat cost", i + 1);

                Integer releaseYear = parseNullableInteger(
                        values[14], "Release year", i + 1);

                if (!values[14].isBlank()
                        && (releaseYear == null
                        || releaseYear < 1000
                        || releaseYear > 9999
                        || values[14].trim().length() != 4)) {

                    IO.println("Invalid release year at row " + (i + 1));
                    skippedRows++;
                    continue;
                }

                // Read the available card finishes
                String[] finishes = values[12].split("\\|", -1);

                boolean defaultHolo =
                        finishes[0].trim().equalsIgnoreCase("holo");

                boolean hasHolo = false;
                boolean hasNormal = false;

                for (String finish : finishes) {

                    if (finish.trim().equalsIgnoreCase("holo")) {
                        hasHolo = true;
                    }

                    if (finish.trim().equalsIgnoreCase("normal")) {
                        hasNormal = true;
                    }
                }

                boolean bothFinishes = hasHolo && hasNormal;

                // Read the image path
                String imagePath = values[13].trim();

                if (imagePath.isBlank()) {
                    imagePath = PLACEHOLDER_IMAGE_PATH;
                } else {
                    imagePath = path.getParent().resolve(imagePath).toString();
                }

                // Find the evolution information for this card
                CardDetails.Evolution evolution = evolutions.get(values[0]);

                if (evolution == null) {
                    evolution = CardDetails.Evolution.NONE;
                }

                // Create the card
                CardDetails card = new CardDetails(
                        values[0],                        // ID
                        values[1],                        // Name
                        values[2],                        // Number
                        values[3],                        // Set ID
                        values[4],                        // Set name
                        values[5],                        // Series
                        Category.parse(values[6]),        // Category
                        hp,                               // HP
                        PokemonType.parseList(values[8]), // Types
                        EvolutionStage.parse(values[9]),  // Evolution stage
                        retreatCost,                      // Retreat cost
                        values[11],                       // Rarity
                        defaultHolo,                      // Default finish
                        imagePath,                        // Image path
                        releaseYear,                      // Release year
                        bothFinishes,                     // Available finishes
                        evolution                         // Evolution information
                );

                catalogue.addCard(card);
            }

            if (skippedRows > 0) {
                IO.println("Skipped " + skippedRows + " invalid rows.");
            }

        } catch (IOException e) {
            IO.println("Error reading CSV file: " + e.getMessage());
        }

        return catalogue;
    }

    // Reads the evolution information from the TSV file
    private static Map<String, CardDetails.Evolution> readEvolutions(Path path) {

        Map<String, CardDetails.Evolution> evolutions = new HashMap<>();

        try {

            if (!Files.exists(path)) {
                return evolutions;
            }

            List<String> lines = Files.readAllLines(path);

            for (String line : lines) {

                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }

                String[] values = line.split("\t", -1);

                if (values.length == 3 && !values[0].isBlank()) {

                    CardDetails.Evolution evolution =
                            new CardDetails.Evolution(values[1], values[2]);

                    evolutions.put(values[0], evolution);
                }
            }

        } catch (IOException e) {
            IO.println("Error reading evolution file: " + e.getMessage());
        }

        return evolutions;
    }

    // Converts a string into an integer or returns null
    private static Integer parseNullableInteger(
            String value, String fieldName, int rowNumber) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Integer.parseInt(value.trim());

        } catch (NumberFormatException e) {
            IO.println("Invalid " + fieldName
                    + " at row " + rowNumber);

            return null;
        }
    }
}