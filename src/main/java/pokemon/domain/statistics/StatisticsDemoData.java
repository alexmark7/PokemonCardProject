package pokemon.domain.statistics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import static pokemon.domain.statistics.StatisticsData.*;

/** Only for previewing the design. Never use as real collection data. */
public final class StatisticsDemoData {
    private StatisticsDemoData() { }
    public static StatisticsData create() {
        var expansions = List.of(
            new ExpansionProgress("Base Set", "Base", 87, 102, null),
            new ExpansionProgress("Jungle", "Base", 64, 64, null),
            new ExpansionProgress("Fossil", "Base", 43, 62, null),
            new ExpansionProgress("Scarlet & Violet", "Scarlet & Violet", 143, 258, null),
            new ExpansionProgress("Paldea Evolved", "Scarlet & Violet", 92, 279, null),
            new ExpansionProgress("Obsidian Flames", "Scarlet & Violet", 174, 230, null),
            new ExpansionProgress("151", "Scarlet & Violet", 186, 207, null),
            new ExpansionProgress("Paradox Rift", "Scarlet & Violet", 32, 266, null));
        var types = List.of(new Breakdown("Water",192,"#477ead"), new Breakdown("Grass",163,"#648448"),
            new Breakdown("Psychic",148,"#9565a2"), new Breakdown("Fire",135,"#c46b48"),
            new Breakdown("Lightning",126,"#b58d35"), new Breakdown("Colorless",108,"#92928d"),
            new Breakdown("Fighting",96,"#a77654"), new Breakdown("Darkness",87,"#4d4d5c"),
            new Breakdown("Metal",65,"#85939e"), new Breakdown("Dragon",58,"#8573a9"),
            new Breakdown("Fairy",38,"#cb94b7"), new Breakdown("Other / no type",270,"#b1a58f"));
        var conditions = List.of(new Breakdown("Mint",104,"#348568"), new Breakdown("Near Mint",684,"#648448"),
            new Breakdown("Excellent",357,"#387bb1"), new Breakdown("Good",193,"#8d801e"),
            new Breakdown("Light Played",74,"#b77b22"), new Breakdown("Played",45,"#bd6b48"),
            new Breakdown("Poor",29,"#b45a68"));
        var variants = List.of(new Breakdown("Normal",906,"#354f89"), new Breakdown("Holo",342,"#b6a16e"),
            new Breakdown("Reverse Holo",178,"#8c79b0"), new Breakdown("Special",60,"#73a79b"));
        var rarities = List.of(new Breakdown("Common",480,null), new Breakdown("Uncommon",352,null),
            new Breakdown("Rare",251,null), new Breakdown("Double Rare",164,null), new Breakdown("Ultra Rare",116,null),
            new Breakdown("Illustration Rare",67,null), new Breakdown("Special Illustration Rare",39,null),
            new Breakdown("Hyper Rare",17,null));
        var mostOwned = List.of(new OwnedCard("Pikachu","Base Set",12), new OwnedCard("Charmander","Base Set",9),
            new OwnedCard("Eevee","Jungle",8), new OwnedCard("Squirtle","Base Set",7));
        var history = new ArrayList<Snapshot>();
        LocalDate today = LocalDate.now();
        // 400 days of artificial snapshots, ending at today's demo totals.
        for (int i = 0; i <= 400; i++) {
            double fraction = Math.pow(i / 400.0, 1.35);
            history.add(new Snapshot(today.minusDays(400L-i), Math.round(1486*fraction), Math.round(1124*fraction)));
        }
        return new StatisticsData(1486,1124,20000,expansions,types,conditions,variants,rarities,mostOwned,history);
    }
}
