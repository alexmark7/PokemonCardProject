package pokemon.presentation;

import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.geometry.HPos;
import javafx.geometry.Rectangle2D;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.ScrollEvent;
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
import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.card.CardFilter;
import pokemon.domain.card.CardFilter.CategoryMode;
import pokemon.domain.card.EvolutionStage;
import pokemon.domain.card.Expansion;
import pokemon.domain.card.PokemonType;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.collection.Condition;
import pokemon.persistence.AppData;
import pokemon.persistence.UserFileReader;
import pokemon.persistence.WishlistFile;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class PokemonUIController {

    private static final String PLACEHOLDER_IMAGE_PATH = AppData.PLACEHOLDER;
    private static final int MIN_CARD_COLUMNS = 3;
    private static final int MIN_CARD_ROWS = 2;
    private static final int VISIBLE_PAGE_SLOTS = 7;
    private static final double CARD_WIDTH = 290;
    private static final double CARD_HEIGHT = 406;
    private static final double CARD_CORNER_RADIUS = 12;
    private static final double THUMBNAIL_RENDER_SCALE = 2;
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
    private TextField pageJumpField;

    @FXML
    private Button pageJumpButton;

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
    private HBox hpTickLabels;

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
    private ToggleButton collectionButton;

    @FXML
    private ToggleButton wishlistButton;

    @FXML
    private VBox collectionStatusBox, collectionStatusOptions, finishOptions, conditionSortBox;

    @FXML
    private ComboBox<String> conditionSort;

    @FXML
    private RadioButton highlightCollectedRadio;

    @FXML
    private RadioButton allFinishesRadio;

    @FXML
    private RadioButton holoOnlyRadio;

    @FXML
    private RadioButton nonHoloOnlyRadio;

    @FXML
    private VBox typeColumn;

    @FXML
    private VBox typeHeader;

    @FXML
    private CheckBox allTypesCheckBox;

    @FXML
    private ComboBox<CategoryMode> categoryFilter;

    private List<ToggleButton> typeButtons;
    private List<CardDetails> gridCards = List.of();
    private List<CardDetails> allCards = List.of();
    private CardCatalogue catalogue;
    private Map<String, List<CollectionCardDetails>> collectionByCardId = Map.of();
    private Set<String> collectedFinishes = Set.of();
    private Set<String> wishlist = Set.of();
    private static final String CATALOGUE_ORDER = "Catalogue order";
    private Map<Condition, Set<String>> collectedIdsByCondition = Map.of();
    private final ColorAdjust missingCardColor = new ColorAdjust(0, -1, -0.12, 0);
    private final CardFilter cardFilter = new CardFilter();
    private boolean updatingFilters;

    private int currentPage = 1;
    private int displayedPage;
    private int displayedPageCount = -1;
    private int displayedStartIndex = -1;
    private final List<HoloSheen> cardThumbnails = new ArrayList<>();
    private Image placeholderThumbnail;
    private PopupManager popupManager;

    // Initialize the card grid, HP label, and type controls after JavaFX loads the screen.
    @FXML
    private void initialize() {
        popupManager = new PopupManager(mainContent, popupOverlay, popupBackground);
        pageJumpField.setTooltip(new Tooltip());
        pageJumpField.textProperty().addListener((observable, oldText, text) -> updatePageJump());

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
        setUpTypeButtons();
        categoryFilter.getItems().setAll(CategoryMode.values());
        categoryFilter.setValue(CategoryMode.ALL);
        typeColumn.disableProperty().bind(categoryFilter.valueProperty().isEqualTo(CategoryMode.NON_POKEMON));
        updateFiltersTogether(() -> setAllTypesSelected(true));

        InvalidationListener filterChanged = observable -> refreshFilters();
        finishOptions.prefWidthProperty().bind(collectionStatusOptions.widthProperty());
        collectionStatusBox.visibleProperty().bind(collectionButton.selectedProperty().not());
        conditionSortBox.visibleProperty().bind(collectionButton.selectedProperty());
        conditionSort.getItems().add(CATALOGUE_ORDER);
        for (Condition condition : Condition.values()) {
            conditionSort.getItems().add(condition.toString());
        }
        conditionSort.setValue(CATALOGUE_ORDER);
        conditionSort.valueProperty().addListener(filterChanged);
        searchField.textProperty().addListener(filterChanged);
        categoryFilter.valueProperty().addListener(filterChanged);
        fromReleaseYearField.textProperty().addListener(filterChanged);
        toReleaseYearField.textProperty().addListener(filterChanged);
        expansionFilter.valueProperty().addListener(filterChanged);
        allFinishesRadio.getToggleGroup().selectedToggleProperty().addListener(filterChanged);
        seriesFilter.valueProperty().addListener(filterChanged);
        rarityFilter.valueProperty().addListener(filterChanged);
        evolutionStageFilter.valueProperty().addListener(filterChanged);
        retreatCostFilter.valueProperty().addListener(filterChanged);
        allCardsRadio.getToggleGroup().selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == highlightCollectedRadio && !updatingFilters) {
                reloadCollection();
            }
            if (!collectionButton.isSelected()) {
                refreshFilters();
            }
        });
        collectionButton.getToggleGroup().selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> {
            if (newToggle == wishlistButton) {
                reloadWishlist();
            }
            if (newToggle == collectionButton) {
                allCardsRadio.getToggleGroup().selectToggle(null);
            } else if (allCardsRadio.getToggleGroup().getSelectedToggle() == null) {
                allCardsRadio.setSelected(true);
            }
            if (!updatingFilters && (newToggle == collectionButton || highlightCollectedRadio.isSelected())) {
                reloadCollection();
            }
            refreshFilters();
        });
        pokemonView.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                if (wishlistButton.isSelected()) {
                    reloadWishlist();
                }
                if (collectionButton.isSelected() || highlightCollectedRadio.isSelected()) {
                    reloadCollection();
                }
                if (wishlistButton.isSelected() || collectionButton.isSelected() || highlightCollectedRadio.isSelected()) {
                    refreshFilters(false);
                }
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
        int minHp = (int) Math.round(hpSlider.getValue());
        Integer retreatCost = retreatCostFilter.getValue();
        List<PokemonType> selectedTypes = new ArrayList<>();
        for (ToggleButton button : typeButtons) {
            if (button.isSelected()) {
                selectedTypes.add(PokemonType.parse(button.getText()));
            }
        }

        cardFilter.setName(searchField.getText());
        cardFilter.setReleaseYearRange(parseYearBound(fromReleaseYearField.getText()),
                parseYearBound(toReleaseYearField.getText()));
        cardFilter.setSetId(expansion == null ? null : expansion.getId());
        cardFilter.setMinHP(minHp == 0 ? null : minHp);
        cardFilter.setSeries(seriesFilter.getValue());
        cardFilter.setRarity(rarityFilter.getValue());
        cardFilter.setStage(evolutionStageFilter.getValue());
        cardFilter.setMinRetreatCost(retreatCost);
        cardFilter.setMaxRetreatCost(retreatCost);
        cardFilter.setCollectedOnly(collectionButton.isSelected());
        CardFilter.HoloMode finish = selectedFinish();
        cardFilter.setHoloMode(finish);
        CategoryMode category = categoryFilter.getValue();
        boolean nonPokemonOnly = category == CategoryMode.NON_POKEMON;
        cardFilter.setCategoryMode(category);
        if (nonPokemonOnly || selectedTypes.size() == typeButtons.size()) {
            cardFilter.setTypes(List.of());
        } else {
            cardFilter.setTypes(selectedTypes);
        }

        if (!nonPokemonOnly && selectedTypes.isEmpty()) {
            gridCards = List.of();
        } else {
            ArrayList<CardDetails> results = cardFilter.filterCards(allCards);
            if (wishlistButton.isSelected()) {
                results.removeIf(card -> !matchesWishlist(card, finish));
            }
            Condition condition = Condition.parse(conditionSort.getValue());
            if (collectionButton.isSelected() && condition != null) {
                Set<String> matchingIds = collectedIdsByCondition.getOrDefault(condition, Set.of());
                results.sort(Comparator.comparing(card -> !matchingIds.contains(card.getId())));
            }
            gridCards = results;
        }
        if (resetPage) {
            currentPage = 1;
        }
        updateCardGrid();
    }

    private CardFilter.HoloMode selectedFinish() {
        if (holoOnlyRadio.isSelected()) {
            return CardFilter.HoloMode.HOLO_ONLY;
        }
        if (nonHoloOnlyRadio.isSelected()) {
            return CardFilter.HoloMode.EXCLUDE_HOLO;
        }
        return CardFilter.HoloMode.ALL;
    }

    private static Integer parseYearBound(String text) {
        String year = text.strip();
        return year.matches("[0-9]{4}") ? Integer.valueOf(year) : null;
    }

    // Bulk changes should only filter the catalogue once.
    private void updateFiltersTogether(Runnable changes) {
        updateFiltersTogether(changes, true);
    }

    private void updateFiltersTogether(Runnable changes, boolean resetPage) {
        updatingFilters = true;
        try {
            changes.run();
        } finally {
            updatingFilters = false;
        }
        refreshFilters(resetPage);
    }

    // Size the type icons to fit the window and keep the All checkbox in sync.
    private void setUpTypeButtons() {
        typeButtons = new ArrayList<>();
        for (Node child : typeColumn.getChildren()) {
            if (child instanceof ToggleButton button) {
                typeButtons.add(button);
            }
        }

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
        for (ToggleButton button : typeButtons) {
            button.setSelected(selected);
        }
    }

    // Show a dash for a mixed selection and check All only when every type is selected.
    private void updateAllTypesCheckBox() {
        int selectedCount = 0;
        for (ToggleButton button : typeButtons) {
            if (button.isSelected()) {
                selectedCount++;
            }
        }
        boolean allSelected = selectedCount == typeButtons.size();
        allTypesCheckBox.setSelected(allSelected);
        allTypesCheckBox.setIndeterminate(selectedCount > 0 && !allSelected);
    }

    // Open the collection popup for the card the user clicked.
    private void openCard(CardDetails card) {
        try {
            FXMLLoader loader = new FXMLLoader(FxmlResources.url("fxml/add-card-to-collection.fxml"));
            Region popup = loader.load();
            AddCardToCollectionController controller = loader.getController();
            controller.setPopupManager(popupManager);
            controller.setCard(catalogue, card);
            if (wishlistButton.isSelected()) {
                controller.showFinish(displayHolo(card));
            }
            controller.setOnWishlistChanged(() -> {
                reloadWishlist();
                refreshFilters(false);
            });
            controller.setOnSaved(() -> {
                reloadCollection();
                refreshFilters(false);
                ViewNavigator.collectionSaved();
            });
            popupManager.openPopup(popup);
        } catch (IOException exception) {
            System.err.println("Could not open the card popup: " + exception.getMessage());
        }
    }

    // Open the collection statistics view.
    @FXML
    private void openStatistics() {
        ViewNavigator.showStatistics();
    }

    void showCollectionByExpansion(String setId) {
        reloadCollection();
        updateFiltersTogether(() -> {
            resetFilterControls();
            for (Expansion expansion : expansionFilter.getItems()) {
                if (expansion != null && setId.equals(expansion.getId())) {
                    expansionFilter.setValue(expansion);
                    break;
                }
            }
            collectionButton.setSelected(true);
        });
    }

    void showCollectionByType(PokemonType type) {
        reloadCollection();
        updateFiltersTogether(() -> {
            resetFilterControls();
            categoryFilter.setValue(CategoryMode.POKEMON);
            for (ToggleButton button : typeButtons) {
                button.setSelected(PokemonType.parse(button.getText()) == type);
            }
            collectionButton.setSelected(true);
        });
    }

    void showNonPokemonCollection() {
        reloadCollection();
        updateFiltersTogether(() -> {
            resetFilterControls();
            categoryFilter.setValue(CategoryMode.NON_POKEMON);
            collectionButton.setSelected(true);
        });
    }

    // Reset the filters to their defaults and select every type again.
    @FXML
    private void clearFilters() {
        updateFiltersTogether(() -> {
            resetFilterControls();
            if (!collectionButton.isSelected()) {
                wishlistButton.setSelected(false);
                allCardsRadio.setSelected(true);
            }
        }, false);
    }

    private void resetFilterControls() {
        searchField.clear();
        categoryFilter.setValue(CategoryMode.ALL);
        fromReleaseYearField.clear();
        toReleaseYearField.clear();
        expansionFilter.getSelectionModel().clearSelection();
        hpSlider.setValue(hpSlider.getMin());
        seriesFilter.getSelectionModel().clearSelection();
        rarityFilter.getSelectionModel().clearSelection();
        evolutionStageFilter.getSelectionModel().clearSelection();
        retreatCostFilter.getSelectionModel().clearSelection();
        allFinishesRadio.setSelected(true);
        conditionSort.setValue(CATALOGUE_ORDER);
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
        reloadCollection();
        displayedStartIndex = -1;
        // Thumbnails follow catalogue order, so discard them when changing the card list.
        cardThumbnails.clear();
        cardGrid.getChildren().clear();
        placeholderThumbnail = allCards.isEmpty() ? null : loadThumbnail(PLACEHOLDER_IMAGE_PATH);
        updateFiltersTogether(() -> populateFilters(catalogue));
    }

    private void reloadCollection() {
        if (catalogue == null) {
            return;
        }

        Map<String, List<CollectionCardDetails>> entriesByCardId = new HashMap<>();
        Set<String> ownedFinishes = new HashSet<>();
        Map<Condition, Set<String>> idsByCondition = new EnumMap<>(Condition.class);

        try {
            List<CollectionCardDetails> entries = UserFileReader.readCollection(catalogue);

            for (CollectionCardDetails entry : entries) {

                String cardId = entry.getCardId();
                Condition condition = entry.getCondition();

                // Keep all copies of the same card together.
                if (!entriesByCardId.containsKey(cardId)) {
                    entriesByCardId.put(cardId, new ArrayList<>());
                }

                entriesByCardId.get(cardId).add(entry);
                ownedFinishes.add(WishlistFile.entry(cardId, entry.isHolo()));

                // Older collections can have cards without a condition.
                if (condition == null) {
                    continue;
                }

                if (!idsByCondition.containsKey(condition)) {
                    idsByCondition.put(condition, new HashSet<>());
                }

                idsByCondition.get(condition).add(cardId);
            }

        } catch (IOException exception) {
            System.err.println("Could not read the collection: " + exception.getMessage());
        }
        collectionByCardId = entriesByCardId;
        collectedFinishes = ownedFinishes;
        collectedIdsByCondition = idsByCondition;
        cardFilter.setCollectedCardIds(collectionByCardId.keySet());
    }

    void refreshCollectionAfterImport() {
        reloadCollection();
        refreshFilters(false);
    }

    private void reloadWishlist() {
        try {
            wishlist = WishlistFile.read();
        } catch (IOException exception) {
            System.err.println("Could not read Wishlist: " + exception.getMessage());
        }
    }

    private boolean isStarred(CardDetails card, boolean holo) {
        return card.hasFinish(holo) && wishlist.contains(WishlistFile.entry(card.getId(), holo));
    }

    private boolean displayHolo(CardDetails card) {
        if (!wishlistButton.isSelected()) {
            return card.isHolo();
        }
        return !nonHoloOnlyRadio.isSelected() && isStarred(card, true);
    }

    private boolean matchesWishlist(CardDetails card, CardFilter.HoloMode finish) {
        return switch (finish) {
            case ALL -> isStarred(card, false) || isStarred(card, true);
            case HOLO_ONLY -> isStarred(card, true);
            case EXCLUDE_HOLO -> isStarred(card, false);
        };
    }

    private void updatePageButtons(int pageCount) {
        if (currentPage == displayedPage && pageCount == displayedPageCount) {
            return;
        }
        displayedPage = currentPage;
        displayedPageCount = pageCount;
        updatePageJump();

        Map<Integer, Button> existingButtons = new HashMap<>();
        for (Node child : pageButtons.getChildren()) {
            if (child instanceof Button button) {
                existingButtons.put((Integer) button.getUserData(), button);
            }
        }

        List<Integer> pages = new ArrayList<>();
        if (pageCount > 0) {
            pages.add(1);
            // Show nearby pages, with a few extra consecutive choices at either end.
            int firstNearby = currentPage <= 4 ? 2 : Math.min(currentPage - 1, pageCount - 4);
            int lastNearby = currentPage >= pageCount - 3 ? pageCount - 1 : Math.max(5, currentPage + 1);
            if (pageCount <= VISIBLE_PAGE_SLOTS) {
                firstNearby = 2;
                lastNearby = pageCount - 1;
            }
            for (int page = Math.max(2, firstNearby); page <= Math.min(pageCount - 1, lastNearby); page++) {
                pages.add(page);
            }
            if (pageCount > 1) {
                pages.add(pageCount);
            }
        }

        List<Node> controls = new ArrayList<>();
        int previousPage = 0;
        for (int page : pages) {
            if (page > previousPage + 1) {
                Label gap = new Label("…");
                gap.getStyleClass().add("page-slot");
                gap.setAccessibleText("Pages " + (previousPage + 1) + " to " + (page - 1) + " omitted");
                controls.add(gap);
            }
            if (page == pageCount && pageCount > VISIBLE_PAGE_SLOTS) {
                // Keep the last button anchored even if this page window uses fewer slots.
                while (controls.size() < VISIBLE_PAGE_SLOTS - 1) {
                    Region spacer = new Region();
                    spacer.getStyleClass().add("page-slot");
                    controls.add(spacer);
                }
            }
            Button button = existingButtons.get(page);
            if (button == null) {
                button = new Button(Integer.toString(page));
                button.setId("page" + page + "Button");
                button.setUserData(page);
                button.getStyleClass().add("page-slot");
                button.setOnAction(event -> {
                    currentPage = page;
                    updateCardGrid();
                });
            }
            boolean active = page == currentPage;
            button.setDisable(active);
            button.setAccessibleText(active ? "Page " + page + ", current page" : "Page " + page);
            if (active && !button.getStyleClass().contains("current-page")) {
                button.getStyleClass().add("current-page");
            } else if (!active) {
                button.getStyleClass().remove("current-page");
            }
            controls.add(button);
            previousPage = page;
        }
        pageButtons.getChildren().setAll(controls);
    }

    private int requestedPage() {
        try {
            return Integer.parseInt(pageJumpField.getText().strip());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private void updatePageJump() {
        int page = requestedPage();
        pageJumpField.setDisable(displayedPageCount < 2);
        pageJumpField.getTooltip().setText("Enter a page from 1 to " + Math.max(1, displayedPageCount));
        pageJumpButton.setDisable(displayedPageCount < 2 || page < 1 || page > displayedPageCount);
    }

    @FXML
    private void jumpToPage() {
        if (pageJumpButton.isDisabled()) {
            return;
        }
        currentPage = requestedPage();
        updateCardGrid();
        pageJumpField.clear();
    }

    @FXML
    private void scrollPages(ScrollEvent event) {
        double delta = event.getDeltaY();
        if (delta == 0 || event.isInertia() || event.isControlDown()) {
            return;
        }
        int nextPage = currentPage + (delta < 0 ? 1 : -1);
        if (nextPage >= 1 && nextPage <= displayedPageCount) {
            currentPage = nextPage;
            updateCardGrid();
            event.consume();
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

        int pageCount = 0;

        if (cardsPerPage > 0) {
            pageCount = (int) Math.ceil((double) gridCards.size() / cardsPerPage);
        }

        currentPage = Math.min(currentPage, Math.max(1, pageCount));
        updatePageButtons(pageCount);

        int startIndex = (currentPage - 1) * cardsPerPage;
        int cardCount = Math.min(cardsPerPage, gridCards.size() - startIndex);

        if (displayedStartIndex != startIndex) {
            displayedStartIndex = startIndex;
            cardThumbnails.clear();
            cardGrid.getChildren().clear();
        }
        if (cardCount == 0) {
            cardGrid.getChildren().clear();
            return;
        }

        updateThumbnails(startIndex, cardCount);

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
            return;
        }

        setUpCardSlots(columns, rows, slotWidth, slotHeight);

        // Place cards left to right, filling each row before starting the next.
        List<Node> visibleCards = new ArrayList<>(cardCount);
        for (int index = 0; index < cardCount; index++) {
            Node view = cardThumbnails.get(index).view();
            int row = index / columns;
            int column = index % columns;
            GridPane.setColumnIndex(view, column);
            GridPane.setRowIndex(view, row);
            visibleCards.add(view);
        }
        cardGrid.getChildren().setAll(visibleCards);
    }

    // Reuse the thumbnails when only the filters or the window size change.
    private void updateThumbnails(int startIndex, int cardCount) {

        while (cardThumbnails.size() < cardCount) {
            cardThumbnails.add(createThumbnail());
        }

        for (int index = 0; index < cardCount; index++) {

            CardDetails card = gridCards.get(startIndex + index);
            HoloSheen thumbnail = cardThumbnails.get(index);
            Node view = thumbnail.view();

            if (view.getUserData() != card) {
                setCardPicture(thumbnail, card);
            }

            boolean holo = displayHolo(card);
            thumbnail.setHolo(holo);

            // The wishlist tracks normal and holo copies separately.
            boolean owned;

            if (wishlistButton.isSelected()) {
                String finish = WishlistFile.entry(card.getId(), holo);
                owned = collectedFinishes.contains(finish);
            } else {
                owned = collectionByCardId.containsKey(card.getId());
            }

            if (highlightCollectedRadio.isSelected() && !owned) {
                view.setEffect(missingCardColor);
                view.setAccessibleText(card.getName() + " (missing)");
            } else {
                view.setEffect(null);
                view.setAccessibleText(card.getName());
            }

            updateCollectionBadge(thumbnail, card);
        }
    }

    private void updateCollectionBadge(HoloSheen thumbnail, CardDetails card) {
        if (!collectionButton.isSelected()) {
            thumbnail.setCollectionCount(0, List.of(), null);
            return;
        }

        Map<Condition, Long> countsByCondition = new EnumMap<>(Condition.class);
        long total = 0;
        long unspecified = 0;

        List<CollectionCardDetails> entries = collectionByCardId.getOrDefault(card.getId(), List.of());

        for (CollectionCardDetails entry : entries) {

            Condition condition = entry.getCondition();
            long quantity = entry.getQuantity();
            total += quantity;

            if (condition == null) {
                unspecified += quantity;
            } else {
                long previous = countsByCondition.getOrDefault(condition, 0L);
                countsByCondition.put(condition, previous + quantity);
            }
        }

        List<String> details = new ArrayList<>();
        details.add(total + (total == 1 ? " copy owned" : " copies owned"));
        List<Label> conditionTags = new ArrayList<>();
        for (Map.Entry<Condition, Long> count : countsByCondition.entrySet()) {
            details.add(count.getKey() + ": " + count.getValue());
            conditionTags.add(conditionTag(shortCondition(count.getKey()), count.getValue(), count.getKey().toString()));
        }
        if (unspecified > 0) {
            details.add("Unspecified: " + unspecified);
            conditionTags.add(conditionTag("?", unspecified, "Unspecified"));
        }
        thumbnail.setCollectionCount(total, conditionTags, String.join("\n", details));
    }

    private String shortCondition(Condition condition) {
        return switch (condition) {
            case MINT -> "MT";
            case NEAR_MINT -> "NM";
            case EXCELLENT -> "EX";
            case GOOD -> "GD";
            case LIGHT_PLAYED -> "LP";
            case PLAYED -> "PD";
            case POOR -> "PR";
            case DAMAGED -> "DD";
        };
    }

    private Label conditionTag(String label, long quantity, String conditionName) {
        Label tag = new Label(label + "\n×" + quantity);
        tag.getStyleClass().addAll("collection-condition-tag",
                "condition-" + conditionName.toLowerCase(Locale.ROOT).replace(' ', '-'));
        return tag;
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
        double arc = 2 * CARD_CORNER_RADIUS * THUMBNAIL_RENDER_SCALE;
        roundedClip.setArcWidth(arc);
        roundedClip.setArcHeight(arc);
        thumbnail.setClip(roundedClip);
        HoloSheen artwork = new HoloSheen(thumbnail, THUMBNAIL_RENDER_SCALE, false);
        artwork.view().getStyleClass().add("card-thumbnail");
        return artwork;
    }

    // Show the card artwork or the shared placeholder if the artwork fails to load.
    private void setCardPicture(HoloSheen artwork, CardDetails card) {
        ImageView thumbnail = artwork.image();
        Node view = artwork.view();
        view.setUserData(card);
        view.setOnMouseClicked(event -> openCard(card));

        String path = card.getImagePath();
        Image image = PLACEHOLDER_IMAGE_PATH.equals(path) ? placeholderThumbnail : loadThumbnail(path);
        if (image == null || image.isError()) {
            image = placeholderThumbnail;
        }
        thumbnail.setViewport(null);
        thumbnail.setImage(image);
        if (image != null && !image.isError() && image.getWidth() < image.getHeight()) {
            // Fill the portrait frame without stretching scans or cropping landscape artwork.
            double width = Math.min(image.getWidth(), image.getHeight() * CARD_WIDTH / CARD_HEIGHT);
            double height = Math.min(image.getHeight(), image.getWidth() * CARD_HEIGHT / CARD_WIDTH);
            thumbnail.setViewport(new Rectangle2D((image.getWidth() - width) / 2,
                    (image.getHeight() - height) / 2, width, height));
        }
    }

    // Decode local thumbnails before JavaFX paints the new page, so placeholders do not flash.
    private Image loadThumbnail(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        try {
            return new Image(Path.of(path).toUri().toString(), CARD_WIDTH * THUMBNAIL_RENDER_SCALE,
                    CARD_HEIGHT * THUMBNAIL_RENDER_SCALE, true, true, false);
        } catch (InvalidPathException exception) {
            return null;
        }
    }
}
