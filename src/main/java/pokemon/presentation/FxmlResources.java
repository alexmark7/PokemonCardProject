package pokemon.presentation;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.file.Path;

// Finds FXML and CSS files on the classpath, with a source-folder fallback.
final class FxmlResources {

    private FxmlResources() {
    }

    static URL url(String path) {
        URL resource = FxmlResources.class.getClassLoader().getResource(path);
        if (resource != null) {
            return resource;
        }
        try {
            return Path.of("src/main/resources", path).toUri().toURL();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
