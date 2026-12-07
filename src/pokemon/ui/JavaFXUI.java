package pokemon.ui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import pokemon.card.CardCatalogue;
import pokemon.file.CardFileReader;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;

public class JavaFXUI extends Application {

    private CardCatalogue catalogue;

    // Read the card file before opening the window.
    @Override
    public void init() {
        catalogue = CardFileReader.load("data/cards.csv");
    }

    @Override
    public void start(Stage stage) throws IOException {
        // Build the screen from FXML and give it the cards we already loaded.
        FXMLLoader loader = new FXMLLoader(findResource("PokemonUI.fxml"));
        Region root = loader.load();
        PokemonUIController controller = loader.getController();
        controller.setCatalogue(catalogue);

        stage.setTitle("Pokémon");
        // Set the Poké Ball icon for the window and taskbar.
        stage.getIcons().add(new Image(findResource("app-icon.png").toExternalForm()));

        Scene scene = new Scene(root);
        stage.setScene(scene);

        // Lay out the smallest window first so we know how much room the type icons need.
        root.applyCss();
        double initialWidth = Math.ceil(root.minWidth(-1));
        double minContentHeight = Math.ceil(root.minHeight(initialWidth));
        root.resize(initialWidth, minContentHeight);
        root.layout();
        controller.reserveTypeColumnWidth();
        double minContentWidth = Math.ceil(root.minWidth(-1));
        root.setPrefSize(minContentWidth, minContentHeight);

        // The title bar and borders can arrive after the window opens.
        // Update the limit after JavaFX has both the window size and its content size.
        Runnable updateMinimumSize = () -> {
            if (stage.isShowing() && !stage.isMaximized() && !stage.isFullScreen()) {
                double frameWidth = Math.max(0, stage.getWidth() - scene.getWidth());
                double frameHeight = Math.max(0, stage.getHeight() - scene.getHeight());
                stage.setMinWidth(Math.ceil(minContentWidth + frameWidth));
                stage.setMinHeight(Math.ceil(minContentHeight + frameHeight));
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

    // Look next to the app first, then in src when running from the project folder.
    private static URL findResource(String filename) throws IOException {
        URL resource = JavaFXUI.class.getResource(filename);
        if (resource != null) {
            return resource;
        }
        return Path.of("src/pokemon/ui", filename).toUri().toURL();
    }
}
