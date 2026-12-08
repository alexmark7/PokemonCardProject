package pokemon.presentation;

import javafx.fxml.FXML;

public class StatisticsController {

    @FXML
    private void openCatalogue() {
        ViewNavigator.showCatalogue();
    }

    @FXML
    private void openCollection() {
        ViewNavigator.showUserCollection();
    }
}
