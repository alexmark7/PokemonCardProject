package pokemon.presentation;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

final class PopupManager {

    // Animation settings
    private static final double BLUR_RADIUS = 10;
    private static final double OPEN_DURATION = 200;
    private static final double CLOSE_DURATION = 150;
    private static final double POPUP_SCALE = 0.95;

    // Popup size settings
    private static final double WIDTH_RATIO = 0.80;
    private static final double HEIGHT_RATIO = 0.85;

    // Main interface
    private final Node mainContent;
    private final StackPane popupOverlay;
    private final Pane popupBackground;

    // Popup state
    private Region currentPopup;
    private final Scale windowScale = new Scale();
    private final GaussianBlur blur = new GaussianBlur(0);
    private Timeline animation;

    private Node previousFocus;

    PopupManager(Node mainContent, StackPane popupOverlay, Pane popupBackground) {
        this.mainContent = mainContent;
        this.popupOverlay = popupOverlay;
        this.popupBackground = popupBackground;

        popupOverlay.setVisible(false);
        popupOverlay.setManaged(false);
        popupOverlay.setFocusTraversable(true);

        popupBackground.setStyle("-fx-background-color: rgba(0, 0, 0, 0.25);");

        // Close when clicking outside the popup
        popupBackground.setOnMouseClicked(event -> closePopup());
        popupOverlay.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            if (currentPopup == null || event.getTarget() == popupBackground) {
                return;
            }
            Bounds popupBounds = currentPopup.localToScene(currentPopup.getLayoutBounds());
            if (!popupBounds.contains(event.getSceneX(), event.getSceneY())) {
                closePopup();
                event.consume();
            }
        });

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

        // The main view is never disabled or unfocused while a popup is open,
        // because both visibly restyle its controls. The overlay blocks the
        // mouse, and this filter keeps key presses away from it instead.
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

    void openPopup(Region popup) {
        if (currentPopup != null) {
            return;
        }

        currentPopup = popup;

        if (mainContent.getScene() != null) {
            previousFocus = mainContent.getScene().getFocusOwner();
        }

        // Scale the complete layout around its centre, independently of the opening animation.
        windowScale.pivotXProperty().bind(popup.widthProperty().divide(2));
        windowScale.pivotYProperty().bind(popup.heightProperty().divide(2));
        windowScale.xProperty().bind(Bindings.createDoubleBinding(() -> Math.min(
                popupOverlay.getWidth() * WIDTH_RATIO / Math.max(1, popup.getWidth()),
                popupOverlay.getHeight() * HEIGHT_RATIO / Math.max(1, popup.getHeight())),
                popupOverlay.widthProperty(), popupOverlay.heightProperty(), popup.widthProperty(), popup.heightProperty()));
        windowScale.yProperty().bind(windowScale.xProperty());
        popup.getTransforms().add(windowScale);

        popup.setPickOnBounds(true);

        popupOverlay.getChildren().add(popup);
        blur.setInput(mainContent.getEffect());
        blur.setRadius(0);
        mainContent.setEffect(blur);

        // Prepare opening animation
        popupOverlay.setOpacity(0);
        popup.setScaleX(POPUP_SCALE);
        popup.setScaleY(POPUP_SCALE);

        popupOverlay.setManaged(true);
        popupOverlay.setVisible(true);

        animation = popupAnimation(OPEN_DURATION, 1, 1, BLUR_RADIUS, Interpolator.EASE_OUT);
        animation.play();
    }

    void closePopup() {
        if (currentPopup == null) {
            return;
        }

        animation.stop();

        if (previousFocus != null) {
            previousFocus.requestFocus();
            previousFocus = null;
        }

        animation = popupAnimation(CLOSE_DURATION, 0, POPUP_SCALE, 0, Interpolator.EASE_IN);
        animation.setOnFinished(event -> hidePopup());
        animation.play();
    }

    private Timeline popupAnimation(double millis, double opacity, double scale, double radius,
                                    Interpolator easing) {
        KeyValue fade = new KeyValue(popupOverlay.opacityProperty(), opacity, easing);
        KeyValue scaleX = new KeyValue(currentPopup.scaleXProperty(), scale, easing);
        KeyValue scaleY = new KeyValue(currentPopup.scaleYProperty(), scale, easing);
        KeyValue blurRadius = new KeyValue(blur.radiusProperty(), radius, Interpolator.EASE_IN);
        return new Timeline(new KeyFrame(Duration.millis(millis), fade, scaleX, scaleY, blurRadius));
    }

    private void hidePopup() {
        popupOverlay.setVisible(false);
        popupOverlay.setManaged(false);

        currentPopup.getTransforms().remove(windowScale);
        windowScale.pivotXProperty().unbind();
        windowScale.pivotYProperty().unbind();
        windowScale.xProperty().unbind();
        windowScale.yProperty().unbind();
        popupOverlay.getChildren().remove(currentPopup);
        currentPopup = null;

        mainContent.setEffect(blur.getInput());
        blur.setInput(null);
    }
}
