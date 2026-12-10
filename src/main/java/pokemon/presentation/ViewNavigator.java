package pokemon.presentation;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Stage;
import pokemon.domain.card.CardCatalogue;

import java.io.IOException;
import java.io.UncheckedIOException;

// Switches between the catalogue and statistics views.
final class ViewNavigator {

    private static final String STATISTICS_VIEW = "fxml/statistics-view.fxml";

    private static Stage stage;
    private static Parent catalogueView;
    private static Parent statisticsView;
    private static CardCatalogue catalogue;

    private ViewNavigator() {
    }

    // Keep the catalogue view so going back returns to the same window state.
    static void initialize(Stage stage, Parent catalogueView, CardCatalogue catalogue) {
        ViewNavigator.stage = stage;
        ViewNavigator.catalogueView = catalogueView;
        ViewNavigator.catalogue = catalogue;
    }

    // Return to the existing catalogue without reloading its FXML.
    static void showCatalogue() {
        stage.getScene().setRoot(catalogueView);
    }

    // Load the statistics view once, then reuse it on later visits.
    static void showStatistics() {
        if (statisticsView == null) {
            try {
                FXMLLoader loader = new FXMLLoader(FxmlResources.url(STATISTICS_VIEW));
                Parent root = loader.load();
                StatisticsController controller = loader.getController();
                controller.setCatalogue(catalogue);

                // Preview only; replace with setData(realData) when connected.
                controller.showDemo();
                statisticsView = root;
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }
        stage.getScene().setRoot(statisticsView);
    }
}
