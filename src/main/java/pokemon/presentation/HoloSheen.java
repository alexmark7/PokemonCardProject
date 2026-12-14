package pokemon.presentation;

import javafx.animation.Animation;
import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.Blend;
import javafx.scene.effect.BlendMode;
import javafx.scene.effect.ColorInput;
import javafx.scene.effect.PerspectiveTransform;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

import java.util.List;

final class HoloSheen {

    private static final double MAX_TILT = Math.toRadians(4);
    private static final double TILT_EASING_MILLIS = 100;
    private static final List<Stop> FOIL_COLORS = List.of(
            new Stop(0, Color.TRANSPARENT),
            new Stop(0.21, Color.web("#8BE8FA", 0.17)),
            new Stop(0.38, Color.web("#C6AEFF", 0.32)),
            new Stop(0.49, Color.web("#FFF9E8", 0.52)),
            new Stop(0.63, Color.web("#FFD488", 0.29)),
            new Stop(0.79, Color.web("#F4A9DA", 0.16)),
            new Stop(1, Color.TRANSPARENT));

    private final StackPane container = new StackPane();
    private final ImageView image;
    private final Group artwork;
    private final Rectangle hoverArea = new Rectangle();
    private final boolean animateFoilAtRest;
    private final PerspectiveTransform perspective = new PerspectiveTransform();
    private double yaw;
    private double pitch;
    private double targetYaw;
    private double targetPitch;
    private long lastFrame;
    private final AnimationTimer tilt = new AnimationTimer() {
        @Override
        public void handle(long now) {
            animateTilt(now);
        }
    };
    private Timeline sweep;
    private Blend reflection;
    private boolean holo;
    private VBox collectionBadge;
    private TilePane collectionConditions;
    private Label collectionTotal;
    private Tooltip collectionTooltip;

    HoloSheen(ImageView image) {
        this(image, 1, false);
    }

    HoloSheen(ImageView image, double renderScale, boolean animateFoilAtRest) {
        this.image = image;
        this.animateFoilAtRest = animateFoilAtRest;
        artwork = new Group(image);
        artwork.setMouseTransparent(true);
        if (renderScale != 1) {
            // PerspectiveTransform samples the larger local image before it is scaled to display size.
            image.setFitWidth(image.getFitWidth() * renderScale);
            image.setFitHeight(image.getFitHeight() * renderScale);
            artwork.getTransforms().add(new Scale(1 / renderScale, 1 / renderScale));
            artwork.setManaged(false);
            container.prefWidthProperty().bind(image.layoutBoundsProperty().map(bounds -> bounds.getWidth() / renderScale));
            container.prefHeightProperty().bind(image.layoutBoundsProperty().map(bounds -> bounds.getHeight() / renderScale));
        }
        container.setMaxSize(StackPane.USE_PREF_SIZE, StackPane.USE_PREF_SIZE);
        container.setPickOnBounds(false);

        // Project the clipped artwork inside a stationary pointer target.
        hoverArea.setFill(Color.TRANSPARENT);
        hoverArea.setManaged(false);
        hoverArea.widthProperty().bind(container.widthProperty());
        hoverArea.heightProperty().bind(container.heightProperty());
        hoverArea.setOnMouseMoved(event -> {
            double width = container.getWidth();
            double height = container.getHeight();
            if (width > 0 && height > 0) {
                double x = Math.clamp(2 * event.getX() / width - 1, -1, 1);
                double y = Math.clamp(2 * event.getY() / height - 1, -1, 1);
                // Cap the combined tilt so diagonals do not stack both axes at full strength.
                double angleScale = MAX_TILT / Math.max(1, Math.hypot(x, y));
                aimTilt(angleScale * x, -angleScale * y);
            }
        });
        hoverArea.setOnMouseExited(event -> aimTilt(0, 0));
        hoverArea.hoverProperty().addListener(observable -> updateShimmer());
        container.getChildren().addAll(artwork, hoverArea);
        image.layoutBoundsProperty().addListener(observable -> {
            if (artwork.getEffect() != null) {
                projectArtwork();
            }
        });

        container.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene == null) {
                resetTilt();
            }
            updateShimmer();
        });
    }

    Node view() {
        return container;
    }

    ImageView image() {
        return image;
    }

    void setCollectionCount(long count, List<Label> tags, String details) {
        if (count == 0) {
            if (collectionBadge != null && collectionBadge.isVisible()) {
                collectionBadge.setVisible(false);
                Tooltip.uninstall(container, collectionTooltip);
                container.setAccessibleHelp(null);
            }
            return;
        }

        if (collectionBadge == null) {
            createCollectionBadge();
        }
        for (Label tag : tags) {
            tag.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }
        collectionConditions.getChildren().setAll(tags);
        collectionConditions.setPrefColumns(tags.size());
        collectionTotal.setText("×" + count);
        collectionTooltip.setText(details);
        container.setAccessibleHelp(details);
        if (!collectionBadge.isVisible()) {
            collectionBadge.setVisible(true);
            Tooltip.install(container, collectionTooltip);
        }
    }

    private void createCollectionBadge() {
        collectionConditions = new TilePane(4, 4);
        collectionConditions.setAlignment(Pos.CENTER);
        collectionTotal = new Label();
        collectionTotal.getStyleClass().add("collection-total");
        collectionBadge = new VBox(2, collectionConditions, collectionTotal);
        collectionBadge.getStyleClass().add("collection-count");
        collectionBadge.setMouseTransparent(true);
        collectionBadge.setVisible(false);
        collectionTooltip = new Tooltip();

        // Thumbnails render at twice their displayed size. Move the badge with the artwork.
        double inset = 16;
        collectionBadge.maxWidthProperty().bind(image.layoutBoundsProperty()
                .map(bounds -> Math.max(0, bounds.getWidth() - 2 * inset)));
        collectionBadge.layoutXProperty().bind(Bindings.createDoubleBinding(
                () -> image.getLayoutBounds().getMaxX() - collectionBadge.getWidth() - inset,
                image.layoutBoundsProperty(), collectionBadge.widthProperty()));
        collectionBadge.layoutYProperty().bind(Bindings.createDoubleBinding(
                () -> image.getLayoutBounds().getMaxY() - collectionBadge.getHeight() - inset,
                image.layoutBoundsProperty(), collectionBadge.heightProperty()));
        artwork.getChildren().add(collectionBadge);
    }

    void setHolo(boolean holo) {
        if (this.holo == holo) {
            return;
        }
        this.holo = holo;
        if (holo && reflection == null) {
            createReflection();
        }
        resetTilt();
        image.setEffect(holo ? reflection : null);
        updateShimmer();
    }

    private void createReflection() {
        ColorInput foil = new ColorInput();
        foil.xProperty().bind(image.layoutBoundsProperty().map(Bounds::getMinX));
        foil.yProperty().bind(image.layoutBoundsProperty().map(Bounds::getMinY));
        foil.widthProperty().bind(image.layoutBoundsProperty().map(Bounds::getWidth));
        foil.heightProperty().bind(image.layoutBoundsProperty().map(Bounds::getHeight));
        SimpleDoubleProperty phase = new SimpleDoubleProperty();
        foil.paintProperty().bind(phase.map(angle -> reflectionAt(0.5 + 0.36 * Math.sin(angle.doubleValue()))));
        sweep = new Timeline(24,
                new KeyFrame(Duration.ZERO, new KeyValue(phase, 0)),
                new KeyFrame(Duration.seconds(5.6), new KeyValue(phase, 2 * Math.PI)));
        sweep.setCycleCount(Animation.INDEFINITE);
        // Keep the foil inside the artwork's alpha mask.
        reflection = new Blend(BlendMode.SRC_ATOP, null, foil);
        reflection.setOpacity(0.8);
    }

    private void updateShimmer() {
        if (sweep == null) {
            return;
        }
        if (holo && container.getScene() != null && (animateFoilAtRest || hoverArea.isHover())) {
            sweep.play();
        } else {
            // Preserve this card's visible gleam until its next hover.
            sweep.pause();
        }
    }

    private void resetTilt() {
        tilt.stop();
        lastFrame = 0;
        yaw = pitch = targetYaw = targetPitch = 0;
        artwork.setEffect(null);
    }

    private void aimTilt(double yaw, double pitch) {
        targetYaw = yaw;
        targetPitch = pitch;
        tilt.start();
    }

    private void animateTilt(long now) {
        double elapsed = lastFrame == 0 ? 16 : Math.min((now - lastFrame) / 1_000_000.0, 40);
        lastFrame = now;
        double blend = 1 - Math.exp(-elapsed / TILT_EASING_MILLIS);
        yaw += (targetYaw - yaw) * blend;
        pitch += (targetPitch - pitch) * blend;
        if (Math.abs(targetYaw - yaw) < 0.0005 && Math.abs(targetPitch - pitch) < 0.0005) {
            if (targetYaw == 0 && targetPitch == 0) {
                resetTilt();
                return;
            }
            yaw = targetYaw;
            pitch = targetPitch;
            tilt.stop();
            lastFrame = 0;
        }
        projectArtwork();
    }

    private void projectArtwork() {
        Bounds bounds = image.getLayoutBounds();
        if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            artwork.setEffect(null);
            return;
        }
        double halfWidth = bounds.getWidth() / 2;
        double halfHeight = bounds.getHeight() / 2;
        Point2D upperLeft = project(-halfWidth, -halfHeight, bounds);
        Point2D upperRight = project(halfWidth, -halfHeight, bounds);
        Point2D lowerRight = project(halfWidth, halfHeight, bounds);
        Point2D lowerLeft = project(-halfWidth, halfHeight, bounds);
        perspective.setUlx(upperLeft.getX());
        perspective.setUly(upperLeft.getY());
        perspective.setUrx(upperRight.getX());
        perspective.setUry(upperRight.getY());
        perspective.setLrx(lowerRight.getX());
        perspective.setLry(lowerRight.getY());
        perspective.setLlx(lowerLeft.getX());
        perspective.setLly(lowerLeft.getY());
        artwork.setEffect(perspective);
    }

    private Point2D project(double x, double y, Bounds bounds) {
        // Rotate around the card centre in 3D, then project each corner through a fixed camera.
        double depthAfterYaw = -x * Math.sin(yaw);
        double rotatedX = x * Math.cos(yaw);
        double rotatedY = y * Math.cos(pitch) - depthAfterYaw * Math.sin(pitch);
        double depth = y * Math.sin(pitch) + depthAfterYaw * Math.cos(pitch);
        double distance = 1.6 * Math.max(bounds.getWidth(), bounds.getHeight());
        double scale = distance / (distance - depth);
        return new Point2D(bounds.getCenterX() + rotatedX * scale,
                bounds.getCenterY() + rotatedY * scale);
    }

    private static LinearGradient reflectionAt(double position) {
        return new LinearGradient(position - 0.42, position - 0.22, position + 0.42, position + 0.22,
                true, CycleMethod.NO_CYCLE, FOIL_COLORS);
    }
}
