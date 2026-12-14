package pokemon.domain.card;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Holds all the cards we loaded
public class CardCatalogue {

    private static final Pattern CARD_NUMBER_PARTS = Pattern.compile("\\d+|\\D+");

    private final ArrayList<CardDetails> cards;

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

    // Sort a copy so the catalogue keeps its original order.
    public static ArrayList<CardDetails> sortCards(
            List<CardDetails> cards, String sortBy, boolean ascending) {

        ArrayList<CardDetails> results = new ArrayList<>(cards);
        String sortKey = sortBy.toLowerCase(Locale.ROOT);

        Comparator<CardDetails> comparator;

        switch (sortKey) {
            case "name":
                comparator = Comparator.comparing(CardDetails::getName,
                        Comparator.nullsFirst(Comparator.naturalOrder()));
                break;

            case "stage":
                comparator = Comparator.comparing(CardDetails::getEvolutionStage,
                        Comparator.nullsFirst(Comparator.naturalOrder()));
                break;

            case "variant":
                comparator = Comparator.comparing(card -> card.isHolo() ? "Holo" : "Normal");
                break;

            case "hp":
                comparator = Comparator.comparing(CardDetails::getHp,
                        Comparator.nullsFirst(Comparator.naturalOrder()));
                break;

            case "retreatcost":
                comparator = Comparator.comparing(CardDetails::getRetreatCost,
                        Comparator.nullsFirst(Comparator.naturalOrder()));
                break;

            case "type":
                comparator = Comparator.comparing(CardDetails::getTypesText);
                break;

            case "expansion":
                comparator = Comparator.comparing(CardDetails::getSetName,
                        Comparator.nullsFirst(Comparator.naturalOrder()));
                break;

            case "set":
                comparator = Comparator.comparing(CardDetails::getSetId,
                        Comparator.nullsFirst(Comparator.naturalOrder()));
                break;

            case "releaseyear":
            case "release year":
            case "release year and number":
                sortByReleaseYear(results, ascending);
                return results;

            default:
                throw new IllegalArgumentException("Invalid sorting option");
        }

        if (!ascending) {
            comparator = comparator.reversed();
        }

        results.sort(comparator);
        return results;
    }

    // Only the year changes direction. Cards in the same year stay in number order.
    private static void sortByReleaseYear(List<CardDetails> cards, boolean ascending) {

        Comparator<Integer> yearOrder = Comparator.naturalOrder();

        if (!ascending) {
            yearOrder = Comparator.reverseOrder();
        }

        Comparator<CardDetails> byYear = Comparator.comparing(
                CardDetails::getReleaseYear, Comparator.nullsLast(yearOrder));

        Comparator<CardDetails> byNumber = Comparator.comparing(
                CardDetails::getNumber, Comparator.nullsLast(CardCatalogue::compareCardNumbers));

        Comparator<CardDetails> bySet = Comparator.comparing(
                CardDetails::getSetId, Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));

        Comparator<CardDetails> byId = Comparator.comparing(
                CardDetails::getId, Comparator.nullsFirst(Comparator.naturalOrder()));

        cards.sort(byYear.thenComparing(byNumber).thenComparing(bySet).thenComparing(byId));
    }

    // Compare the letters and digits separately so TG2 comes before TG10.
    private static int compareCardNumbers(String first, String second) {
        Matcher firstParts = CARD_NUMBER_PARTS.matcher(first);
        Matcher secondParts = CARD_NUMBER_PARTS.matcher(second);

        while (firstParts.find()) {

            if (!secondParts.find()) {
                return 1;
            }

            String firstPart = firstParts.group();
            String secondPart = secondParts.group();
            boolean firstNumeric = Character.isDigit(firstPart.charAt(0));
            boolean secondNumeric = Character.isDigit(secondPart.charAt(0));

            int comparison;
            if (firstNumeric && secondNumeric) {
                BigInteger firstNumber = new BigInteger(firstPart);
                BigInteger secondNumber = new BigInteger(secondPart);
                comparison = firstNumber.compareTo(secondNumber);
            } else {
                comparison = firstPart.compareToIgnoreCase(secondPart);
            }

            if (comparison != 0) {
                return comparison;
            }
        }

        if (secondParts.find()) {
            return -1;
        }

        return first.compareToIgnoreCase(second);
    }

}
