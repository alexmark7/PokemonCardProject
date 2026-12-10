package pokemon.presentation;

import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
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
import pokemon.domain.card.CardDetails;
import pokemon.domain.card.EvolutionStage;
import pokemon.domain.card.PokemonType;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.collection.Condition;
import pokemon.persistence.UserFileReader;
import pokemon.persistence.WishlistFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// Controller for the AddCardToCollection popup.
public class AddCardToCollectionController {

    private static final double PREVIEW_RENDER_SCALE = 3;
    private static final double PREVIEW_CORNER_RADIUS = 12;
    private static final double TYPE_SYMBOL_SIZE = 15;
    private static final List<String> CONDITIONS = List.of(
            "Mint", "Near Mint", "Excellent", "Good", "Light Played", "Played", "Poor");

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
    private VBox conditions;

    @FXML
    private Button addButton;

    @FXML
    private Label addStatus;

    private List<ConditionRow> conditionRows;
    private ToggleButton selectedVariant;
    private HoloSheen artwork;
    private PopupManager popupManager;
    private CardDetails card;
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
        cardImagePane.getChildren().setAll(artwork);

        conditionRows = CONDITIONS.stream().map(this::createConditionRow).toList();
        normalVariant.managedProperty().bind(normalVariant.visibleProperty());
        holoVariant.managedProperty().bind(holoVariant.visibleProperty());
        normalVariant.setOnAction(event -> selectVariant(normalVariant));
        holoVariant.setOnAction(event -> selectVariant(holoVariant));
        selectVariant(normalVariant);
    }

    public void setPopupManager(PopupManager popupManager) {
        this.popupManager = popupManager;
    }

    public void setCard(CardDetails card) {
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
        var evolution = card.getEvolution();
        String fromLabel = card.getEvolutionStage() == EvolutionStage.RESTORED ? "Restored from: " : "Evolves from: ";
        showEvolution(cardEvolvesFrom, fromLabel, evolution.from());
        showEvolution(cardEvolvesTo, "Evolves to: ", evolution.to());

        for (ConditionRow row : conditionRows) {
            row.quantities()[0] = 0;
            row.quantities()[1] = 0;
        }
        normalVariant.setVisible(card.hasFinish(false));
        holoVariant.setVisible(card.hasFinish(true));
        selectVariant(card.isHolo() ? holoVariant : normalVariant);
        if (wishlistStar.isDisabled()) {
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
            selectVariant(holo ? holoVariant : normalVariant);
        }
    }

    void setOnWishlistChanged(Runnable onWishlistChanged) {
        this.onWishlistChanged = onWishlistChanged;
    }

    @FXML
    private void toggleWishlist() {
        try {
            wishlist = WishlistFile.setStarred(wishlistKey(), wishlistStar.isSelected());
            addStatus.setText("");
            onWishlistChanged.run();
        } catch (IOException exception) {
            addStatus.setText("Could not save your Wishlist.");
        }
        refreshWishlistStar();
    }

    private String wishlistKey() {
        return WishlistFile.entry(card.getId(), selectedVariant == holoVariant);
    }

    private void refreshWishlistStar() {
        boolean starred = wishlist.contains(wishlistKey());
        wishlistStar.setSelected(starred);
        wishlistStar.setText(starred ? "★ Wishlist" : "☆ Wishlist");
        wishlistStar.setAccessibleText((starred ? "Remove " : "Add ") + selectedVariant.getText()
                + (starred ? " from Wishlist" : " to Wishlist"));
    }

    private ConditionRow createConditionRow(String condition) {
        Region dot = new Region();
        dot.getStyleClass().addAll("collection-condition-dot",
                "condition-" + condition.toLowerCase(Locale.ROOT).replace(' ', '-'));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button minus = new Button("−");
        minus.getStyleClass().add("collection-stepper");
        minus.setAccessibleText("Decrease " + condition + " quantity");
        Button plus = new Button("+");
        plus.getStyleClass().add("collection-stepper");
        plus.setAccessibleText("Increase " + condition + " quantity");
        Label quantity = new Label();
        quantity.getStyleClass().add("collection-quantity");
        Label name = new Label(condition);
        name.setLabelFor(quantity);
        ConditionRow row = new ConditionRow(Condition.parse(condition), quantity, minus, plus, new int[2]);
        minus.setOnAction(event -> changeQuantity(row, -1));
        plus.setOnAction(event -> changeQuantity(row, 1));

        HBox layout = new HBox(8, dot, name, spacer, minus, quantity, plus);
        layout.setAlignment(Pos.CENTER_LEFT);
        layout.getStyleClass().add("collection-condition-row");
        conditions.getChildren().add(layout);
        return row;
    }

    private void selectVariant(ToggleButton variant) {
        selectedVariant = variant;
        normalVariant.setSelected(variant == normalVariant);
        holoVariant.setSelected(variant == holoVariant);
        if (card != null) {
            String rarity = valueOrBlank(card.getRarity());
            cardRarity.setText(rarity.isBlank() ? variant.getText() : rarity + " · " + variant.getText());
            artwork.setHolo(variant == holoVariant);
            refreshWishlistStar();
        }
        refreshQuantities();
    }

    private void changeQuantity(ConditionRow row, int delta) {
        int variant = selectedVariant == holoVariant ? 1 : 0;
        row.quantities()[variant] += delta;
        refreshQuantities();
    }

    private void refreshQuantities() {
        int variant = selectedVariant == holoVariant ? 1 : 0;
        long normalTotal = 0;
        long holoTotal = 0;
        for (ConditionRow row : conditionRows) {
            int count = row.quantities()[variant];
            row.quantity().setText(Integer.toString(count));
            row.minus().setDisable(count == 0);
            row.plus().setDisable(count == Integer.MAX_VALUE);
            normalTotal += row.quantities()[0];
            holoTotal += row.quantities()[1];
        }
        normalDraftQuantity.setText(Long.toString(normalTotal));
        holoDraftQuantity.setText(Long.toString(holoTotal));
        addButton.setDisable(normalTotal + holoTotal == 0);
        addStatus.setText("");
    }

    @FXML
    private void saveDraft() {
        List<CollectionCardDetails> additions = new ArrayList<>();
        for (int finish = 0; finish < 2; finish++) {
            for (ConditionRow row : conditionRows) {
                int quantity = row.quantities()[finish];
                if (quantity > 0) {
                    additions.add(new CollectionCardDetails(card, quantity, row.condition(), finish == 1));
                }
            }
        }
        if (additions.isEmpty()) {
            return;
        }
        if (!UserFileReader.addToCSV(additions)) {
            addStatus.setText("Could not save to data/collection.csv.");
            return;
        }
        for (ConditionRow row : conditionRows) {
            row.quantities()[0] = 0;
            row.quantities()[1] = 0;
        }
        refreshQuantities();
        addStatus.setText("Added to your collection.");
        onSaved.run();
    }

    private record ConditionRow(Condition condition, Label quantity, Button minus, Button plus, int[] quantities) {}

    // Show one coloured badge for each type printed on the card.
    private void showTypeBadges(List<PokemonType> types) {
        typeBadges.getChildren().clear();
        if (types == null) {
            return;
        }
        for (PokemonType type : types) {
            String typeName = type.name().toLowerCase(Locale.ROOT);
            var symbolUrl = FxmlResources.url("css/type-icons/" + typeName + ".jpg");
            ImageView symbol = new ImageView(symbolUrl.toExternalForm());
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
