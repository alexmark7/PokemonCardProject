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
import pokemon.domain.card.PokemonType;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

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
    private Text cardStats;

    @FXML
    private Text cardRarity;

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
        normalVariant.setOnAction(event -> selectVariant(normalVariant));
        holoVariant.setOnAction(event -> selectVariant(holoVariant));
        selectVariant(normalVariant);
    }

    public void setPopupManager(PopupManager popupManager) {
        this.popupManager = popupManager;
    }

    public void setCard(CardDetails card) {
        cardName.setText(card.getName());

        cardSet.setText("#" + value(card.getNumber()) + " · " + value(card.getSetName()));

        cardStats.setText("HP " + value(card.getHp())
                + " · " + value(card.getEvolutionStage())
                + " · Retreat " + value(card.getRetreatCost()));

        String rarity = valueOrBlank(card.getRarity());
        String variant = card.isHolo() ? "Holo" : "Normal";
        cardRarity.setText(rarity.isBlank() ? variant : rarity + " · " + variant);
        for (ConditionRow row : conditionRows) {
            row.quantities()[0] = 0;
            row.quantities()[1] = 0;
        }
        selectVariant(card.isHolo() ? holoVariant : normalVariant);

        showTypeBadges(card.getTypes());
        artwork.setHolo(card.isHolo());

        String imagePath = card.getImagePath();
        if (imagePath != null && !imagePath.isBlank()) {
            cardImage.setImage(new Image(Path.of(imagePath).toUri().toString(), true));
        } else {
            cardImage.setImage(null);
        }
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
        ConditionRow row = new ConditionRow(quantity, minus, plus, new int[2]);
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
    private void showAddStatus() {
        addStatus.setText("Saving to the collection isn’t available yet.");
    }

    private record ConditionRow(Label quantity, Button minus, Button plus, int[] quantities) {}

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

            Label badge = new Label(type.toString(), symbol);
            badge.getStyleClass().addAll("type-badge", "type-" + typeName);
            typeBadges.getChildren().add(badge);
        }
    }

    private static String value(Object value) {
        return value == null ? "N/A" : value.toString();
    }

    private static String valueOrBlank(Object value) {
        return value == null ? "" : value.toString();
    }

    @FXML
    private void closePopup() {
        if (popupManager != null) {
            popupManager.closePopup();
        }
    }
}
