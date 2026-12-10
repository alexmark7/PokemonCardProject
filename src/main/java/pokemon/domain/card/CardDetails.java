package pokemon.domain.card;

import java.util.ArrayList;

// Holds the details for one card
public class CardDetails {

    private String id;
    private String name;
    private String number;

    private String setId;
    private String setName;
    private String series;

    private Category category;

    // Integer allows null when HP is missing or does not apply to the card.
    private Integer hp;
    private ArrayList<PokemonType> types;
    private EvolutionStage evolutionStage;
    // A missing retreat cost is null; a cost of 0 means retreating is free.
    private Integer retreatCost;
    private String rarity;

    private final boolean holo;
    private final boolean bothFinishes;

    private String imagePath;
    private Integer releaseYear;
    private final Evolution evolution;

    public record Evolution(String from, String to) {
        public static final Evolution NONE = new Evolution("", "");
    }

    public CardDetails(
            String id,
            String name,
            String number,
            String setId,
            String setName,
            String series,
            Category category,
            Integer hp,
            ArrayList<PokemonType> types,
            EvolutionStage evolutionStage,
            Integer retreatCost,
            String rarity,
            boolean holo,
            String imagePath)
    {
        this(id, name, number, setId, setName, series, category, hp, types, evolutionStage,
                retreatCost, rarity, holo, imagePath, null);
    }

    public CardDetails(
            String id,
            String name,
            String number,
            String setId,
            String setName,
            String series,
            Category category,
            Integer hp,
            ArrayList<PokemonType> types,
            EvolutionStage evolutionStage,
            Integer retreatCost,
            String rarity,
            boolean holo,
            String imagePath,
            Integer releaseYear)
    {
        this(id, name, number, setId, setName, series, category, hp, types, evolutionStage,
                retreatCost, rarity, holo, imagePath, releaseYear, false);
    }

    public CardDetails(String id, String name, String number, String setId, String setName,
                       String series, Category category, Integer hp, ArrayList<PokemonType> types,
                       EvolutionStage evolutionStage, Integer retreatCost, String rarity,
                       boolean holo, String imagePath, Integer releaseYear, boolean bothFinishes)
    {
        this(id, name, number, setId, setName, series, category, hp, types, evolutionStage,
                retreatCost, rarity, holo, imagePath, releaseYear, bothFinishes, Evolution.NONE);
    }

    public CardDetails(String id, String name, String number, String setId, String setName,
                       String series, Category category, Integer hp, ArrayList<PokemonType> types,
                       EvolutionStage evolutionStage, Integer retreatCost, String rarity,
                       boolean holo, String imagePath, Integer releaseYear, boolean bothFinishes,
                       Evolution evolution)
    {
        this.id = id;
        this.name = name;
        this.number = number;
        this.setId = setId;
        this.setName = setName;
        this.series = series;
        this.category = category;
        this.hp = hp;
        this.types = types;
        this.evolutionStage = evolutionStage;
        this.retreatCost = retreatCost;
        this.rarity = rarity;
        this.holo = holo;
        this.bothFinishes = bothFinishes;
        this.imagePath = imagePath;
        this.releaseYear = releaseYear;
        this.evolution = evolution;
    }

    public Evolution getEvolution() {
        return evolution;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getNumber() {
        return number;
    }

    public String getSetId() {
        return setId;
    }

    public String getSetName() {
        return setName;
    }

    public String getSeries() {
        return series;
    }

    public Category getCategory() {
        return category;
    }

    public Integer getHp() {
        return hp;
    }

    public ArrayList<PokemonType> getTypes() {
        return types;
    }

    // Joins the type names for display, like "Fire, Water"
    public String getTypesText() {

        if (types == null) {
            return "N/A";
        }

        String text = "";

        for (PokemonType type : types) {

            if (!text.isEmpty()) {
                text += ", ";
            }

            text += displayValue(type);
        }

        return text;
    }

    public EvolutionStage getEvolutionStage() {
        return evolutionStage;
    }

    public Integer getRetreatCost() {
        return retreatCost;
    }

    public String getRarity() {
        return rarity;
    }

    public boolean isHolo() {
        return holo;
    }

    // isHolo() describes the default printing. Filtering uses finish availability.
    public boolean hasFinish(boolean holo) {
        return bothFinishes || this.holo == holo;
    }


    public String getImagePath() {
        return imagePath;
    }

    public Integer getReleaseYear() {
        return releaseYear;
    }

    // Formats all card details as a multiline string for display.
    public String getFullDetails() {
        return "ID:              " + displayValue(id) + "\n"
                + "Name:            " + displayValue(name) + "\n"
                + "Number:          " + displayValue(number) + "\n"
                + "Set ID:          " + displayValue(setId) + "\n"
                + "Set name:        " + displayValue(setName) + "\n"
                + "Series:          " + displayValue(series) + "\n"
                + "Category:        " + displayValue(category) + "\n"
                + "HP:              " + displayValue(hp) + "\n"
                + "Types:           " + getTypesText() + "\n"
                + "Evolution stage: " + displayValue(evolutionStage) + "\n"
                + "Retreat cost:    " + displayValue(retreatCost) + "\n"
                + "Rarity:          " + displayValue(rarity) + "\n"
                + "Variant:         " + (bothFinishes ? "Normal / Holo" : holo ? "Holo" : "Normal") + "\n"
                + "Release year:    " + displayValue(releaseYear) + "\n"
                + "Image path:      " + displayValue(imagePath);
    }

    // Show missing values as N/A without changing the stored card information.
    private String displayValue(Object value) {
        if (value == null) {
            return "N/A";
        }

        return value.toString();
    }

    @Override
    public String toString() {
        return name + " #" + number + " - " + setName;
    }
}
