package pokemon.presentation;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;
import pokemon.domain.card.CardDetails;
import pokemon.domain.card.PokemonType;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

// Controller for the AddCardToCollection popup.
public class AddCardToCollectionController {

    private static final double CARD_WIDTH = 200;
    private static final double CARD_HEIGHT = 150;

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

    private CardDetails card;
    private PopupManager popupManager;

    public void setPopupManager(PopupManager popupManager) {
        this.popupManager = popupManager;
    }

    public void setCard(CardDetails card) {
        this.card = card;

        cardName.setText(card.getName());

        cardSet.setText("#" + value(card.getNumber()) + " · " + value(card.getSetName()));

        cardStats.setText("HP " + value(card.getHp())
                + " · " + value(card.getEvolutionStage())
                + " · Retreat " + value(card.getRetreatCost()));

        String rarity = valueOrBlank(card.getRarity());
        cardRarity.setText(rarity.isBlank()
                ? (card.isHolo() ? "Holo" : "Normal")
                : rarity + " · " + (card.isHolo() ? "Holo" : "Normal"));

        showTypeBadges(card.getTypes());

        String imagePath = card.getImagePath();
        if (imagePath != null && !imagePath.isBlank()) {
            cardImage.setImage(new Image(Path.of(imagePath).toUri().toString(),
                    CARD_WIDTH * 2, CARD_HEIGHT * 2, true, true, true));
        }
    }

    // Show one coloured badge for each type printed on the card.
    private void showTypeBadges(List<PokemonType> types) {
        typeBadges.getChildren().clear();
        if (types == null) {
            return;
        }
        for (PokemonType type : types) {
            Label badge = new Label(type.toString());
            badge.getStyleClass().addAll(
                    "type-badge",
                    "type-" + type.name().toLowerCase(Locale.ROOT));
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
