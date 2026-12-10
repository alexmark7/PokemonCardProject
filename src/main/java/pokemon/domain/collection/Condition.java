package pokemon.domain.collection;

// The conditions a card can be in, in the order they sort
public enum Condition {

    MINT("Mint"),
    NEAR_MINT("Near Mint"),
    EXCELLENT("Excellent"),
    GOOD("Good"),
    LIGHT_PLAYED("Light Played"),
    PLAYED("Played"),
    POOR("Poor"),
    DAMAGED("Damaged");

    private String displayName;

    Condition(String displayName) {
        this.displayName = displayName;
    }

    // Turns text from the saved file into a condition, or null if it is unknown
    public static Condition parse(String value) {

        if (value == null) {
            return null;
        }

        for (Condition condition : values()) {
            if (condition.displayName.equalsIgnoreCase(value.trim())) {
                return condition;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
