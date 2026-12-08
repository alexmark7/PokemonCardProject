package pokemon.domain.card;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

// Holds all the cards we loaded
public class CardCatalogue {

    private ArrayList<CardDetails> cards;

    public CardCatalogue() {
        cards = new ArrayList<>();
    }

    public void addCard(CardDetails card) {
        cards.add(card);
    }

    public ArrayList<CardDetails> getCards() {
        // Return a copy so adding or removing cards from it does not change the catalogue.
        // The copy contains the same CardDetails objects; only the list itself is copied.
        return new ArrayList<>(cards);
    }

    public int size() {
        return cards.size();
    }

    // Returns every expansion in the catalogue once, sorted by name and then ID
    public ArrayList<Expansion> getExpansions() {

        ArrayList<Expansion> expansions = new ArrayList<>();
        Set<String> addedSetIds = new HashSet<>();

        for (CardDetails card : cards) {

            if (addedSetIds.add(card.getSetId())) {
                expansions.add(new Expansion(card.getSetId(), card.getSetName()));
            }
        }

        // Sort by name, then by ID if two sets have the same name.
        expansions.sort(Comparator.comparing(Expansion::getName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Expansion::getId, String.CASE_INSENSITIVE_ORDER));

        return expansions;
    }

    // Collects the dropdown choices and highest Pokémon HP from the loaded cards.
    public MenuChoicesAndMaxHp collectMenuChoicesAndMaxHp() {

        List<Expansion> expansions = getExpansions();
        int maxHp = 0;

        // TreeSet keeps each choice once and sorts the choices.
        // EnumSet holds values from one enum. Here, it holds evolution stages.
        // noneOf starts with an empty set, and stages keep their defined order.
        Set<String> series = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> rarities = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<EvolutionStage> stages = EnumSet.noneOf(EvolutionStage.class);
        Set<Integer> retreatCosts = new TreeSet<>();

        for (CardDetails card : cards) {

            boolean isPokemon = card.getCategory() == Category.POKEMON;
            Integer hp = card.getHp();

            if (isPokemon && hp != null) {
                maxHp = Math.max(maxHp, hp);
            }

            String cardSeries = card.getSeries();
            if (cardSeries != null && !cardSeries.isBlank()) {
                series.add(cardSeries);
            }

            String rarity = card.getRarity();
            if (rarity != null && !rarity.isBlank()) {
                rarities.add(rarity);
            }

            if (isPokemon) {
                EvolutionStage stage = card.getEvolutionStage();
                if (stage != null) {
                    stages.add(stage);
                }

                Integer retreatCost = card.getRetreatCost();
                if (retreatCost != null) {
                    retreatCosts.add(retreatCost);
                }
            }
        }

        return new MenuChoicesAndMaxHp(
                List.copyOf(expansions),
                maxHp,
                List.copyOf(series),
                List.copyOf(rarities),
                List.copyOf(stages),
                List.copyOf(retreatCosts)
        );
    }

    public record MenuChoicesAndMaxHp(
            List<Expansion> expansions,
            int maxHp,
            List<String> series,
            List<String> rarities,
            List<EvolutionStage> evolutionStages,
            List<Integer> retreatCosts
    ) {}

    public static ArrayList<CardDetails> sortCards(
            List<CardDetails> cards,
            String sortBy,
            boolean ascending
    ) {
        ArrayList<CardDetails> results = new ArrayList<>(cards);

        Comparator<CardDetails> comparator = switch (sortBy.toLowerCase(Locale.ROOT)) {
            case "name" ->
                    Comparator.comparing(CardDetails::getName,
                            Comparator.nullsFirst(Comparator.naturalOrder()));

            case "stage" ->
                    Comparator.comparing(CardDetails::getEvolutionStage,
                            Comparator.nullsFirst(Comparator.naturalOrder()));

            case "variant" ->
                    Comparator.comparing(card -> card.isHolo() ? "Holo" : "Normal");

            case "hp" ->
                    Comparator.comparing(CardDetails::getHp,
                            Comparator.nullsFirst(Comparator.naturalOrder()));

            case "retreatcost" ->
                    Comparator.comparing(CardDetails::getRetreatCost,
                            Comparator.nullsFirst(Comparator.naturalOrder()));

            case "type" ->
                    Comparator.comparing(CardDetails::getTypesText);

            case "expansion" ->
                    Comparator.comparing(CardDetails::getSetName,
                            Comparator.nullsFirst(Comparator.naturalOrder()));

            case "set" ->
                    Comparator.comparing(CardDetails::getSetId,
                            Comparator.nullsFirst(Comparator.naturalOrder()));

            default ->
                    throw new IllegalArgumentException("Invalid sorting option");
        };

        if (!ascending) {
            comparator = comparator.reversed();
        }

        results.sort(comparator);
        return results;
    }

}
