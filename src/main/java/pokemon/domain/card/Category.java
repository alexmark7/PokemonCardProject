package pokemon.domain.card;

// The card categories, in the order they sort
public enum Category {

    POKEMON("Pokémon"),
    TRAINER("Trainer"),
    ENERGY("Energy");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    // Turns text from the file into a category, or null if it is unknown
    public static Category parse(String value) {

        if (value == null) {
            return null;
        }

        String text = value.trim();
        if (text.equalsIgnoreCase("Pokemon")) {
            return POKEMON;
        }
        for (Category category : values()) {
            if (category.displayName.equalsIgnoreCase(text)) {
                return category;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
