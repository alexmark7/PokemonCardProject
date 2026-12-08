package pokemon.presentation;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Stage;
import pokemon.domain.card.CardCatalogue;

import java.io.IOException;
import java.io.UncheckedIOException;

// Switches the window between the card catalogue and the user's collection.
final class ViewNavigator {

    private static final String USER_COLLECTION_VIEW = "fxml/user-collection-view.fxml";

    private static Stage stage;
    private static Parent catalogueView;
    private static Parent userCollectionView;
    private static CardCatalogue catalogue;

    private ViewNavigator() {
    }

    // Keep the catalogue view so going back returns to the same window state.
    static void initialize(Stage stage, Parent catalogueView, CardCatalogue catalogue) {
        ViewNavigator.stage = stage;
        ViewNavigator.catalogueView = catalogueView;
        ViewNavigator.catalogue = catalogue;
    }

    // Load the collection view once, then reuse it on later visits.
    static void showUserCollection() {
        if (userCollectionView == null) {
            try {
                FXMLLoader loader = new FXMLLoader(FxmlResources.url(USER_COLLECTION_VIEW));
                userCollectionView = loader.load();
                PokemonUserCollectionController controller = loader.getController();
                // Imported rows need the catalogue to find their matching cards.
                controller.setCatalogue(catalogue);
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }
        stage.getScene().setRoot(userCollectionView);
    }

    static void showCatalogue() {
        stage.getScene().setRoot(catalogueView);
    }
}
