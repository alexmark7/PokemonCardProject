package pokemon.ui;

import javafx.application.Application;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Slider;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import pokemon.card.CardCatalogue;
import pokemon.card.EvolutionStage;
import pokemon.card.Expansion;
import pokemon.file.CardFileReader;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.List;

public class JavaFXUI extends Application {

    @FXML
    private ComboBox<Expansion> expansionFilter;

    @FXML
    private Slider hpSlider;

    @FXML
    private ComboBox<String> seriesFilter;

    @FXML
    private ComboBox<String> rarityFilter;

    @FXML
    private ComboBox<EvolutionStage> evolutionStageFilter;

    @FXML
    private ComboBox<Integer> retreatCostFilter;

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
        populateFilters();

        stage.setTitle("Pokémon");
        stage.setScene(new Scene(root));
        stage.show();

        // Measure the dropdown once so opening it does not have to check every set name.
        if (expansionFilter.getSkin() instanceof ComboBoxListViewSkin<?> skin
                && skin.getPopupContent() instanceof Region popup) {
            popup.setPrefWidth(popup.prefWidth(-1));
        }
    }

    private void populateFilters() {
        CardCatalogue.MenuChoicesAndMaxHp options = catalogue.collectMenuChoicesAndMaxHp();
        setChoices(expansionFilter, options.expansions());
        hpSlider.setMax(options.maxHp());
        hpSlider.setDisable(options.maxHp() == 0);
        setChoices(seriesFilter, options.series());
        setChoices(rarityFilter, options.rarities());
        setChoices(evolutionStageFilter, options.evolutionStages());
        setChoices(retreatCostFilter, options.retreatCosts());
    }

    private static <T> void setChoices(ComboBox<T> menu, List<T> choices) {
        menu.getItems().setAll(choices);
        // A blank option lets the user clear the selection.
        menu.getItems().addFirst(null);
    }
}
