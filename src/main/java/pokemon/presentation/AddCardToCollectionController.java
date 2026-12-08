package pokemon.presentation;

import javafx.fxml.FXML;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.text.Text;
import pokemon.domain.card.CardDetails;

import java.nio.file.Path;

// Controller for the AddCardToCollection popup.
public class AddCardToCollectionController {

    private static final double CARD_WIDTH = 200;
    private static final double CARD_HEIGHT = 150;

    @FXML
    private Text cardName;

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

        String imagePath = card.getImagePath();
        if (imagePath != null && !imagePath.isBlank()) {
            cardImage.setImage(new Image(Path.of(imagePath).toUri().toString(),
                    CARD_WIDTH * 2, CARD_HEIGHT * 2, true, true, true));
        }
    }

    @FXML
    private void closePopup() {
        if (popupManager != null) {
            popupManager.closePopup();
        }
    }
}
