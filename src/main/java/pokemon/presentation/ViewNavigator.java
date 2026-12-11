package pokemon.presentation;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;
import pokemon.domain.card.CardCatalogue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Consumer;

// Switches between the catalogue and statistics views.
final class ViewNavigator {

    private static final String STATISTICS_VIEW = "fxml/statistics-view.fxml";

    private static Consumer<Parent> showView;
    private static Parent catalogueView;
    private static Parent statisticsView;
    private static StatisticsController statisticsController;

    private ViewNavigator() {
    }

    // Keep the catalogue view so going back returns to the same window state.
    static void initialize(Stage stage, Parent catalogueView, CardCatalogue catalogue,
                           PokemonUIController catalogueController) {
        initialize(stage.getScene()::setRoot, catalogueView, catalogue, catalogueController, 1);
    }

    static void initialize(Consumer<Parent> showView, Parent catalogueView, CardCatalogue catalogue,
                           PokemonUIController catalogueController, double scale) {
        ViewNavigator.showView = showView;
        ViewNavigator.catalogueView = catalogueView;
        preloadStatistics(catalogue, catalogueController);
        if (scale != 1) {
            statisticsView.getTransforms().add(new Scale(scale, scale));
        }
    }

    // Return to the existing catalogue without reloading its FXML.
    static void showCatalogue() {
        showView.accept(catalogueView);
    }

    static void collectionSaved() {
        if (statisticsController != null) {
            statisticsController.refreshSavedCollection(true);
        }
    }

    private static void preloadStatistics(CardCatalogue catalogue, PokemonUIController catalogueController) {
        try {
            FXMLLoader loader = new FXMLLoader(FxmlResources.url(STATISTICS_VIEW));
            Parent root = loader.load();
            StatisticsController controller = loader.getController();
            controller.setExpansionAction(expansion -> {
                showCatalogue();
                catalogueController.showCollectionByExpansion(expansion.setId());
            });
            controller.setTypeAction(type -> {
                showCatalogue();
                catalogueController.showCollectionByType(type);
            });
            controller.setNonPokemonAction(() -> {
                showCatalogue();
                catalogueController.showNonPokemonCollection();
            });
            controller.setCatalogue(catalogue);
            statisticsController = controller;
            statisticsView = root;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    static void showStatistics() {
        statisticsController.refreshSavedCollection(false);
        showView.accept(statisticsView);
    }
}
