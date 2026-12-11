package pokemon.domain.card;

// A card's evolution stage.
// Basic, Stage 1, Stage 2, VMAX and VSTAR sort first in this order,
// then the other stages alphabetically
public enum EvolutionStage {

    BASIC("Basic"),
    STAGE_1("Stage 1"),
    STAGE_2("Stage 2"),
    VMAX("VMAX"),
    VSTAR("VSTAR"),

    BABY("Baby"),
    BREAK("BREAK"),
    LEVEL_UP("LEVEL-UP"),
    MEGA("Mega"),
    RESTORED("Restored"),
    V_UNION("V-UNION");

    private final String displayName;

    EvolutionStage(String displayName) {
        this.displayName = displayName;
    }

    // Turns text from the file into a stage, or null if it is unknown
    public static EvolutionStage parse(String value) {

        if (value == null) {
            return null;
        }

        String text = value.trim();
        if (text.equalsIgnoreCase("Stage1")) {
            return STAGE_1;
        }
        if (text.equalsIgnoreCase("Stage2")) {
            return STAGE_2;
        }
        for (EvolutionStage stage : values()) {
            if (stage.displayName.equalsIgnoreCase(text)) {
                return stage;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
