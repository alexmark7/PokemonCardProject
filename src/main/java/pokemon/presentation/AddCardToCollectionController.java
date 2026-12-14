package pokemon.presentation;

import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.card.EvolutionStage;
import pokemon.domain.card.PokemonType;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.collection.Condition;
import pokemon.persistence.UserFileReader;
import pokemon.persistence.WishlistFile;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// Controller for the AddCardToCollection popup.
public class AddCardToCollectionController {

    // Each condition row stores separate counts for the two finishes.
    private static final int NORMAL = 0;
    private static final int HOLO = 1;

    private static final double PREVIEW_RENDER_SCALE = 3;
    private static final double PREVIEW_CORNER_RADIUS = 12;
    private static final double TYPE_SYMBOL_SIZE = 15;

    @FXML
    private Text cardName;

    @FXML
    private Text cardSet;

    @FXML
    private Text cardSeries;

    @FXML
    private Text cardStats;

    @FXML
    private Text cardRarity;

    @FXML
    private Text cardEvolvesFrom;

    @FXML
    private Text cardEvolvesTo;

    @FXML
    private HBox typeBadges;

    @FXML
    private ImageView cardImage;

    @FXML
    private StackPane cardImagePane;

    @FXML
    private ToggleButton normalVariant;

    @FXML
    private ToggleButton holoVariant;

    @FXML
    private ToggleButton wishlistStar;

    @FXML
    private Label normalDraftQuantity;

    @FXML
    private Label holoDraftQuantity;

    @FXML
    private Label totalOwned;

    @FXML
    private Label normalOwned;

    @FXML
    private Label holoOwned;

    @FXML
    private VBox conditions;

    @FXML
    private Button addButton;

    @FXML
    private Button removeAllButton;

    @FXML
    private Label addStatus;

    private List<ConditionRow> conditionRows;
    private HoloSheen artwork;
    private PopupManager popupManager;
    private CardDetails card;
    private CardCatalogue catalogue;
    private List<CollectionCardDetails> savedEntries = List.of();
    private boolean collectionReadable;
    private Runnable onSaved = () -> {};
    private Runnable onWishlistChanged = () -> {};
    private Set<String> wishlist = Set.of();

    @FXML
    private void initialize() {
        cardImage.setSmooth(true);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(cardImage.layoutBoundsProperty().map(Bounds::getWidth));
        clip.heightProperty().bind(cardImage.layoutBoundsProperty().map(Bounds::getHeight));
        double arc = 2 * PREVIEW_CORNER_RADIUS * PREVIEW_RENDER_SCALE;
        clip.setArcWidth(arc);
        clip.setArcHeight(arc);
        cardImage.setClip(clip);
        artwork = new HoloSheen(cardImage, PREVIEW_RENDER_SCALE, true);
        cardImagePane.getChildren().setAll(artwork.view());

        conditionRows = new ArrayList<>();
        for (Condition condition : Condition.values()) {
            conditionRows.add(createConditionRow(condition));
        }
        conditionRows.add(createConditionRow(null));
        normalVariant.managedProperty().bind(normalVariant.visibleProperty());
        holoVariant.managedProperty().bind(holoVariant.visibleProperty());
        normalVariant.setOnAction(event -> selectFinish(false));
        holoVariant.setOnAction(event -> selectFinish(true));
        selectFinish(false);
    }

    public void setPopupManager(PopupManager popupManager) {
        this.popupManager = popupManager;
    }

    public void setCard(CardCatalogue catalogue, CardDetails card) {
        this.catalogue = catalogue;
        this.card = card;
        try {
            wishlist = WishlistFile.read();
            wishlistStar.setDisable(false);
        } catch (IOException exception) {
            wishlist = Set.of();
            wishlistStar.setDisable(true);
        }
        cardName.setText(card.getName());

        List<String> setDetails = new ArrayList<>();
        addDetail(setDetails, "#", card.getNumber());
        addDetail(setDetails, "", card.getSetName());
        showDetails(cardSet, setDetails);

        List<String> seriesDetails = new ArrayList<>();
        addDetail(seriesDetails, "Series: ", card.getSeries());
        addDetail(seriesDetails, "", card.getReleaseYear());
        showDetails(cardSeries, seriesDetails);

        List<String> stats = new ArrayList<>();
        addDetail(stats, "HP ", card.getHp());
        addDetail(stats, "", card.getEvolutionStage());
        addDetail(stats, "Retreat ", card.getRetreatCost());
        showDetails(cardStats, stats);
        CardDetails.Evolution evolution = card.getEvolution();
        String fromLabel = card.getEvolutionStage() == EvolutionStage.RESTORED ? "Restored from: " : "Evolves from: ";
        showEvolution(cardEvolvesFrom, fromLabel, evolution.from());
        showEvolution(cardEvolvesTo, "Evolves to: ", evolution.to());

        try {
            loadQuantities(UserFileReader.readCardEntries(catalogue, card));
            collectionReadable = true;
        } catch (IOException exception) {
            loadQuantities(List.of());
            collectionReadable = false;
        }
        normalVariant.setVisible(card.hasFinish(false));
        holoVariant.setVisible(card.hasFinish(true));
        selectFinish(card.isHolo());
        addStatus.setText("");
        if (!collectionReadable) {
            addStatus.setText("Could not read data/collection.csv.");
        } else if (wishlistStar.isDisabled()) {
            addStatus.setText("Could not read your Wishlist.");
        }

        showTypeBadges(card.getTypes());

        String imagePath = card.getImagePath();
        if (imagePath != null && !imagePath.isBlank()) {
            cardImage.setImage(new Image(Path.of(imagePath).toUri().toString(), true));
        } else {
            cardImage.setImage(null);
        }
    }

    void setOnSaved(Runnable onSaved) {
        this.onSaved = onSaved;
    }

    void showFinish(boolean holo) {
        if (card.hasFinish(holo)) {
            selectFinish(holo);
        }
    }

    void setOnWishlistChanged(Runnable onWishlistChanged) {
        this.onWishlistChanged = onWishlistChanged;
    }

    @FXML
    private void toggleWishlist() {
        try {
            wishlist = WishlistFile.setStarred(wishlistKey(), wishlistStar.isSelected());
            addStatus.setText(collectionReadable ? "" : "Could not read data/collection.csv.");
            onWishlistChanged.run();
        } catch (IOException exception) {
            addStatus.setText("Could not save your Wishlist.");
        }
        refreshWishlistStar();
    }

    private String wishlistKey() {
        return WishlistFile.entry(card.getId(), holoVariant.isSelected());
    }

    private void refreshWishlistStar() {
        boolean starred = wishlist.contains(wishlistKey());
        wishlistStar.setSelected(starred);
        wishlistStar.setText(starred ? "★ Wishlist" : "☆ Wishlist");
        String finish = holoVariant.isSelected() ? holoVariant.getText() : normalVariant.getText();
        wishlistStar.setAccessibleText((starred ? "Remove " : "Add ") + finish
                + (starred ? " from Wishlist" : " to Wishlist"));
    }

    private ConditionRow createConditionRow(Condition condition) {
        String conditionName = condition == null ? "Unspecified" : condition.toString();
        Region dot = new Region();
        dot.getStyleClass().addAll("collection-condition-dot",
                "condition-" + conditionName.toLowerCase(Locale.ROOT).replace(' ', '-'));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button minus = new Button("−");
        minus.getStyleClass().add("collection-stepper");
        minus.setAccessibleText("Decrease " + conditionName + " quantity");
        Button plus = new Button("+");
        plus.getStyleClass().add("collection-stepper");
        plus.setAccessibleText("Increase " + conditionName + " quantity");
        Label quantity = new Label();
        quantity.getStyleClass().add("collection-quantity");
        Label owned = new Label();
        owned.getStyleClass().add("collection-condition-owned");
        Label name = new Label(conditionName);
        name.setLabelFor(quantity);
        HBox layout = new HBox(8, dot, name, spacer, owned, minus, quantity, plus);
        ConditionRow row = new ConditionRow(condition, layout, owned, quantity, minus, plus, new long[2], new long[2]);
        minus.setOnAction(event -> changeQuantity(row, -1));
        plus.setOnAction(event -> changeQuantity(row, 1));

        layout.setAlignment(Pos.CENTER_LEFT);
        layout.getStyleClass().add("collection-condition-row");
        conditions.getChildren().add(layout);
        return row;
    }

    private void selectFinish(boolean holo) {
        normalVariant.setSelected(!holo);
        holoVariant.setSelected(holo);
        if (card != null) {
            String rarity = valueOrBlank(card.getRarity());
            String finish = holo ? holoVariant.getText() : normalVariant.getText();
            cardRarity.setText(rarity.isBlank() ? finish : rarity + " · " + finish);
            artwork.setHolo(holo);
            refreshWishlistStar();
        }
        refreshQuantities();
    }

    private void changeQuantity(ConditionRow row, int delta) {

        int variant = holoVariant.isSelected() ? HOLO : NORMAL;
        row.quantities()[variant] += delta;

        addStatus.setText("");
        refreshQuantities();
    }

    private void loadQuantities(List<CollectionCardDetails> entries) {

        savedEntries = entries;

        for (ConditionRow row : conditionRows) {

            Arrays.fill(row.saved(), 0);

            for (CollectionCardDetails entry : entries) {

                if (entry.getCondition() == row.condition()) {
                    int variant = entry.isHolo() ? HOLO : NORMAL;
                    row.saved()[variant] += entry.getQuantity();
                }
            }

            // Start the editable counts at the amounts saved in the file.
            row.quantities()[NORMAL] = row.saved()[NORMAL];
            row.quantities()[HOLO] = row.saved()[HOLO];
        }
    }

    private void refreshQuantities() {

        int variant = holoVariant.isSelected() ? HOLO : NORMAL;
        long normalTotal = 0;
        long holoTotal = 0;
        long normalSaved = 0;
        long holoSaved = 0;
        boolean changed = false;
        boolean removing = false;

        for (ConditionRow row : conditionRows) {

            updateConditionRow(row, variant);

            long[] quantities = row.quantities();
            long[] saved = row.saved();

            normalTotal += quantities[NORMAL];
            holoTotal += quantities[HOLO];
            normalSaved += saved[NORMAL];
            holoSaved += saved[HOLO];

            if (!Arrays.equals(saved, quantities)) {
                changed = true;
            }

            if (quantities[NORMAL] < saved[NORMAL] || quantities[HOLO] < saved[HOLO]) {
                removing = true;
            }
        }

        normalDraftQuantity.setText(displayCount(normalTotal));
        holoDraftQuantity.setText(displayCount(holoTotal));
        normalOwned.setText(displayCount(normalSaved));
        holoOwned.setText(displayCount(holoSaved));
        totalOwned.setText(displayCount(normalSaved + holoSaved));

        addButton.setText(removing ? "Update collection" : "Add to collection");
        addButton.setDisable(!collectionReadable || !changed);
        removeAllButton.setDisable(!collectionReadable || savedEntries.isEmpty());
    }

    private void updateConditionRow(ConditionRow row, int variant) {

        long count = row.quantities()[variant];
        long saved = row.saved()[variant];

        // Only older collections can have copies without a condition.
        boolean unspecified = row.condition() == null;
        boolean showRow = !unspecified || saved > 0;
        String conditionName = unspecified ? "Unspecified" : row.condition().toString();

        row.layout().setVisible(showRow);
        row.layout().setManaged(showRow);
        row.quantity().setText(displayCount(count));
        row.owned().setText(displayCount(saved));
        row.owned().setAccessibleText(conditionName + " copies owned: " + row.owned().getText());

        row.minus().setDisable(!collectionReadable || count == 0);
        row.plus().setDisable(!collectionReadable || (unspecified && count >= saved));
    }

    private String displayCount(long count) {
        return collectionReadable ? Long.toString(count) : "—";
    }

    @FXML
    private void saveDraft() {
        if (addButton.isDisabled()) {
            return;
        }

        List<CollectionCardDetails> replacements = new ArrayList<>();
        LocalDate today = LocalDate.now();

        // When removing copies, keep the oldest ones and their original dates.
        List<CollectionCardDetails> oldestFirst = new ArrayList<>(savedEntries);
        oldestFirst.sort(Comparator.comparing(CollectionCardDetails::getDateAdded,
                Comparator.nullsFirst(Comparator.naturalOrder())));

        for (int variant = NORMAL; variant <= HOLO; variant++) {
            for (ConditionRow row : conditionRows) {
                replacements.addAll(entriesForRow(row, variant, oldestFirst, today));
            }
        }

        if (replacements.isEmpty()) {
            removeAllCopies();
            return;
        }

        saveEntries(replacements, "Collection saved.");
    }

    private List<CollectionCardDetails> entriesForRow(
            ConditionRow row, int variant, List<CollectionCardDetails> oldestFirst, LocalDate today) {

        List<CollectionCardDetails> entries = new ArrayList<>();
        long remaining = row.quantities()[variant];
        boolean holo = variant == HOLO;

        for (CollectionCardDetails entry : oldestFirst) {

            if (remaining == 0) {
                break;
            }

            if (entry.isHolo() != holo || entry.getCondition() != row.condition()) {
                continue;
            }

            int quantity = (int) Math.min(remaining, entry.getQuantity());
            entries.add(new CollectionCardDetails(
                    card, quantity, row.condition(), holo, entry.getDateAdded()));

            remaining -= quantity;
        }

        // New copies get today's date. Each CSV row can hold one int.
        while (remaining > 0) {
            int quantity = (int) Math.min(remaining, Integer.MAX_VALUE);
            entries.add(new CollectionCardDetails(card, quantity, row.condition(), holo, today));
            remaining -= quantity;
        }

        return entries;
    }

    @FXML
    private void removeAllCopies() {
        if (removeAllButton.isDisabled()) {
            return;
        }
        ButtonType remove = new ButtonType("Remove all copies", ButtonBar.ButtonData.OTHER);
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "All saved finishes and conditions for this card will be removed.", remove, ButtonType.CANCEL);
        confirmation.setTitle("Remove all copies");
        confirmation.setHeaderText("Remove every copy of " + card.getName() + "?");
        if (removeAllButton.getScene() != null && removeAllButton.getScene().getWindow() != null) {
            confirmation.initOwner(removeAllButton.getScene().getWindow());
            confirmation.initModality(Modality.WINDOW_MODAL);
        }
        ((Button) confirmation.getDialogPane().lookupButton(ButtonType.CANCEL)).setDefaultButton(true);
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == remove) {
            saveEntries(List.of(), "All copies removed.");
        }
    }

    private void saveEntries(List<CollectionCardDetails> entries, String success) {
        try {
            if (!UserFileReader.replaceCardEntries(catalogue, card, savedEntries, entries)) {
                addStatus.setText("Save failed. Reopen this card to refresh.");
                return;
            }
        } catch (IOException exception) {
            addStatus.setText("Could not save to data/collection.csv.");
            return;
        }
        loadQuantities(entries);
        refreshQuantities();
        addStatus.setText(success);
        onSaved.run();
    }

    private record ConditionRow(Condition condition, HBox layout, Label owned, Label quantity, Button minus,
                                Button plus, long[] saved, long[] quantities) {}

    // Show one coloured badge for each type printed on the card.
    private void showTypeBadges(List<PokemonType> types) {
        typeBadges.getChildren().clear();
        if (types == null) {
            return;
        }
        for (PokemonType type : types) {
            String typeName = type.name().toLowerCase(Locale.ROOT);
            String symbolUrl = FxmlResources.url("css/type-icons/" + typeName + ".jpg").toExternalForm();
            ImageView symbol = new ImageView(symbolUrl);
            symbol.setFitWidth(TYPE_SYMBOL_SIZE);
            symbol.setFitHeight(TYPE_SYMBOL_SIZE);
            double radius = TYPE_SYMBOL_SIZE / 2;
            symbol.setClip(new Circle(radius, radius, radius));
            Circle outline = new Circle(radius);
            outline.getStyleClass().add("type-symbol-outline");

            Label badge = new Label(type.toString(), new StackPane(symbol, outline));
            badge.getStyleClass().addAll("type-badge", "type-" + typeName);
            typeBadges.getChildren().add(badge);
        }
    }

    private static void addDetail(List<String> details, String prefix, Object value) {
        String text = valueOrBlank(value);
        if (!text.isBlank()) {
            details.add(prefix + text);
        }
    }

    private static void showDetails(Text node, List<String> details) {
        node.setText(String.join(" · ", details));
        node.setVisible(!details.isEmpty());
        node.setManaged(!details.isEmpty());
    }

    private static void showEvolution(Text node, String prefix, String name) {
        boolean available = !name.isBlank();
        node.setText(available ? prefix + name : "");
        node.setVisible(available);
        node.setManaged(available);
    }

    private static String valueOrBlank(Object value) {
        String text = value == null ? "" : value.toString().strip();
        return "N/A".equalsIgnoreCase(text) ? "" : text;
    }

    @FXML
    private void closePopup() {
        if (popupManager != null) {
            popupManager.closePopup();
        }
    }
}
