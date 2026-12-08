package pokemon.presentation;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.card.Category;
import pokemon.domain.card.EvolutionStage;
import pokemon.domain.card.PokemonType;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

// Run with src/test/resources/live-card-filters as the working directory.
public class LiveCardFiltersTest extends Application {

    private GridPane grid;

    @Override
    public void start(Stage stage) throws Exception {
        var loader = new FXMLLoader(FxmlResources.url("fxml/main-view.fxml"));
        Region root = loader.load();
        Scene scene = new Scene(root, 1400, 900);
        scene.getStylesheets().add(FxmlResources.url("css/styles.css").toExternalForm());
        stage.setScene(scene);
        stage.show();

        CardCatalogue catalogue = new CardCatalogue();
        catalogue.addCard(card("2014xy-5", "Pikachu", "5", "a", "Old", 60,
                PokemonType.LIGHTNING, EvolutionStage.BASIC, 0, "Common"));
        catalogue.addCard(card("b-12", "Ivysaur", "12", "b", "New", 90,
                PokemonType.GRASS, EvolutionStage.STAGE_1, 1, "Rare"));
        PokemonUIController controller = loader.getController();
        controller.setCatalogue(catalogue);
        root.applyCss();
        root.layout();
        grid = (GridPane) root.lookup("#cardGrid");

        controller.setCatalogue(catalogue);
        expect("2014xy-5", "b-12");
        if (((HoloSheen) grid.getChildren().getFirst()).image().getEffect() != null
                || ((HoloSheen) grid.getChildren().getLast()).image().getEffect() == null) {
            throw new AssertionError("Only the holo thumbnail should have a foil effect");
        }
        if (!(root.lookup("#holoOnlyCheckBox") instanceof CheckBox holoOnly)) {
            throw new AssertionError("The catalogue should offer a Holo only filter");
        }
        holoOnly.fire();
        expect("b-12");
        ((TextField) root.lookup("#searchField")).setText("Pikachu");
        expect();
        ((Button) root.lookup("#filterAction1Button")).fire();
        expect("2014xy-5", "b-12");
        if (((HoloSheen) grid.getChildren().getFirst()).image().getEffect() != null) {
            throw new AssertionError("A reused thumbnail should clear its previous foil effect");
        }
        ((Slider) root.lookup("#hpSlider")).setValue(80);
        expect("b-12");
        ((Button) root.lookup("#filterAction1Button")).fire();
        expect("2014xy-5", "b-12");

        ((ComboBox<?>) root.lookup("#expansionFilter")).getSelectionModel().select(1);
        expect("2014xy-5");
        ((Button) root.lookup("#filterAction1Button")).fire();
        ((ComboBox<?>) root.lookup("#seriesFilter")).getSelectionModel().select(1);
        expect("b-12");
        ((ComboBox<?>) root.lookup("#rarityFilter")).getSelectionModel().select(1);
        expect();
        ((Button) root.lookup("#filterAction1Button")).fire();
        ((ComboBox<?>) root.lookup("#evolutionStageFilter")).getSelectionModel().select(1);
        expect("2014xy-5");
        ((Button) root.lookup("#filterAction1Button")).fire();
        ((ComboBox<?>) root.lookup("#retreatCostFilter")).getSelectionModel().select(2);
        expect("b-12");
        ((Button) root.lookup("#filterAction1Button")).fire();

        RadioButton all = (RadioButton) root.lookup("#allCardsRadio");
        RadioButton uncollected = (RadioButton) root.lookup("#uncollectedRadio");
        if (!all.isSelected() || uncollected.getToggleGroup().getToggles().size() != 2) {
            throw new AssertionError("Collection status should offer All and Uncollected, with All selected");
        }
        uncollected.fire();
        if (getParameters().getRaw().contains("malformed-collection")) {
            expect("2014xy-5", "b-12");
        } else {
            expect("b-12");
        }
        all.fire();
        expect("2014xy-5", "b-12");

        TextField minNumber = (TextField) root.lookup("#firstCardNumberField");
        minNumber.setText("13");
        expect();
        minNumber.setText("invalid");
        expect("2014xy-5", "b-12");
        TextField maxNumber = (TextField) root.lookup("#lastCardNumberField");
        maxNumber.setText("11");
        expect("2014xy-5");
        minNumber.setText("12");
        expect();
        ((Button) root.lookup("#filterAction1Button")).fire();

        ((CheckBox) root.lookup("#allTypesCheckBox")).fire();
        expect();
        ToggleButton grass = (ToggleButton) root.lookup("#typeGrassButton");
        grass.fire();
        expect("b-12");
        grass.fire();
        expect();
        if (!((Button) root.lookup("#page2Button")).isDisabled()) {
            throw new AssertionError("Page buttons should be disabled for an empty result");
        }
        ((CheckBox) root.lookup("#allTypesCheckBox")).fire();
        expect("2014xy-5", "b-12");
        ((TextField) root.lookup("#searchField")).setText("Pikachu");
        expect("2014xy-5");
        ((Button) root.lookup("#filterAction1Button")).fire();
        expect("2014xy-5", "b-12");

        IntStream.range(13, 60).forEach(number ->
            catalogue.addCard(card("b-" + number, "Ivysaur", String.valueOf(number),
                    "b", "New", 90, PokemonType.GRASS, EvolutionStage.STAGE_1, 1, "Rare")));
        controller.setCatalogue(catalogue);
        Button secondPage = (Button) root.lookup("#page2Button");
        secondPage.fire();
        if (!secondPage.isDisabled() || firstCardId().equals("2014xy-5")) {
            throw new AssertionError("Selecting the second page did not show later cards");
        }
        ((TextField) root.lookup("#searchField")).setText("Ivysaur");
        if (secondPage.isDisabled() || !firstCardId().equals("b-12")) {
            throw new AssertionError("Filtering did not return the grid to page one");
        }

        secondPage.fire();
        double gridWidth = grid.getWidth();
        root.resize(1700, root.getHeight());
        root.layout();
        if (grid.getWidth() == gridWidth || !secondPage.isDisabled()
                || firstCardId().equals("b-12") || firstCardId().equals("2014xy-5")) {
            throw new AssertionError("Resizing should preserve the active filter and second page");
        }

        System.out.println("Live filter checks passed");
        Platform.exit();
    }

    private static CardDetails card(String id, String name, String number, String setId,
                                    String series, int hp, PokemonType type, EvolutionStage stage,
                                    int retreatCost, String rarity) {
        return new CardDetails(id, name, number, setId, setId, series, Category.POKEMON,
                hp, new ArrayList<>(List.of(type)), stage, retreatCost, rarity, "b-12".equals(id), null);
    }

    private void expect(String... expectedIds) {
        grid.getScene().getRoot().applyCss();
        grid.getScene().getRoot().layout();
        List<String> actualIds = grid.getChildren().stream()
                .map(Node::getUserData)
                .map(CardDetails.class::cast)
                .map(CardDetails::getId)
                .toList();
        if (!actualIds.equals(List.of(expectedIds))) {
            throw new AssertionError("Expected " + List.of(expectedIds) + ", got " + actualIds);
        }
    }

    private String firstCardId() {
        return ((CardDetails) grid.getChildren().getFirst().getUserData()).getId();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
