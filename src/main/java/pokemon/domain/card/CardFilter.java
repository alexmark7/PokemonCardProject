package pokemon.domain.card;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// Checks which cards match the filters chosen in the catalogue
public class CardFilter {

    public enum HoloMode {
        ALL, HOLO_ONLY, EXCLUDE_HOLO
    }

    public enum CategoryMode {
        ALL("All card categories"),
        POKEMON("Pokémon"),
        NON_POKEMON("Non-Pokémon");

        private final String label;

        CategoryMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    // Search
    private String search = "";
    private EvolutionStage stage;
    private HoloMode holoMode = HoloMode.ALL;
    private Integer fromReleaseYear;
    private Integer toReleaseYear;
    private List<PokemonType> types = List.of();
    private String setId;
    private String series;
    private String rarity;

    // Numerical ranges
    private Integer minHP;
    private Integer maxHP;
    private Integer minRetreatCost;
    private Integer maxRetreatCost;
    private Integer minCardNumber;
    private Integer maxCardNumber;
    private Set<String> collectedCardIds = Set.of();
    private boolean collectedOnly;
    private CategoryMode categoryMode = CategoryMode.ALL;

    public ArrayList<CardDetails> filterCards(List<CardDetails> cards) {

        ArrayList<CardDetails> results = new ArrayList<>();

        for (CardDetails card : cards) {
            if (matches(card)) {
                results.add(card);
            }
        }

        return results;
    }

    // Stop as soon as one of the selected filters rules out the card.
    public boolean matches(CardDetails card) {

        if (!matchesCategory(card.getCategory())) {
            return false;
        }

        if (!matchesSearch(card)) {
            return false;
        }

        if (collectedOnly && !collectedCardIds.contains(card.getId())) {
            return false;
        }

        if (!inRange(card.getReleaseYear(), fromReleaseYear, toReleaseYear)) {
            return false;
        }

        if (!matchesCardNumber(card.getNumber())) {
            return false;
        }

        if (stage != null && stage != card.getEvolutionStage()) {
            return false;
        }

        if (holoMode == HoloMode.HOLO_ONLY && !card.hasFinish(true)) {
            return false;
        }

        if (holoMode == HoloMode.EXCLUDE_HOLO && !card.hasFinish(false)) {
            return false;
        }

        if (!matchesType(card.getTypes())) {
            return false;
        }

        if (setId != null && !setId.equals(card.getSetId())) {
            return false;
        }

        if (series != null && !series.equalsIgnoreCase(card.getSeries())) {
            return false;
        }

        if (rarity != null && !rarity.equalsIgnoreCase(card.getRarity())) {
            return false;
        }

        if (!inRange(card.getHp(), minHP, maxHP)) {
            return false;
        }

        return inRange(card.getRetreatCost(), minRetreatCost, maxRetreatCost);
    }

    private boolean matchesCategory(Category category) {

        if (categoryMode == CategoryMode.POKEMON) {
            return category == Category.POKEMON;
        }

        if (categoryMode == CategoryMode.NON_POKEMON) {
            return category == Category.TRAINER || category == Category.ENERGY;
        }

        return true;
    }

    // The search box accepts both names and card numbers.
    private boolean matchesSearch(CardDetails card) {

        if (search.isEmpty() || card.getName().toLowerCase(Locale.ROOT).contains(search)) {
            return true;
        }

        String number = card.getNumber();
        return number != null && number.toLowerCase(Locale.ROOT).contains(search);
    }

    private boolean matchesCardNumber(String number) {

        if (minCardNumber == null && maxCardNumber == null) {
            return true;
        }

        if (number == null) {
            return false;
        }

        try {
            int cardNumber = Integer.parseInt(number.trim());
            return inRange(cardNumber, minCardNumber, maxCardNumber);

        } catch (NumberFormatException e) {
            // Numbers with letters cannot be compared to a numeric range.
            return false;
        }
    }

    // A card only needs to match one of the selected types.
    private boolean matchesType(List<PokemonType> cardTypes) {

        if (types.isEmpty()) {
            return true;
        }

        if (cardTypes == null) {
            return false;
        }

        for (PokemonType type : types) {
            if (cardTypes.contains(type)) {
                return true;
            }
        }

        return false;
    }

    private static boolean inRange(Integer value, Integer min, Integer max) {

        if (min == null && max == null) {
            return true;
        }

        if (value == null) {
            return false;
        }

        if (min != null && value < min) {
            return false;
        }

        return max == null || value <= max;
    }

    public void setCategoryMode(CategoryMode categoryMode) {
        this.categoryMode = categoryMode;
    }

    public void setName(String name) {
        search = name == null ? "" : name.strip().toLowerCase(Locale.ROOT);
    }

    public void setStage(EvolutionStage stage) {
        this.stage = stage;
    }

    public void setHoloMode(HoloMode holoMode) {
        this.holoMode = holoMode;
    }

    public void setReleaseYearRange(Integer from, Integer to) {
        fromReleaseYear = from;
        toReleaseYear = to;
    }

    public void setTypes(List<PokemonType> types) {
        this.types = types == null ? new ArrayList<>() : new ArrayList<>(types);
    }

    public void setSetId(String setId) {
        this.setId = setId;
    }

    public void setSeries(String series) {
        this.series = series;
    }

    public void setRarity(String rarity) {
        this.rarity = rarity;
    }

    public void setMinHP(Integer minHP) {
        this.minHP = minHP;
    }

    public void setMaxHP(Integer maxHP) {
        this.maxHP = maxHP;
    }

    public void setMinRetreatCost(Integer minRetreatCost) {
        this.minRetreatCost = minRetreatCost;
    }

    public void setMaxRetreatCost(Integer maxRetreatCost) {
        this.maxRetreatCost = maxRetreatCost;
    }

    public void setMinCardNumber(Integer minCardNumber) {
        this.minCardNumber = minCardNumber;
    }

    public void setMaxCardNumber(Integer maxCardNumber) {
        this.maxCardNumber = maxCardNumber;
    }

    public void setCollectedCardIds(Set<String> collectedCardIds) {
        this.collectedCardIds = collectedCardIds == null ? new HashSet<>() : new HashSet<>(collectedCardIds);
    }

    public void setCollectedOnly(boolean collectedOnly) {
        this.collectedOnly = collectedOnly;
    }
}
