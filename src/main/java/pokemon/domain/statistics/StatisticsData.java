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

/** A read-only view of the collection, independent of JavaFX. */
public record StatisticsData(
        long totalCards, long uniqueCards, long catalogueCards,
        List<ExpansionProgress> expansions,
        List<Breakdown> types, List<Breakdown> conditions,
        List<Breakdown> variants, List<Breakdown> rarities,
        List<OwnedCard> mostOwned, List<Snapshot> history) {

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

    public static StatisticsData fromCollection(CardCatalogue catalogue, List<CollectionCardDetails> rows) {
        long total = 0;
        Map<String, Long> copiesById = new HashMap<>();
        Map<String, Long> types = new LinkedHashMap<>();
        Map<String, Long> conditions = new LinkedHashMap<>();
        Map<String, Long> variants = new LinkedHashMap<>();
        Map<String, Long> rarities = new TreeMap<>();
        Map<LocalDate, List<CollectionCardDetails>> rowsByDate = new TreeMap<>();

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
            copiesById.merge(row.getCardId(), copies, Long::sum);

            String condition = row.getCondition() == null ? "Unspecified" : row.getCondition().toString();
            conditions.merge(condition, copies, Long::sum);
            String finish = row.isHolo() ? "Holo" : "Normal";
            variants.merge(finish, copies, Long::sum);
            String rarity = card.getRarity();
            if (rarity == null || rarity.isBlank()) {
                rarity = "Unspecified";
            }
            rarities.merge(rarity, copies, Long::sum);

            if (card.getCategory() == Category.POKEMON) {
                for (PokemonType type : card.getTypes()) {
                    types.merge(type.toString(), copies, Long::sum);
                }
            } else if (card.getCategory() == Category.TRAINER || card.getCategory() == Category.ENERGY) {
                types.merge("Non-Pokémon", copies, Long::sum);
            }
            LocalDate dateAdded = row.getDateAdded();
            if (dateAdded != null) {
                rowsByDate.computeIfAbsent(dateAdded, date -> new ArrayList<>()).add(row);
            }
        }

        List<OwnedCard> mostOwned = new ArrayList<>();
        Map<String, List<CardDetails>> cardsBySet = new LinkedHashMap<>();
        for (CardDetails card : catalogue.getCards()) {
            cardsBySet.computeIfAbsent(card.getSetId(), id -> new ArrayList<>()).add(card);
            long copies = copiesById.getOrDefault(card.getId(), 0L);
            if (copies > 1) {
                mostOwned.add(new OwnedCard(card.getName(), card.getSetName(), copies));
            }
        }
        mostOwned.sort(Comparator.comparingLong(OwnedCard::quantity).reversed());

        List<ExpansionProgress> expansions = new ArrayList<>();
        for (List<CardDetails> cards : cardsBySet.values()) {
            CardDetails first = cards.getFirst();
            long owned = 0;
            for (CardDetails card : cards) {
                if (copiesById.containsKey(card.getId())) {
                    owned++;
                }
            }
            String series = first.getSeries() == null ? "" : first.getSeries();
            expansions.add(new ExpansionProgress(first.getSetName(), series, owned, cards.size(), first.getSetId()));
        }

        return new StatisticsData(total, copiesById.size(), catalogue.size(), expansions, breakdowns(types),
                breakdowns(conditions), breakdowns(variants), breakdowns(rarities), mostOwned, buildHistory(rowsByDate));
    }

    private static List<Breakdown> breakdowns(Map<String, Long> counts) {
        List<Breakdown> results = new ArrayList<>();
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            results.add(new Breakdown(entry.getKey(), entry.getValue()));
        }
        return results;
    }

    private static List<Snapshot> buildHistory(Map<LocalDate, List<CollectionCardDetails>> rowsByDate) {
        List<Snapshot> history = new ArrayList<>();
        Set<String> datedIds = new HashSet<>();
        long total = 0;
        for (Map.Entry<LocalDate, List<CollectionCardDetails>> day : rowsByDate.entrySet()) {
            for (CollectionCardDetails row : day.getValue()) {
                total += row.getQuantity();
                datedIds.add(row.getCardId());
            }
            history.add(new Snapshot(day.getKey(), total, datedIds.size()));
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
