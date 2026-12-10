package pokemon.domain.card;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class CardFilter {

    public enum HoloMode { ALL, HOLO_ONLY, EXCLUDE_HOLO }
    public enum CategoryMode {
        ALL("All card categories"), POKEMON("Pokémon"), NON_POKEMON("Non-Pokémon");

        private final String label;

        CategoryMode(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    // Search
    private String name;
    private List<EvolutionStage> stages = new ArrayList<>();
    private Boolean holo;
    private HoloMode holoMode = HoloMode.ALL;
    private Integer fromReleaseYear;
    private Integer toReleaseYear;
    private List<PokemonType> types = new ArrayList<>();
    private List<String> expansions = new ArrayList<>();
    private List<String> sets = new ArrayList<>();
    private String series;
    private String rarity;

    // Numerical ranges
    private Integer minHP;
    private Integer maxHP;
    private Integer minRetreatCost;
    private Integer maxRetreatCost;
    private Integer minCardNumber;
    private Integer maxCardNumber;
    private Set<String> collectedCardIds = new HashSet<>();
    private boolean collectedOnly;
    private CategoryMode categoryMode = CategoryMode.ALL;

    public void setCategoryMode(CategoryMode categoryMode) {
        this.categoryMode = categoryMode;
    }

    public ArrayList<CardDetails> filterCards(List<CardDetails> cards) {
        ArrayList<CardDetails> results = new ArrayList<>();
        for (CardDetails card : cards) {
            if (matches(card)) {
                results.add(card);
            }
        }
        return results;
    }

    public boolean matches(CardDetails card) {
        Category category = card.getCategory();
        if ((categoryMode == CategoryMode.POKEMON && category != Category.POKEMON)
                || (categoryMode == CategoryMode.NON_POKEMON && category != Category.TRAINER && category != Category.ENERGY)) {
            return false;
        }

        // Search
        if (name != null && !name.isBlank()) {
            String query = name.trim().toLowerCase(Locale.ROOT);
            boolean matchesName = card.getName().toLowerCase(Locale.ROOT).contains(query);
            boolean matchesNumber = card.getNumber() != null
                    && card.getNumber().toLowerCase(Locale.ROOT).contains(query);

            if (!matchesName && !matchesNumber){
                return false;
            }
        }

        if (collectedOnly && !collectedCardIds.contains(card.getId())) {
            return false;
        }

        if (fromReleaseYear != null || toReleaseYear != null) {
            Integer releaseYear = card.getReleaseYear();
            if (releaseYear == null
                    || (fromReleaseYear != null && releaseYear < fromReleaseYear)
                    || (toReleaseYear != null && releaseYear > toReleaseYear)) {
                return false;
            }
        }

        if (minCardNumber != null || maxCardNumber != null) {
            if (card.getNumber() == null) {
                return false;
            }
            try {
                int cardNumber = Integer.parseInt(card.getNumber().trim());
                if ((minCardNumber != null && cardNumber < minCardNumber)
                        || (maxCardNumber != null && cardNumber > maxCardNumber)) {
                    return false;
                }
            } catch (NumberFormatException exception) {
                return false;
            }
        }

        // Evolution stage
        if (!stages.isEmpty() && !stages.contains(card.getEvolutionStage())) {
            return false;
        }

        // Holographic
        if (holo != null && !card.hasFinish(holo)) {
            return false;
        }

        // Pokemon types
        List<PokemonType> cardTypes = card.getTypes();

        if (!types.isEmpty()
                && (cardTypes == null || Collections.disjoint(types, cardTypes))) {
            return false;
        }

        // Expansions
        if (!expansions.isEmpty()
                && !expansions.contains(card.getSetName())) {
            return false;
        }

        // Sets
        if (!sets.isEmpty() && !sets.contains(card.getSetId())) {
            return false;
        }

        // Series
        if (series != null && !series.equalsIgnoreCase(card.getSeries())) {
            return false;
        }

        // Rarity
        if (rarity != null && !rarity.equalsIgnoreCase(card.getRarity())) {
            return false;
        }

        // HP range
        if (minHP != null || maxHP != null) {
            Integer hp = card.getHp();

            if (hp == null
                    || (minHP != null && hp < minHP)
                    || (maxHP != null && hp > maxHP)) {
                return false;
            }
        }

        // Retreat cost range
        if (minRetreatCost != null || maxRetreatCost != null) {
            Integer retreatCost = card.getRetreatCost();

            if (retreatCost == null
                    || (minRetreatCost != null && retreatCost < minRetreatCost)
                    || (maxRetreatCost != null && retreatCost > maxRetreatCost)) {
                return false;
            }
        }

        return true;
    }

    public String getName() {
        return name;
    }

    public List<EvolutionStage> getStages() {
        return stages;
    }

    public Boolean getHolo() {
        return holo;
    }

    public List<PokemonType> getTypes() {
        return types;
    }

    public List<String> getExpansions() {
        return expansions;
    }

    public List<String> getSets() {
        return sets;
    }

    public String getSeries() {
        return series;
    }

    public String getRarity() {
        return rarity;
    }

    public Integer getMinHP() {
        return minHP;
    }

    public Integer getMaxHP() {
        return maxHP;
    }

    public Integer getMinRetreatCost() {
        return minRetreatCost;
    }

    public Integer getMaxRetreatCost() {
        return maxRetreatCost;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setStages(List<EvolutionStage> stages) {
        this.stages = stages == null ? new ArrayList<>() : new ArrayList<>(stages);
    }

    public void setHolo(Boolean holo) {
        this.holo = holo;
        this.holoMode = holo == null ? HoloMode.ALL : (holo ? HoloMode.HOLO_ONLY : HoloMode.EXCLUDE_HOLO);
    }

    public HoloMode getHoloMode() { return holoMode; }

    public void setHoloMode(HoloMode holoMode) {
        this.holoMode = holoMode == null ? HoloMode.ALL : holoMode;
        this.holo = this.holoMode == HoloMode.ALL ? null : this.holoMode == HoloMode.HOLO_ONLY;
    }

    public void setReleaseYearRange(Integer from, Integer to) {
        fromReleaseYear = from;
        toReleaseYear = to;
    }

    public void setTypes(List<PokemonType> types) {
        this.types = types == null ? new ArrayList<>() : new ArrayList<>(types);
    }

    public void setExpansions(List<String> expansions) {
        this.expansions = expansions == null ? new ArrayList<>() : new ArrayList<>(expansions);
    }

    public void setSets(List<String> sets) {
        this.sets = sets == null ? new ArrayList<>() : new ArrayList<>(sets);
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
