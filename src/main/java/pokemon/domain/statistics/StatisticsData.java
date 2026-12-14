package pokemon.domain.statistics;

import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.card.Category;
import pokemon.domain.card.PokemonType;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.collection.Condition;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

// Holds the totals shown on the statistics page
public record StatisticsData(
        long totalCards,
        long uniqueCards,
        long catalogueCards,
        List<ExpansionProgress> expansions,
        List<Breakdown> types,
        List<Breakdown> conditions,
        List<Breakdown> variants,
        List<Breakdown> rarities,
        List<OwnedCard> mostOwned,
        List<Snapshot> history) {

    public StatisticsData {
        expansions = List.copyOf(expansions);
        types = List.copyOf(types);
        conditions = List.copyOf(conditions);
        variants = List.copyOf(variants);
        rarities = List.copyOf(rarities);
        mostOwned = List.copyOf(mostOwned);
        history = List.copyOf(history);
    }

    public static StatisticsData empty() {
        return new StatisticsData(0, 0, 0, List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of());
    }

    public static StatisticsData fromCollection(
            CardCatalogue catalogue, List<CollectionCardDetails> rows) {

        long total = 0;
        Map<String, Long> copiesById = new HashMap<>();
        Map<String, Long> types = new LinkedHashMap<>();
        Map<String, Long> conditions = new LinkedHashMap<>();
        Map<String, Long> variants = new LinkedHashMap<>();
        Map<String, Long> rarities = new TreeMap<>();

        // Show all types, conditions and variants even if the user owns none.
        for (PokemonType type : PokemonType.values()) {
            types.put(type.toString(), 0L);
        }
        types.put("Non-Pokémon", 0L);

        for (Condition condition : Condition.values()) {
            conditions.put(condition.toString(), 0L);
        }
        conditions.put("Unspecified", 0L);

        variants.put("Normal", 0L);
        variants.put("Holo", 0L);

        for (CollectionCardDetails row : rows) {

            CardDetails card = row.getCard();
            long copies = row.getQuantity();

            total += copies;
            addCopies(copiesById, row.getCardId(), copies);

            String condition = "Unspecified";
            if (row.getCondition() != null) {
                condition = row.getCondition().toString();
            }
            addCopies(conditions, condition, copies);

            String variant = row.isHolo() ? "Holo" : "Normal";
            addCopies(variants, variant, copies);

            String rarity = card.getRarity();
            if (rarity == null || rarity.isBlank()) {
                rarity = "Unspecified";
            }
            addCopies(rarities, rarity, copies);

            // A Pokémon with two types counts towards both.
            Category category = card.getCategory();

            if (category == Category.POKEMON) {
                for (PokemonType type : card.getTypes()) {
                    addCopies(types, type.toString(), copies);
                }
            } else if (category == Category.TRAINER || category == Category.ENERGY) {
                addCopies(types, "Non-Pokémon", copies);
            }
        }

        List<CardDetails> cards = catalogue.getCards();

        return new StatisticsData(
                total,
                copiesById.size(),
                cards.size(),
                expansionProgress(cards, copiesById),
                breakdowns(types),
                breakdowns(conditions),
                breakdowns(variants),
                breakdowns(rarities),
                mostOwnedCards(cards, copiesById),
                buildHistory(rows)
        );
    }

    private static void addCopies(Map<String, Long> counts, String key, long copies) {

        long previous = counts.getOrDefault(key, 0L);
        counts.put(key, previous + copies);
    }

    // Only show cards where the user owns more than one copy.
    private static List<OwnedCard> mostOwnedCards(
            List<CardDetails> cards, Map<String, Long> copiesById) {

        List<OwnedCard> mostOwned = new ArrayList<>();

        for (CardDetails card : cards) {

            long copies = copiesById.getOrDefault(card.getId(), 0L);

            if (copies > 1) {
                mostOwned.add(new OwnedCard(card.getName(), card.getSetName(), copies));
            }
        }

        mostOwned.sort(Comparator.comparingLong(OwnedCard::quantity).reversed());
        return mostOwned;
    }

    // Each card counts once towards completing a set, even if we own several copies.
    private static List<ExpansionProgress> expansionProgress(
            List<CardDetails> cards, Map<String, Long> copiesById) {

        Map<String, List<CardDetails>> cardsBySet = new LinkedHashMap<>();

        for (CardDetails card : cards) {

            String setId = card.getSetId();

            if (!cardsBySet.containsKey(setId)) {
                cardsBySet.put(setId, new ArrayList<>());
            }

            cardsBySet.get(setId).add(card);
        }

        List<ExpansionProgress> expansions = new ArrayList<>();

        for (List<CardDetails> setCards : cardsBySet.values()) {

            long owned = 0;

            for (CardDetails card : setCards) {
                if (copiesById.containsKey(card.getId())) {
                    owned++;
                }
            }

            CardDetails first = setCards.getFirst();
            String series = first.getSeries();

            if (series == null) {
                series = "";
            }

            expansions.add(new ExpansionProgress(
                    first.getSetName(), series, owned, setCards.size(), first.getSetId()));
        }

        return expansions;
    }

    private static List<Breakdown> breakdowns(Map<String, Long> counts) {

        List<Breakdown> results = new ArrayList<>();

        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            results.add(new Breakdown(entry.getKey(), entry.getValue()));
        }

        return results;
    }

    private static List<Snapshot> buildHistory(List<CollectionCardDetails> rows) {

        // TreeMap keeps the dates in order for the growth chart.
        Map<LocalDate, List<CollectionCardDetails>> rowsByDate = new TreeMap<>();

        for (CollectionCardDetails row : rows) {

            LocalDate date = row.getDateAdded();

            if (date == null) {
                continue;
            }

            if (!rowsByDate.containsKey(date)) {
                rowsByDate.put(date, new ArrayList<>());
            }

            rowsByDate.get(date).add(row);
        }

        List<Snapshot> history = new ArrayList<>();
        Set<String> datedIds = new HashSet<>();
        long total = 0;

        for (LocalDate date : rowsByDate.keySet()) {

            for (CollectionCardDetails row : rowsByDate.get(date)) {
                total += row.getQuantity();
                datedIds.add(row.getCardId());
            }

            history.add(new Snapshot(date, total, datedIds.size()));
        }

        return history;
    }

    public record ExpansionProgress(String name, String series, long owned, long total, String setId) {
        public double completion() {
            return (double) owned / total;
        }

        public long missing() {
            return total - owned;
        }

        public boolean complete() {
            return owned == total;
        }
    }

    /** Counts of physical copies, not unique catalogue entries. */
    public record Breakdown(String name, long count) { }

    /** All copies of one catalogue printing, grouped across conditions and variants. */
    public record OwnedCard(String name, String details, long quantity) { }

    /** Running totals of currently owned copies with known dates. */
    public record Snapshot(LocalDate date, long total, long unique) { }
}
