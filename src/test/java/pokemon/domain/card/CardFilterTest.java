package pokemon.domain.card;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class CardFilterTest {

    public static void main(String[] args) {
        CardDetails five = card("id-five", "Pikachu", "5");
        CardDetails twelve = card("id-twelve", "Ivysaur", "012");
        CardDetails promo = card("id-promo", "Promo", "RC1");
        CardDetails unnumbered = card("id-missing", "Without a number", null);
        List<CardDetails> cards = List.of(five, twelve, promo, unnumbered);

        CardFilter filter = new CardFilter();
        filter.setMinCardNumber(5);
        filter.setMaxCardNumber(12);
        expectIds(filter.filterCards(cards), "id-five", "id-twelve");

        filter.setMinCardNumber(12);
        filter.setMaxCardNumber(null);
        expectIds(filter.filterCards(cards), "id-twelve");

        filter.setMinCardNumber(null);
        filter.setMaxCardNumber(5);
        expectIds(filter.filterCards(cards), "id-five");

        filter.setMinCardNumber(12);
        filter.setMaxCardNumber(5);
        expectIds(filter.filterCards(cards));

        filter.setMinCardNumber(null);
        filter.setMaxCardNumber(null);
        expectIds(filter.filterCards(cards), "id-five", "id-twelve", "id-promo", "id-missing");

        filter.setCollectedCardIds(Set.of("id-five"));
        filter.setUncollectedOnly(true);
        expectIds(filter.filterCards(cards), "id-twelve", "id-promo", "id-missing");

        filter.setUncollectedOnly(false);
        filter.setName("rc1");
        expectIds(filter.filterCards(cards), "id-promo");

        filter.setName(null);
        CardDetails trainer = new CardDetails("trainer", "Trainer", "10", "set", "Set", "Series",
                Category.TRAINER, null, null, null, null, "Common", false, null);
        expectIds(filter.filterCards(List.of(trainer)), "trainer");
        filter.setTypes(List.of(PokemonType.GRASS));
        expectIds(filter.filterCards(List.of(five, trainer)), "id-five");
        filter.setTypes(List.of());
        filter.setMinHP(60);
        expectIds(filter.filterCards(List.of(five, trainer)), "id-five");
        filter.setMinHP(null);
        filter.setStages(List.of(EvolutionStage.BASIC));
        expectIds(filter.filterCards(List.of(five, trainer)), "id-five");
        filter.setStages(List.of());
        filter.setMaxRetreatCost(1);
        expectIds(filter.filterCards(List.of(five, trainer)), "id-five");
        System.out.println("CardFilter checks passed");
    }

    private static CardDetails card(String id, String name, String number) {
        return new CardDetails(id, name, number, "set", "Set", "Series", Category.POKEMON,
                90, new ArrayList<>(List.of(PokemonType.GRASS)), EvolutionStage.BASIC,
                1, "Common", false, null);
    }

    private static void expectIds(List<CardDetails> cards, String... expected) {
        List<String> actual = cards.stream().map(CardDetails::getId).toList();
        if (!actual.equals(List.of(expected))) {
            throw new AssertionError("Expected " + List.of(expected) + ", got " + actual);
        }
    }
}
