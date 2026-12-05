package pokemon.ui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;

public class JavaFXUI extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        URL view = JavaFXUI.class.getResource("PokemonUI.fxml");
        if (view == null) {
            view = Path.of("src/pokemon/ui/PokemonUI.fxml").toUri().toURL();
        }

        Parent root = FXMLLoader.load(view);
        stage.setTitle("Pokémon");
        stage.setScene(new Scene(root));
        stage.show();
    }
}
