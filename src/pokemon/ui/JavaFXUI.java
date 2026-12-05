package pokemon.ui;

import javafx.application.Application;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import pokemon.card.CardCatalogue;
import pokemon.card.Expansion;
import pokemon.file.CardFileReader;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;

public class JavaFXUI extends Application {

    @FXML
    private ComboBox<Expansion> expansionFilter;

    private CardCatalogue catalogue;

    // Read the card file before opening the window.
    @Override
    public void init() {
        catalogue = CardFileReader.load("data/cards.csv");
    }

    @Override
    public void start(Stage stage) throws IOException {
        URL view = JavaFXUI.class.getResource("PokemonUI.fxml");
        if (view == null) {
            view = Path.of("src/pokemon/ui/PokemonUI.fxml").toUri().toURL();
        }

        FXMLLoader loader = new FXMLLoader(view);
        loader.setController(this);
        Parent root = loader.load();
        expansionFilter.getItems().setAll(catalogue.getExpansions());
        // The blank option means no expansion is selected.
        expansionFilter.getItems().addFirst(null);

        stage.setTitle("Pokémon");
        stage.setScene(new Scene(root));
        stage.show();

        // Measure the dropdown once so opening it does not have to check every set name.
        if (expansionFilter.getSkin() instanceof ComboBoxListViewSkin<?> skin
                && skin.getPopupContent() instanceof Region popup) {
            popup.setPrefWidth(popup.prefWidth(-1));
        }
    }
}
