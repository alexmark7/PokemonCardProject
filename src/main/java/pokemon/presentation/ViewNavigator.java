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
    private static StatisticsController statisticsController;

    private ViewNavigator() {
    }

    // Keep the catalogue view so going back returns to the same window state.
    static void initialize(Stage stage, Parent catalogueView, CardCatalogue catalogue,
                           PokemonUIController catalogueController) {
        ViewNavigator.stage = stage;
        ViewNavigator.catalogueView = catalogueView;
        preloadStatistics(catalogue, catalogueController);
    }

    // Return to the existing catalogue without reloading its FXML.
    static void showCatalogue() {
        stage.getScene().setRoot(catalogueView);
    }

    static void collectionSaved() {
        if (statisticsController != null) {
            statisticsController.reloadImportedCollection();
        }
    }

    private static void preloadStatistics(CardCatalogue catalogue, PokemonUIController catalogueController) {
        try {
            FXMLLoader loader = new FXMLLoader(FxmlResources.url(STATISTICS_VIEW));
            Parent root = loader.load();
            StatisticsController controller = loader.getController();
            controller.setExpansionAction(expansion -> {
                showCatalogue();
                catalogueController.showExpansionWithCollectionProgress(expansion.setId());
            });
            controller.setTypeAction(type -> {
                showCatalogue();
                catalogueController.showTypeWithCollectionProgress(type);
            });
            controller.setNonPokemonAction(() -> {
                showCatalogue();
                catalogueController.showNonPokemonWithCollectionProgress();
            });
            controller.setCatalogue(catalogue);
            statisticsController = controller;
            statisticsView = root;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    static void showStatistics() {
        statisticsController.refreshExpansionsIfChanged();
        stage.getScene().setRoot(statisticsView);
    }
}
