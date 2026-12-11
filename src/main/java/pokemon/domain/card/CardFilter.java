package pokemon.domain.card;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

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
        if (categoryMode == CategoryMode.POKEMON && category != Category.POKEMON) {
            return false;
        }
        if (categoryMode == CategoryMode.NON_POKEMON && category != Category.TRAINER && category != Category.ENERGY) {
            return false;
        }

        // Search
        if (!search.isEmpty()) {
            boolean matchesName = card.getName().toLowerCase(Locale.ROOT).contains(search);
            boolean matchesNumber = card.getNumber() != null
                    && card.getNumber().toLowerCase(Locale.ROOT).contains(search);

            if (!matchesName && !matchesNumber) {
                return false;
            }
        }

        if (collectedOnly && !collectedCardIds.contains(card.getId())) {
            return false;
        }

        if (!inRange(card.getReleaseYear(), fromReleaseYear, toReleaseYear)) {
            return false;
        }

        if (minCardNumber != null || maxCardNumber != null) {
            if (card.getNumber() == null) {
                return false;
            }
            try {
                int cardNumber = Integer.parseInt(card.getNumber().trim());
                if (!inRange(cardNumber, minCardNumber, maxCardNumber)) {
                    return false;
                }
            } catch (NumberFormatException exception) {
                return false;
            }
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

        // Pokemon types
        List<PokemonType> cardTypes = card.getTypes();

        if (!types.isEmpty()
                && (cardTypes == null || Collections.disjoint(types, cardTypes))) {
            return false;
        }

        if (setId != null && !setId.equals(card.getSetId())) {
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

        if (!inRange(card.getHp(), minHP, maxHP)) {
            return false;
        }
        return inRange(card.getRetreatCost(), minRetreatCost, maxRetreatCost);
    }

    private static boolean inRange(Integer value, Integer min, Integer max) {
        if (min == null && max == null) {
            return true;
        }
        return value != null && (min == null || value >= min) && (max == null || value <= max);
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
