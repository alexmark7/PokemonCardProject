package pokemon.presentation;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;
import pokemon.domain.card.CardCatalogue;
import pokemon.persistence.AppData;
import pokemon.persistence.CardFileReader;

import java.io.IOException;

public class JavaFXUI extends Application {

    private static final double UI_SCALE = 0.9;

    private CardCatalogue catalogue;

    // Read the card file before opening the window.
    @Override
    public void init() {
        catalogue = CardFileReader.load(AppData.DIRECTORY.resolve("cards.csv").toString());
    }

    @Override
    public void start(Stage stage) throws IOException {
        // Build the screen from FXML and give it the cards we already loaded.
        FXMLLoader loader = new FXMLLoader(FxmlResources.url("fxml/main-view.fxml"));
        Region root = loader.load();
        PokemonUIController controller = loader.getController();
        controller.setCatalogue(catalogue);

        stage.setTitle("Pokémon Collector");
        // Set the Poké Ball icon for the window and taskbar.
        stage.getIcons().add(new Image(AppData.DIRECTORY.resolve("app-icon.png").toUri().toString()));

        // Scale the active view uniformly as the window grows.
        Scale uiScale = new Scale(UI_SCALE, UI_SCALE);
        Pane viewport = new Pane() {
            @Override
            protected void layoutChildren() {
                Region view = (Region) getChildren().getLast();
                // Both views use the startup window as their zoom reference.
                double widthRatio = getWidth() / getPrefWidth();
                double heightRatio = getHeight() / getPrefHeight();
                double scale = UI_SCALE * Math.max(1, Math.min(widthRatio, heightRatio));
                uiScale.setX(scale);
                uiScale.setY(scale);
                view.resize(getWidth() / scale, getHeight() / scale);
            }
        };
        root.getTransforms().add(uiScale);
        viewport.getChildren().add(root);
        Scene scene = new Scene(viewport);
        scene.getStylesheets().add(FxmlResources.url("css/styles.css").toExternalForm());
        stage.setScene(scene);
        var statistics = ViewNavigator.initialize(view -> {
            viewport.getChildren().getLast().setVisible(false);
            view.toFront();
            view.setVisible(true);
            viewport.requestLayout();
        }, root, catalogue, controller);

        // Lay out the smallest window first so we know how much room the type icons need.
        root.applyCss();
        double initialWidth = Math.ceil(root.minWidth(-1));
        double initialHeight = Math.ceil(root.minHeight(initialWidth));
        root.resize(initialWidth, initialHeight);
        root.layout();
        controller.reserveTypeColumnWidth();

        // Use the laid-out dimensions for both startup and the resize limit.
        double minContentWidth = Math.ceil(root.minWidth(-1));
        double minContentHeight = Math.ceil(root.minHeight(minContentWidth));
        root.setMinSize(minContentWidth, minContentHeight);
        viewport.setPrefSize(Math.ceil(minContentWidth * UI_SCALE), Math.ceil(minContentHeight * UI_SCALE));
        viewport.setMinSize(Math.ceil(minContentWidth * UI_SCALE), Math.ceil(minContentHeight * UI_SCALE));
        // Keep Statistics in the scene so its first CSS and layout pass happen at startup.
        statistics.setVisible(false);
        statistics.setManaged(false);
        statistics.getTransforms().add(uiScale);
        viewport.getChildren().addFirst(statistics);
        statistics.resize(viewport.getPrefWidth() / UI_SCALE, viewport.getPrefHeight() / UI_SCALE);
        statistics.applyCss();
        statistics.layout();
        stage.sizeToScene();

        // The title bar and borders can arrive after the window opens.
        // Update the limit after JavaFX has both the window size and its content size.
        Runnable updateMinimumSize = () -> {
            if (stage.isShowing() && !stage.isMaximized() && !stage.isFullScreen()) {
                double frameWidth = Math.max(0, stage.getWidth() - scene.getWidth());
                double frameHeight = Math.max(0, stage.getHeight() - scene.getHeight());
                stage.setMinWidth(Math.ceil(minContentWidth * UI_SCALE + frameWidth));
                stage.setMinHeight(Math.ceil(minContentHeight * UI_SCALE + frameHeight));
            }
        };
        InvalidationListener windowResized = observable -> Platform.runLater(updateMinimumSize);
        stage.widthProperty().addListener(windowResized);
        stage.heightProperty().addListener(windowResized);
        scene.widthProperty().addListener(windowResized);
        scene.heightProperty().addListener(windowResized);
        stage.show();
        Platform.runLater(updateMinimumSize);
    }
}
