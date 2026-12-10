package pokemon.domain.statistics;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** A read-only view of the collection, independent of JavaFX. */
public record StatisticsData(
        long totalCards, long uniqueCards, long catalogueCards,
        List<ExpansionProgress> expansions,
        List<Breakdown> types, List<Breakdown> conditions,
        List<Breakdown> variants, List<Breakdown> rarities,
        List<OwnedCard> mostOwned, List<Snapshot> history) {

    public StatisticsData {
        if (uniqueCards < 0 || totalCards < uniqueCards || catalogueCards < uniqueCards) {
            throw new IllegalArgumentException("Invalid collection totals");
        }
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

    public record ExpansionProgress(String name, String series, long owned, long total,
                                    String logoUrl, String setId) {
        public ExpansionProgress(String name, String series, long owned, long total, String logoUrl) {
            this(name, series, owned, total, logoUrl, null);
        }
        public ExpansionProgress {
            Objects.requireNonNull(name);
            Objects.requireNonNull(series);
            if (owned < 0 || total < owned) throw new IllegalArgumentException("Invalid expansion counts");
        }
        public double completion() { return total == 0 ? 0 : (double) owned / total; }
        public long missing() { return total - owned; }
        public boolean complete() { return total > 0 && owned == total; }
    }

    /** Counts of physical copies, not unique catalogue entries. Color is CSS hex. */
    public record Breakdown(String name, long count, String color) {
        public Breakdown {
            Objects.requireNonNull(name);
            if (count < 0) throw new IllegalArgumentException("Negative count");
        }
    }

    /** All copies of one catalogue printing, grouped across conditions and variants. */
    public record OwnedCard(String name, String details, long quantity) { }

    /** End-of-day collection totals. Save a snapshot after every successful change. */
    public record Snapshot(LocalDate date, long total, long unique) {
        public Snapshot {
            Objects.requireNonNull(date);
            if (unique < 0 || total < unique) throw new IllegalArgumentException("Invalid snapshot totals");
        }
    }
}
