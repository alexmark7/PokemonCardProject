package pokemon.presentation;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import pokemon.domain.card.CardCatalogue;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.persistence.UserFileReader;

import java.nio.file.Path;
import java.util.List;

// Controller for user-collection-view.fxml.
public class PokemonUserCollectionController {

    private static final double CARD_WIDTH = 200;
    private static final double CARD_HEIGHT = 280;
    private static final double CARD_RENDER_SCALE = 2;

    @FXML
    private TilePane cardGrid;

    @FXML
    private Label statusLabel;

    private CardCatalogue catalogue;
    private List<CollectionCardDetails> collection = List.of();

    // Supplies the catalogue so imported rows can be matched to cards.
    public void setCatalogue(CardCatalogue catalogue) {
        this.catalogue = catalogue;
    }

    // Replace the collection with the rows stored in collection.csv.
    @FXML
    private void importCollection() {
        if (catalogue == null) {
            statusLabel.setText("The card catalogue is not loaded.");
            return;
        }
        collection = UserFileReader.importFromCSV(catalogue);
        showCollection();
        statusLabel.setText(collection.isEmpty()
                ? "No cards found in data/collection.csv."
                : "Imported " + collection.size() + " cards from data/collection.csv.");
    }

    // Write the current collection to collection.csv.
    @FXML
    private void exportCollection() {
        UserFileReader.exportToCSV(collection);
        statusLabel.setText("Exported " + collection.size() + " cards to data/collection.csv.");
    }

    private void showCollection() {
        cardGrid.getChildren().setAll(collection.stream().map(this::createCardTile).toList());
    }

    // Show one imported card with its quantity below it.
    private VBox createCardTile(CollectionCardDetails entry) {
        String imagePath = entry.getCard().getImagePath();
        Image image = new Image(Path.of(imagePath).toUri().toString(),
                CARD_WIDTH * CARD_RENDER_SCALE, CARD_HEIGHT * CARD_RENDER_SCALE, true, true, true);

        ImageView picture = new ImageView(image);
        picture.setFitWidth(CARD_WIDTH);
        picture.setFitHeight(CARD_HEIGHT);
        picture.setPreserveRatio(true);
        picture.setSmooth(true);
        HoloSheen artwork = new HoloSheen(picture, CARD_RENDER_SCALE, false);
        artwork.setHolo(entry.getCard().isHolo());

        Label quantity = new Label("x" + entry.getQuantity());
        return new VBox(artwork, quantity);
    }

    @FXML
    private void openStatistics() {
        ViewNavigator.showStatistics();
    }

    // Return to the card catalogue.
    @FXML
    private void goBackToCatalogue() {
        ViewNavigator.showCatalogue();
    }
}
