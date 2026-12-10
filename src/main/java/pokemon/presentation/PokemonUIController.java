package pokemon.presentation;

import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.StringConverter;
import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.card.CardFilter;
import pokemon.domain.card.EvolutionStage;
import pokemon.domain.card.Expansion;
import pokemon.domain.card.PokemonType;
import pokemon.persistence.UserFileReader;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PokemonUIController {

    private static final String PLACEHOLDER_IMAGE_PATH = "data/pokemon-card-images/placeholder.jpg";
    private static final int MIN_CARD_COLUMNS = 3;
    private static final int MIN_CARD_ROWS = 2;
    private static final double CARD_WIDTH = 290;
    private static final double CARD_HEIGHT = 406;
    private static final double CARD_CORNER_RADIUS = 12;
    private static final double MIN_TYPE_ICON_SIZE = 46;

    // These are the parts of the screen that JavaFX loads from main-view.fxml.
    @FXML
    private Region pokemonView;

    @FXML
    private BorderPane mainContent;

    @FXML
    private StackPane popupOverlay;

    @FXML
    private Pane popupBackground;

    @FXML
    private GridPane cardGrid;

    @FXML
    private HBox pageButtons;

    @FXML
    private TextField searchField;

    @FXML
    private TextField fromReleaseYearField;

    @FXML
    private TextField toReleaseYearField;

    @FXML
    private ComboBox<Expansion> expansionFilter;

    @FXML
    private Slider hpSlider;

    @FXML
    private Label hpLabel;

    @FXML
    private AnchorPane hpTickLabels;

    @FXML
    private Label maxHpTick;

    @FXML
    private ComboBox<String> seriesFilter;

    @FXML
    private ComboBox<String> rarityFilter;

    @FXML
    private ComboBox<EvolutionStage> evolutionStageFilter;

    @FXML
    private ComboBox<Integer> retreatCostFilter;

    @FXML
    private RadioButton allCardsRadio;

    @FXML
    private RadioButton uncollectedRadio;

    @FXML
    private ComboBox<CardFilter.HoloMode> finishFilter;

    @FXML
    private TextField firstCardNumberField;

    @FXML
    private TextField lastCardNumberField;

    @FXML
    private VBox typeColumn;

    @FXML
    private VBox typeHeader;

    @FXML
    private CheckBox allTypesCheckBox;

    private List<ToggleButton> typeButtons;
    private List<CardDetails> gridCards = List.of();
    private List<CardDetails> allCards = List.of();
    private CardCatalogue catalogue;
    private final List<CardDetails> thumbnailCards = new ArrayList<>();
    private final CardFilter cardFilter = new CardFilter();
    private boolean updatingFilters;

    private int currentPage = 1;
    private int displayedStartIndex = -1;
    private final List<HoloSheen> cardThumbnails = new ArrayList<>();
    private Image placeholderThumbnail;
    private PopupManager popupManager;

    // Initialize the card grid, HP label, and type controls after JavaFX loads the screen.
    @FXML
    private void initialize() {
        popupManager = new PopupManager(mainContent, popupOverlay, popupBackground);

        for (var child : pageButtons.getChildren()) {
            Button button = (Button) child;
            int page = Integer.parseInt(button.getText());

            button.setOnAction(event -> {
                currentPage = page;
                updateCardGrid();
            });
        }

        // The smallest window has room for two rows of three full-size cards.
        cardGrid.setMinSize(
                MIN_CARD_COLUMNS * CARD_WIDTH + (MIN_CARD_COLUMNS - 1) * cardGrid.getHgap(),
                MIN_CARD_ROWS * CARD_HEIGHT + (MIN_CARD_ROWS - 1) * cardGrid.getVgap());

        // Update which cards fit whenever the grid changes size.
        InvalidationListener gridResized = observable -> updateCardGrid();
        cardGrid.widthProperty().addListener(gridResized);
        cardGrid.heightProperty().addListener(gridResized);

        hpSlider.valueProperty().addListener((observable, oldValue, value) -> {
            // JavaFX's built-in snapping waits until the thumb is released.
            hpSlider.adjustValue(value.doubleValue());
            String label = "HP: " + Math.round(hpSlider.getValue());
            if (!label.equals(hpLabel.getText())) {
                hpLabel.setText(label);
                refreshFilters();
            }
        });
        finishFilter.getItems().setAll(CardFilter.HoloMode.values());
        finishFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(CardFilter.HoloMode mode) {
                return mode == null ? "" : switch (mode) {
                    case ALL -> "All finishes";
                    case HOLO_ONLY -> "Holo only";
                    case EXCLUDE_HOLO -> "Non-holo only";
                };
            }

            @Override
            public CardFilter.HoloMode fromString(String text) {
                return finishFilter.getItems().stream()
                        .filter(mode -> toString(mode).equals(text)).findFirst().orElse(null);
            }
        });
        finishFilter.setValue(CardFilter.HoloMode.ALL);

        setUpTypeButtons();
        updateFiltersTogether(() -> setAllTypesSelected(true));

        InvalidationListener filterChanged = observable -> refreshFilters();
        searchField.textProperty().addListener(filterChanged);
        fromReleaseYearField.textProperty().addListener(filterChanged);
        toReleaseYearField.textProperty().addListener(filterChanged);
        expansionFilter.valueProperty().addListener(filterChanged);
        finishFilter.valueProperty().addListener(filterChanged);
        seriesFilter.valueProperty().addListener(filterChanged);
        rarityFilter.valueProperty().addListener(filterChanged);
        evolutionStageFilter.valueProperty().addListener(filterChanged);
        retreatCostFilter.valueProperty().addListener(filterChanged);
        allCardsRadio.getToggleGroup().selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == uncollectedRadio) {
                reloadCollectedCardIds();
            }
            refreshFilters();
        });
        firstCardNumberField.textProperty().addListener(filterChanged);
        lastCardNumberField.textProperty().addListener(filterChanged);
        pokemonView.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null && uncollectedRadio.isSelected()) {
                reloadCollectedCardIds();
                refreshFilters(false);
            }
        });
    }

    private void refreshFilters() {
        refreshFilters(true);
    }

    private void refreshFilters(boolean resetPage) {
        if (updatingFilters) {
            return;
        }
        Expansion expansion = expansionFilter.getValue();
        EvolutionStage stage = evolutionStageFilter.getValue();
        int minHp = (int) Math.round(hpSlider.getValue());
        Integer retreatCost = retreatCostFilter.getValue();
        List<PokemonType> selectedTypes = typeButtons.stream()
                .filter(ToggleButton::isSelected)
                .map(button -> PokemonType.parse(button.getText()))
                .toList();

        cardFilter.setName(searchField.getText());
        cardFilter.setReleaseYearRange(parseYearBound(fromReleaseYearField.getText()),
                parseYearBound(toReleaseYearField.getText()));
        cardFilter.setSets(expansion == null ? List.of() : List.of(expansion.getId()));
        cardFilter.setMinHP(minHp == 0 ? null : minHp);
        cardFilter.setSeries(seriesFilter.getValue());
        cardFilter.setRarity(rarityFilter.getValue());
        cardFilter.setStages(stage == null ? List.of() : List.of(stage));
        cardFilter.setMinRetreatCost(retreatCost);
        cardFilter.setMaxRetreatCost(retreatCost);
        cardFilter.setUncollectedOnly(allCardsRadio.getToggleGroup().getSelectedToggle() == uncollectedRadio);
        cardFilter.setHoloMode(finishFilter.getValue());
        cardFilter.setMinCardNumber(parseNumberBound(firstCardNumberField.getText()));
        cardFilter.setMaxCardNumber(parseNumberBound(lastCardNumberField.getText()));
        cardFilter.setTypes(selectedTypes.size() == typeButtons.size() ? List.of() : selectedTypes);

        gridCards = selectedTypes.isEmpty() ? List.of() : cardFilter.filterCards(allCards);
        if (resetPage) {
            currentPage = 1;
        }
        updateCardGrid();
    }

    private static Integer parseNumberBound(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static Integer parseYearBound(String text) {
        String year = text.strip();
        return year.matches("[0-9]{4}") ? Integer.valueOf(year) : null;
    }

    // Bulk changes should only filter the catalogue once.
    private void updateFiltersTogether(Runnable changes) {
        updatingFilters = true;
        try {
            changes.run();
        } finally {
            updatingFilters = false;
        }
        refreshFilters();
    }

    // Size the type icons to fit the window and keep the All checkbox in sync.
    private void setUpTypeButtons() {
        typeButtons = typeColumn.getChildren().stream()
                .filter(ToggleButton.class::isInstance)
                .map(ToggleButton.class::cast)
                .toList();

        // Leave room for the header, padding, and minimum gaps before sizing the icons.
        int gapCount = typeColumn.getChildren().size() - 1;
        double minimumGap = typeColumn.getSpacing();
        // Expanded gaps must not increase the minimum height requested from the parent.
        typeColumn.minHeightProperty().bind(Bindings.createDoubleBinding(() ->
                typeColumn.snappedTopInset() + typeColumn.snappedBottomInset() + typeHeader.minHeight(-1)
                        + MIN_TYPE_ICON_SIZE * typeButtons.size() + minimumGap * gapCount,
                typeColumn.insetsProperty(), typeHeader.layoutBoundsProperty()));
        var spaceForIcons = Bindings.createDoubleBinding(() ->
                typeColumn.getHeight()
                        - typeColumn.snappedTopInset() - typeColumn.snappedBottomInset()
                        - typeHeader.getHeight(),
                typeColumn.heightProperty(), typeColumn.insetsProperty(), typeHeader.heightProperty());
        var wantedSize = Bindings.createDoubleBinding(() -> Math.max(MIN_TYPE_ICON_SIZE,
                Math.floor((spaceForIcons.get() - minimumGap * gapCount) / typeButtons.size())), spaceForIcons);
        // Request the width the icons need, then reduce their size if the column is narrower.
        var horizontalInsets = Bindings.createDoubleBinding(
                () -> typeColumn.snappedLeftInset() + typeColumn.snappedRightInset(),
                typeColumn.insetsProperty());
        typeColumn.prefWidthProperty().bind(wantedSize.add(horizontalInsets));
        var size = Bindings.max(MIN_TYPE_ICON_SIZE,
                Bindings.min(wantedSize, typeColumn.widthProperty().subtract(horizontalInsets)));
        // Share leftover height among the gaps while keeping the minimum spacing.
        typeColumn.spacingProperty().bind(Bindings.createDoubleBinding(() -> Math.max(minimumGap,
                Math.floor((spaceForIcons.get() - size.get() * typeButtons.size()) / gapCount)), spaceForIcons, size));
        // Give each graphic a circular shape and refresh the All checkbox when a type changes.
        for (ToggleButton button : typeButtons) {
            setTypeIconSize(button, size);
            Region icon = (Region) button.getGraphic();
            icon.setShape(new Circle(1));
            setTypeIconSize(icon, size);
            button.selectedProperty().addListener((observable, oldValue, selected) -> {
                updateAllTypesCheckBox();
                refreshFilters();
            });
        }
    }

    // Keep enough width for the icons at the smallest window height.
    void reserveTypeColumnWidth() {
        typeColumn.setMinWidth(Math.ceil(typeColumn.prefWidth(-1)));
    }

    @FXML
    private void toggleAllTypes() {
        updateFiltersTogether(() -> setAllTypesSelected(allTypesCheckBox.isSelected()));
    }

    private void setAllTypesSelected(boolean selected) {
        typeButtons.forEach(button -> button.setSelected(selected));
    }

    // Show a dash for a mixed selection and check All only when every type is selected.
    private void updateAllTypesCheckBox() {
        long selectedCount = typeButtons.stream().filter(ToggleButton::isSelected).count();
        boolean allSelected = selectedCount == typeButtons.size();
        allTypesCheckBox.setSelected(allSelected);
        allTypesCheckBox.setIndeterminate(selectedCount > 0 && !allSelected);
    }

    // Open the user's collection in the same window.
    @FXML
    private void openUserCollection() {
        ViewNavigator.showUserCollection();
    }

    // Open the collection popup for the card the user clicked.
    private void openCard(CardDetails card) {
        try {
            AddCardToCollectionController controller =
                    popupManager.openPopup("fxml/add-card-to-collection.fxml");
            controller.setPopupManager(popupManager);
            controller.setCard(card);
        } catch (IOException exception) {
            System.err.println("Could not open the card popup: " + exception.getMessage());
        }
    }

    // Open the collection statistics view.
    @FXML
    private void openStatistics() {
        ViewNavigator.showStatistics();
    }

    // Reset the filters to their defaults and select every type again.
    @FXML
    private void clearFilters() {
        updateFiltersTogether(this::resetFilterControls);
    }

    private void resetFilterControls() {
        searchField.clear();
        fromReleaseYearField.clear();
        toReleaseYearField.clear();
        expansionFilter.getSelectionModel().clearSelection();
        hpSlider.setValue(hpSlider.getMin());
        seriesFilter.getSelectionModel().clearSelection();
        rarityFilter.getSelectionModel().clearSelection();
        evolutionStageFilter.getSelectionModel().clearSelection();
        retreatCostFilter.getSelectionModel().clearSelection();
        allCardsRadio.setSelected(true);
        finishFilter.setValue(CardFilter.HoloMode.ALL);
        firstCardNumberField.clear();
        lastCardNumberField.clear();
        setAllTypesSelected(true);
    }

    // Keep the button and its icon square at the shared size.
    private static void setTypeIconSize(Region node, DoubleBinding size) {
        node.setMinSize(MIN_TYPE_ICON_SIZE, MIN_TYPE_ICON_SIZE);
        node.prefWidthProperty().bind(size);
        node.prefHeightProperty().bind(size);
        node.maxWidthProperty().bind(size);
        node.maxHeightProperty().bind(size);
    }

    // Fill the dropdowns and HP range using values present in the catalogue.
    private void populateFilters(CardCatalogue catalogue) {
        CardCatalogue.MenuChoicesAndMaxHp options = catalogue.collectMenuChoicesAndMaxHp();
        setChoices(expansionFilter, options.expansions());
        setHpRange(options.maxHp());
        setChoices(seriesFilter, options.series());
        setChoices(rarityFilter, options.rarities());
        setChoices(evolutionStageFilter, options.evolutionStages());
        setChoices(retreatCostFilter, options.retreatCosts());
    }

    // Disable the HP slider and hide its endpoint labels if no Pokémon card has positive HP.
    private void setHpRange(int maxHp) {
        boolean hasHp = maxHp > 0;
        int steppedMax = hasHp ? ((maxHp + 9) / 10) * 10 : 0;
        hpSlider.setMax(steppedMax);
        hpSlider.setValue(Math.min(hpSlider.getValue(), steppedMax));
        hpSlider.setDisable(!hasHp);
        hpTickLabels.setVisible(hasHp);
        hpTickLabels.setManaged(hasHp);
        maxHpTick.setText(Integer.toString(steppedMax));
    }

    private static <T> void setChoices(ComboBox<T> menu, List<T> choices) {
        List<T> items = new ArrayList<>(choices.size() + 1);
        // A blank option lets the user clear the selection.
        items.add(null);
        items.addAll(choices);
        menu.getItems().setAll(items);
        menu.getSelectionModel().clearSelection();
        menu.setValue(null);
    }

    // Card grid and thumbnails

    // Refresh filter choices and rebuild the grid from the catalogue.
    void setCatalogue(CardCatalogue catalogue) {
        this.catalogue = catalogue;
        allCards = CardCatalogue.sortCards(catalogue.getCards(), "releaseYear", true);
        reloadCollectedCardIds();
        displayedStartIndex = -1;
        // Thumbnails follow catalogue order, so discard them when changing the card list.
        cardThumbnails.clear();
        thumbnailCards.clear();
        cardGrid.getChildren().clear();
        placeholderThumbnail = allCards.isEmpty() ? null : loadThumbnail(PLACEHOLDER_IMAGE_PATH);
        updateFiltersTogether(() -> populateFilters(catalogue));
    }

    private void reloadCollectedCardIds() {
        if (catalogue != null) {
            cardFilter.setCollectedCardIds(UserFileReader.readCollectedCardIds(catalogue));
        }
    }

    private void updateCardGrid() {
        // Measure the space inside the grid's insets.
        double width = cardGrid.getWidth() - cardGrid.getInsets().getLeft() - cardGrid.getInsets().getRight();
        double height = cardGrid.getHeight() - cardGrid.getInsets().getTop() - cardGrid.getInsets().getBottom();
        double columnGap = cardGrid.getHgap();
        double rowGap = cardGrid.getVgap();
        // Wait until layout gives the grid usable dimensions.
        if (width <= 0 || height <= 0) {
            return;
        }

        // Add one gap to the available space because the last card needs no trailing gap.
        int columns = (int) ((width + columnGap) / (CARD_WIDTH + columnGap));
        int rows = (int) ((height + rowGap) / (CARD_HEIGHT + rowGap));
        long availableSlots = (long) columns * rows;
        int cardsPerPage = (int) Math.min(availableSlots, gridCards.size());
        int pageCount = cardsPerPage == 0 || gridCards.isEmpty()
                ? 0
                : 1 + (gridCards.size() - 1) / cardsPerPage;

        currentPage = Math.min(currentPage, Math.max(1, pageCount));

        for (var child : pageButtons.getChildren()) {
            Button button = (Button) child;
            int page = Integer.parseInt(button.getText());

            boolean isCurrentPage = page == currentPage && pageCount > 0;

            button.setDisable(page > pageCount || isCurrentPage);

            button.getStyleClass().remove("current-page");

            if (isCurrentPage) {
                button.getStyleClass().add("current-page");
            }
        }

        int startIndex = (currentPage - 1) * cardsPerPage;
        int cardCount = Math.min(cardsPerPage, gridCards.size() - startIndex);

        if (displayedStartIndex != startIndex) {
            displayedStartIndex = startIndex;
            cardThumbnails.clear();
            thumbnailCards.clear();
            cardGrid.getChildren().clear();
        }
        if (cardCount == 0) {
            cardGrid.getChildren().clear();
            return;
        }

        // Reuse visible thumbnails, changing their artwork only when the card at that slot changes.
        while (cardThumbnails.size() < cardCount) {
            cardThumbnails.add(createThumbnail());
            thumbnailCards.add(null);
        }
        for (int index = 0; index < cardCount; index++) {
            CardDetails card = gridCards.get(startIndex + index);
            if (thumbnailCards.get(index) != card) {
                setCardPicture(cardThumbnails.get(index), card);
                thumbnailCards.set(index, card);
            }
        }

        // Remove empty columns, then round up to include a partly filled last row.
        columns = Math.min(columns, cardCount);
        rows = (cardCount - 1) / columns + 1;
        // Share the leftover room between the slots without changing the card sizes.
        double slotWidth = Math.floor((width + columnGap) / columns - columnGap);
        double slotHeight = Math.floor((height + rowGap) / rows - rowGap);
        // Skip rebuilding the layout if the slots and displayed card count are unchanged.
        if (cardGrid.getColumnConstraints().size() == columns
                && cardGrid.getRowConstraints().size() == rows
                && cardGrid.getColumnConstraints().getFirst().getPrefWidth() == slotWidth
                && cardGrid.getRowConstraints().getFirst().getPrefHeight() == slotHeight
                && cardGrid.getChildren().size() == cardCount) {
            for (int index = 0; index < cardCount; index++) {
                HoloSheen thumbnail = cardThumbnails.get(index);
                GridPane.setColumnIndex(thumbnail, index % columns);
                GridPane.setRowIndex(thumbnail, index / columns);
            }
            return;
        }

        setUpCardSlots(columns, rows, slotWidth, slotHeight);

        // Place cards left to right, filling each row before starting the next.
        for (int index = 0; index < cardCount; index++) {
            HoloSheen thumbnail = cardThumbnails.get(index);
            int row = index / columns;
            int column = index % columns;
            GridPane.setColumnIndex(thumbnail, column);
            GridPane.setRowIndex(thumbnail, row);
        }
        cardGrid.getChildren().setAll(cardThumbnails.subList(0, cardCount));
    }

    // Center each card in an equal-sized grid slot.
    private void setUpCardSlots(int columns, int rows, double slotWidth, double slotHeight) {
        cardGrid.getColumnConstraints().clear();
        for (int column = 0; column < columns; column++) {
            ColumnConstraints slot = new ColumnConstraints(slotWidth);
            slot.setHalignment(HPos.CENTER);
            cardGrid.getColumnConstraints().add(slot);
        }
        cardGrid.getRowConstraints().clear();
        for (int row = 0; row < rows; row++) {
            RowConstraints slot = new RowConstraints(slotHeight);
            slot.setValignment(VPos.CENTER);
            cardGrid.getRowConstraints().add(slot);
        }
    }

    private HoloSheen createThumbnail() {
        ImageView thumbnail = new ImageView();
        thumbnail.setFitWidth(CARD_WIDTH);
        thumbnail.setFitHeight(CARD_HEIGHT);
        thumbnail.setPreserveRatio(true);
        thumbnail.setSmooth(true);
        // Give the card rounded corners with a clip that matches the displayed image size.
        Rectangle roundedClip = new Rectangle();
        roundedClip.widthProperty().bind(thumbnail.layoutBoundsProperty().map(Bounds::getWidth));
        roundedClip.heightProperty().bind(thumbnail.layoutBoundsProperty().map(Bounds::getHeight));
        // The arc dimensions are diameters, so use twice the corner radius.
        roundedClip.setArcWidth(CARD_CORNER_RADIUS * 2);
        roundedClip.setArcHeight(CARD_CORNER_RADIUS * 2);
        thumbnail.setClip(roundedClip);
        HoloSheen artwork = new HoloSheen(thumbnail);
        artwork.getStyleClass().add("card-thumbnail");
        return artwork;
    }

    // Show the card artwork or the shared placeholder if the artwork fails to load.
    private void setCardPicture(HoloSheen artwork, CardDetails card) {
        ImageView thumbnail = artwork.image();
        artwork.setAccessibleText(card.getName());
        artwork.setUserData(card);
        artwork.setOnMouseClicked(event -> openCard(card));
        artwork.setHolo(card.isHolo());

        String path = card.getImagePath();
        Image image = PLACEHOLDER_IMAGE_PATH.equals(path) ? placeholderThumbnail : loadThumbnail(path);
        if (image == null || image.isError()) {
            thumbnail.setImage(placeholderThumbnail);
            return;
        }

        if (image.getProgress() >= 1) {
            thumbnail.setImage(image);
        } else {
            // Keep the previous image visible while the replacement loads.
            if (thumbnail.getImage() == null) {
                thumbnail.setImage(placeholderThumbnail);
            }
            image.progressProperty().addListener((observable, oldProgress, progress) -> {
                if (progress.doubleValue() >= 1 && !image.isError() && artwork.getUserData() == card) {
                    thumbnail.setImage(image);
                }
            });
        }

        // Use the placeholder if background loading fails for the current card.
        image.errorProperty().addListener((observable, oldValue, failed) -> {
            if (failed && thumbnail.getUserData() == card) {
                thumbnail.setImage(placeholderThumbnail);
            }
        });
    }

    // Request an image up to twice the card size and load it in the background.
    private Image loadThumbnail(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        try {
            return new Image(Path.of(path).toUri().toString(), CARD_WIDTH * 2, CARD_HEIGHT * 2, true, true, true);
        } catch (InvalidPathException exception) {
            return null;
        }
    }
}
