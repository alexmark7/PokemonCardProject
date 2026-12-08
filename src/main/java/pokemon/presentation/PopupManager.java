package pokemon.presentation;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.effect.Effect;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.beans.binding.Bindings;
import javafx.util.Duration;

import java.io.IOException;

public class PopupManager {

    // Animation settings
    private static final double BLUR_RADIUS = 10;
    private static final double OPEN_DURATION = 200;
    private static final double CLOSE_DURATION = 150;
    private static final double POPUP_SCALE = 0.95;

    // Popup size settings
    private static final double MAX_WIDTH = 800;
    private static final double MAX_HEIGHT = 600;
    private static final double WIDTH_RATIO = 0.80;
    private static final double HEIGHT_RATIO = 0.85;

    // Main interface
    private final Node mainContent;
    private final StackPane popupOverlay;
    private final Pane popupBackground;

    // Popup state
    private Region currentPopup;
    private GaussianBlur blur;
    private Timeline animation;

    private Effect previousEffect;
    private Node previousFocus;
    private boolean previousDisabled;

    public PopupManager(Node mainContent, StackPane popupOverlay, Pane popupBackground) {
        this.mainContent = mainContent;
        this.popupOverlay = popupOverlay;
        this.popupBackground = popupBackground;

        initialise();
    }

    private void initialise() {
        popupOverlay.setVisible(false);
        popupOverlay.setManaged(false);
        popupOverlay.setFocusTraversable(true);

        // Darken the background
        popupBackground.setStyle(
                "-fx-background-color: rgba(0, 0, 0, 0.25);"
        );

        // Close when clicking outside the popup
        popupBackground.setOnMouseClicked(event -> closePopup());

        // Close when pressing Escape
        popupOverlay.addEventFilter(
                KeyEvent.KEY_PRESSED,
                event -> {
                    if (event.getCode() == KeyCode.ESCAPE) {
                        closePopup();
                        event.consume();
                    }
                }
        );

        // While the popup fades in, focus stays on the main view so the focused
        // control does not visibly change. Keep its key presses away from it.
        mainContent.addEventFilter(KeyEvent.ANY, event -> {
            if (currentPopup == null) {
                return;
            }
            if (event.getEventType() == KeyEvent.KEY_PRESSED
                    && event.getCode() == KeyCode.ESCAPE) {
                closePopup();
            }
            event.consume();
        });
    }

    // Open a popup directly from an FXML file
    public <T> T openPopup(String fxmlPath) throws IOException {
        FXMLLoader loader = new FXMLLoader(FxmlResources.url(fxmlPath));

        Region popup = loader.load();

        openPopup(popup);

        return loader.getController();
    }

    // Open an already loaded popup
    public void openPopup(Region popup) {
        if (currentPopup != null) {
            return;
        }

        currentPopup = popup;

        previousEffect = mainContent.getEffect();
        previousDisabled = mainContent.isDisable();

        if (mainContent.getScene() != null) {
            previousFocus = mainContent.getScene().getFocusOwner();
        }

        // Responsive popup width
        popup.maxWidthProperty().bind(
                Bindings.min(
                        MAX_WIDTH,
                        popupOverlay.widthProperty().multiply(WIDTH_RATIO)
                )
        );

        // Responsive popup height
        popup.maxHeightProperty().bind(
                Bindings.min(
                        MAX_HEIGHT,
                        popupOverlay.heightProperty().multiply(HEIGHT_RATIO)
                )
        );

        popup.setPickOnBounds(true);

        // Add popup above the dark background
        popupOverlay.getChildren().setAll(
                popupBackground,
                popup
        );

        // Prepare blur
        blur = new GaussianBlur(0);
        blur.setInput(previousEffect);
        mainContent.setEffect(blur);

        // Prepare opening animation
        popupOverlay.setOpacity(0);
        popup.setScaleX(POPUP_SCALE);
        popup.setScaleY(POPUP_SCALE);

        popupOverlay.setManaged(true);
        popupOverlay.setVisible(true);

        animateOpening();
    }

    private void animateOpening() {
        stopAnimation();

        Timeline opening = new Timeline(
                new KeyFrame(
                        Duration.millis(OPEN_DURATION),

                        new KeyValue(
                                popupOverlay.opacityProperty(),
                                1,
                                Interpolator.EASE_OUT
                        ),

                        new KeyValue(
                                currentPopup.scaleXProperty(),
                                1,
                                Interpolator.EASE_OUT
                        ),

                        new KeyValue(
                                currentPopup.scaleYProperty(),
                                1,
                                Interpolator.EASE_OUT
                        ),

                        new KeyValue(
                                blur.radiusProperty(),
                                BLUR_RADIUS,
                                Interpolator.EASE_IN
                        )
                )
        );

        // Move focus and disable the controls only after the view is blurred, so
        // the focus ring and disabled colours do not flash during the opening.
        opening.setOnFinished(event -> {
            if (animation == opening) {
                popupOverlay.requestFocus();
                mainContent.setDisable(true);
            }
        });

        animation = opening;
        animation.play();
    }

    public void closePopup() {
        if (currentPopup == null) {
            return;
        }

        stopAnimation();

        // Re-enable the controls while they are still fully blurred, so they do
        // not pop back to their enabled colours at the end of the fade.
        mainContent.setDisable(previousDisabled);

        if (previousFocus != null) {
            previousFocus.requestFocus();
            previousFocus = null;
        }

        animation = new Timeline(
                new KeyFrame(
                        Duration.millis(CLOSE_DURATION),

                        new KeyValue(
                                popupOverlay.opacityProperty(),
                                0,
                                Interpolator.EASE_IN
                        ),

                        new KeyValue(
                                currentPopup.scaleXProperty(),
                                POPUP_SCALE,
                                Interpolator.EASE_IN
                        ),

                        new KeyValue(
                                currentPopup.scaleYProperty(),
                                POPUP_SCALE,
                                Interpolator.EASE_IN
                        ),

                        new KeyValue(
                                blur.radiusProperty(),
                                0,
                                Interpolator.EASE_IN
                        )
                )
        );

        animation.setOnFinished(event -> {
            popupOverlay.setVisible(false);
            popupOverlay.setManaged(false);

            currentPopup.maxWidthProperty().unbind();
            currentPopup.maxHeightProperty().unbind();

            popupOverlay.getChildren().remove(currentPopup);

            mainContent.setEffect(previousEffect);
            mainContent.setDisable(previousDisabled);

            currentPopup = null;
            blur = null;
        });

        animation.play();
    }

    private void stopAnimation() {
        if (animation != null) {
            animation.stop();
        }
    }

    public boolean isPopupOpen() {
        return currentPopup != null;
    }
}