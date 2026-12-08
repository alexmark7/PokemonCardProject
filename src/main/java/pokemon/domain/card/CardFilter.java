package pokemon.domain.card;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class CardFilter {

    // Search
    private String name;
    private List<EvolutionStage> stages = new ArrayList<>();
    private Boolean holo;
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

        // Search
        if (name != null && !name.isBlank()) {
            String query = name.trim().toLowerCase(Locale.ROOT);
            boolean matchesName = card.getName().toLowerCase(Locale.ROOT).contains(query);
            boolean matchesNumber = card.getNumber().toLowerCase(Locale.ROOT).contains(query);

            if (!matchesName && !matchesNumber){
                return false;
            }
        }

        // Evolution stage
        if (!stages.isEmpty() && !stages.contains(card.getEvolutionStage())) {
            return false;
        }

        // Holographic
        if (holo != null && holo != card.isHolo()) {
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
}
