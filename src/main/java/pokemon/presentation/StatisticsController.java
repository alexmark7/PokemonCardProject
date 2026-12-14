package pokemon.presentation;

import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.PokemonType;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.statistics.StatisticsData;
import pokemon.domain.statistics.StatisticsData.*;
import pokemon.persistence.UserFileReader;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Function;

public class StatisticsController {
    @FXML private ToggleGroup navigationGroup, periodGroup;
    @FXML private VBox overviewPane, overviewFacts, expansionFacts, seriesProgress, otherContent;
    @FXML private HBox expansionsPane, closestSets;
    @FXML private ScrollPane otherPane, expansionScroll;
    @FXML private TilePane expansionTiles;
    @FXML private ComboBox<String> seriesFilter, sortFilter;
    @FXML private Label totalCardsLabel, uniqueCardsLabel, duplicatesLabel, completionLabel,
            donutLabel, catalogueCountLabel, growthValue, growthCaption, historyEmpty, expansionCount, collectionStatus;
    @FXML private Arc completionArc;
    @FXML private LineChart<String, Number> growthChart;
    @FXML private CategoryAxis growthXAxis;
    private final Tooltip growthTooltip = new Tooltip();
    private static final PseudoClass GROWTH_ACTIVE = PseudoClass.getPseudoClass("growth-active");
    private String activeGrowthDate;

    private StatisticsData data = StatisticsData.empty();
    private CardCatalogue catalogue;
    private List<CollectionCardDetails> savedRows;
    private Consumer<ExpansionProgress> expansionAction;
    private Consumer<PokemonType> typeAction;
    private Runnable nonPokemonAction;
    private Runnable collectionChanged;
    private static final String ALL_SERIES = "All series";
    private static final String COMPLETION = "Highest completion";
    private static final String MISSING = "Fewest missing";
    private static final String OWNED = "Most owned";
    private static final String NAME = "Alphabetical";
    @FXML private void initialize() {
        keepSelection(navigationGroup, this::showSelectedView);
        keepSelection(periodGroup, this::updateGrowthChart);
        growthChart.setOnMouseMoved(this::showGrowthTooltip);
        growthTooltip.setStyle("-fx-font-size: 14px; -fx-padding: 10 14; "
                + "-fx-background-color: #24365e; -fx-text-fill: #fffcf4; -fx-background-radius: 6;");
        growthChart.setOnMouseExited(event -> clearGrowthHover());
        growthChart.sceneProperty().addListener((obs, old, scene) -> clearGrowthHover());
        sortFilter.getItems().setAll(COMPLETION, MISSING, OWNED, NAME);
        sortFilter.setValue(COMPLETION);
        seriesFilter.valueProperty().addListener((obs, old, value) -> renderExpansionTiles());
        sortFilter.valueProperty().addListener((obs, old, value) -> renderExpansionTiles());
        expansionScroll.viewportBoundsProperty().addListener((obs, old, bounds) -> resizeExpansionTiles());
        setData(StatisticsData.empty());
    }

    // ToggleButton groups allow deselecting the active button by default. Keep exactly one selected.
    private void keepSelection(ToggleGroup group, Runnable changed) {
        group.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null && old != null) group.selectToggle(old);
            else if (selected != null) changed.run();
        });
    }

    public void setData(StatisticsData data) {
        this.data = data;
        Set<String> series = new TreeSet<>();
        for (ExpansionProgress expansion : data.expansions()) {
            series.add(expansion.series());
        }
        List<String> choices = new ArrayList<>();
        choices.add(ALL_SERIES);
        choices.addAll(series);
        String previousSeries = seriesFilter.getValue();
        if (!seriesFilter.getItems().equals(choices)) {
            seriesFilter.getItems().setAll(choices);
            seriesFilter.setValue(choices.contains(previousSeries) ? previousSeries : ALL_SERIES);
        }
        long started = 0;
        long completed = 0;
        for (ExpansionProgress expansion : data.expansions()) {
            if (expansion.owned() > 0) {
                started++;
            }
            if (expansion.complete()) {
                completed++;
            }
        }
        updateOverview(started, completed);
        renderExpansionSummary(started, completed);
        renderExpansionTiles();
        showSelectedView();
    }

    void setCatalogue(CardCatalogue catalogue) {
        this.catalogue = catalogue;
        savedRows = null;
        refreshSavedCollection();
    }

    void refreshSavedCollection() {
        try {
            List<CollectionCardDetails> rows = UserFileReader.readCollection(catalogue);
            updateSavedRows(rows);
            show(collectionStatus, false);
        } catch (IOException exception) {
            updateSavedRows(List.of());
            showCollectionStatus("Could not read the collection: " + exception.getMessage());
        }
    }

    private void updateSavedRows(List<CollectionCardDetails> rows) {
        if (!rows.equals(savedRows)) {
            savedRows = rows;
            setData(StatisticsData.fromCollection(catalogue, rows));
        }
    }

    @FXML
    private void importCollection() {
        if (catalogue == null) {
            showCollectionStatus("The card catalogue is not loaded.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import collection");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File selected = chooser.showOpenDialog(window());
        if (selected == null) {
            return;
        }
        try {
            List<CollectionCardDetails> imported = UserFileReader.readImport(catalogue, selected.toPath());
            if (UserFileReader.collectionExists()) {
                ButtonType merge = new ButtonType("Merge Entries");
                ButtonType replace = new ButtonType("Replace Current File");
                ButtonType cancel = new ButtonType("Cancel Import", ButtonBar.ButtonData.CANCEL_CLOSE);
                Alert choice = new Alert(Alert.AlertType.CONFIRMATION,
                        "A collection file already exists. What would you like to do?",
                        merge, replace, cancel);
                choice.setTitle("Import collection");
                choice.setHeaderText("Collection file already exists");
                choice.initOwner(window());
                ButtonType selectedAction = choice.showAndWait().orElse(cancel);
                if (selectedAction == cancel) {
                    return;
                }
                if (selectedAction == merge) {
                    List<CollectionCardDetails> current = UserFileReader.readCollection(catalogue);
                    imported = UserFileReader.mergeCollections(current, imported);
                }
            }
            UserFileReader.replaceCollection(imported);
            updateSavedRows(UserFileReader.readCollection(catalogue));
            if (collectionChanged != null) {
                collectionChanged.run();
            }
            showCollectionStatus("Imported " + number(data.totalCards()) + " copies.");
        } catch (IOException exception) {
            showCollectionStatus("Could not import the collection: " + exception.getMessage());
        }
    }

    @FXML
    private void exportCollection() {
        if (!UserFileReader.collectionExists()) {
            showCollectionStatus("There is no collection to export.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export collection");
        chooser.setInitialFileName("collection.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        File selected = chooser.showSaveDialog(window());
        if (selected == null) {
            return;
        }
        try {
            UserFileReader.copyCollectionTo(selected.toPath());
            showCollectionStatus("Exported collection to " + selected.getName() + ".");
        } catch (IOException exception) {
            showCollectionStatus("Could not export the collection: " + exception.getMessage());
        }
    }

    private Window window() {
        return collectionStatus.getScene().getWindow();
    }

    private void showCollectionStatus(String message) {
        collectionStatus.setText(message);
        show(collectionStatus, true);
    }

    void setExpansionAction(Consumer<ExpansionProgress> action) {
        expansionAction = action;
    }

    void setTypeAction(Consumer<PokemonType> action) {
        typeAction = action;
    }

    void setNonPokemonAction(Runnable action) {
        nonPokemonAction = action;
    }

    void setCollectionChangedAction(Runnable action) {
        collectionChanged = action;
    }
    // Return to the existing main catalogue view.
    @FXML
    private void goBack() {
        ViewNavigator.showCatalogue();
    }

    private static String selection(ToggleGroup group) {
        ToggleButton selected = (ToggleButton) group.getSelectedToggle();
        return selected.getText();
    }

    private void showSelectedView() {
        clearGrowthHover();
        String tab = selection(navigationGroup);
        boolean overview = tab.equals("Overview");
        boolean expansions = tab.equals("Expansions");
        show(overviewPane, overview);
        show(expansionsPane, expansions);
        show(otherPane, !overview && !expansions);

        if (overview) {
            updateGrowthChart();
        } else if (expansions) {
            resizeExpansionTiles();
        } else {
            renderOther(tab);
        }
    }

    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private static String number(long value) {
        return String.format(Locale.UK, "%,d", value);
    }

    private static String percent(long owned, long total) {
        if (total == 0) {
            return "—";
        }
        return String.format(Locale.UK, "%.1f%%", 100.0 * owned / total);
    }

    private void updateOverview(long started, long completed) {
        totalCardsLabel.setText(number(data.totalCards()));
        uniqueCardsLabel.setText(number(data.uniqueCards()));
        duplicatesLabel.setText(number(data.totalCards() - data.uniqueCards()));
        String percent = percent(data.uniqueCards(), data.catalogueCards());
        completionLabel.setText(percent);
        donutLabel.setText(percent);
        completionArc.setLength(data.catalogueCards() == 0 ? 0 : -360.0 * data.uniqueCards() / data.catalogueCards());
        completionArc.setVisible(data.uniqueCards() > 0);
        catalogueCountLabel.setText(number(data.uniqueCards()) + " / " + number(data.catalogueCards()) + " cards");
        overviewFacts.getChildren().setAll(
                fact("Missing cards", number(data.catalogueCards() - data.uniqueCards())),
                fact("Expansions started", number(started)),
                fact("Expansions completed", number(completed)));
        closestSets.getChildren().clear();
        List<ExpansionProgress> incomplete = new ArrayList<>();
        for (ExpansionProgress expansion : data.expansions()) {
            if (expansion.owned() > 0 && !expansion.complete()) {
                incomplete.add(expansion);
            }
        }
        incomplete.sort(Comparator.comparingDouble(ExpansionProgress::completion).reversed());
        for (int i = 0; i < Math.min(3, incomplete.size()); i++) {
            ExpansionProgress expansion = incomplete.get(i);
            VBox box = progress(expansion.name(), expansion.owned(), expansion.total(), false);
            HBox.setHgrow(box, Priority.ALWAYS);
            closestSets.getChildren().add(box);
        }
        if (incomplete.isEmpty()) {
            closestSets.getChildren().add(muted("No incomplete started sets"));
        }
    }

    private void renderExpansionSummary(long started, long completed) {
        expansionFacts.getChildren().setAll(fact("Sets started", number(started)),
                fact("Sets completed", number(completed)), fact("Sets in progress", number(started - completed)));
        Map<String, Long> ownedBySeries = new TreeMap<>();
        Map<String, Long> totalBySeries = new TreeMap<>();

        for (ExpansionProgress expansion : data.expansions()) {

            String series = expansion.series();
            long owned = ownedBySeries.getOrDefault(series, 0L);
            long total = totalBySeries.getOrDefault(series, 0L);

            ownedBySeries.put(series, owned + expansion.owned());
            totalBySeries.put(series, total + expansion.total());
        }

        seriesProgress.getChildren().clear();

        for (String series : totalBySeries.keySet()) {
            long owned = ownedBySeries.get(series);
            long total = totalBySeries.get(series);

            seriesProgress.getChildren().add(progress(series, owned, total, true));
        }

        if (totalBySeries.isEmpty()) {
            seriesProgress.getChildren().add(muted("No expansions loaded"));
        }
    }

    private void renderExpansionTiles() {
        String series = seriesFilter.getValue();
        Comparator<ExpansionProgress> comparator = switch (sortFilter.getValue()) {
            case MISSING -> Comparator.comparingLong(ExpansionProgress::missing);
            case OWNED -> Comparator.comparingLong(ExpansionProgress::owned).reversed();
            case NAME -> Comparator.comparing(ExpansionProgress::name, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparingDouble(ExpansionProgress::completion).reversed();
        };
        List<ExpansionProgress> visibleExpansions = new ArrayList<>();
        for (ExpansionProgress expansion : data.expansions()) {
            if (series == null || ALL_SERIES.equals(series) || expansion.series().equals(series)) {
                visibleExpansions.add(expansion);
            }
        }
        visibleExpansions.sort(comparator.thenComparing(ExpansionProgress::name));
        expansionCount.setText(visibleExpansions.size() + " expansions");
        expansionTiles.getChildren().clear();
        for (ExpansionProgress expansion : visibleExpansions) {
            expansionTiles.getChildren().add(expansionTile(expansion));
        }
        resizeExpansionTiles();
    }

    private Region expansionTile(ExpansionProgress expansion) {
        Label name = heading(expansion.name());
        name.setWrapText(true);
        VBox info = new VBox(3, name, muted(expansion.series()));
        info.setMinWidth(0);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label value = new Label(percent(expansion.owned(), expansion.total()));
        value.getStyleClass().add(expansion.complete() ? "stats-complete-value" : "stats-tile-value");
        HBox top = new HBox(8, info, value);
        top.setAlignment(Pos.CENTER_LEFT);
        String count = number(expansion.owned()) + " / " + number(expansion.total()) + " cards";
        String remaining = expansion.complete() ? "Complete" : number(expansion.missing()) + " missing";
        VBox details = new VBox(9, top, bar(expansion.owned(), expansion.total()), fact(count, remaining));
        if (expansionAction == null) {
            details.getStyleClass().addAll("stats-panel", "stats-expansion-tile");
            return details;
        }
        Button tile = drilldownButton(details, "View owned cards in " + expansion.name(),
                () -> expansionAction.accept(expansion));
        tile.getStyleClass().add("stats-expansion-tile");
        return tile;
    }

    private static Button drilldownButton(VBox details, String accessibleText, Runnable action) {
        details.setMinWidth(0);
        details.setMouseTransparent(true);
        Button button = new Button("", details);
        button.getStyleClass().add("stats-drilldown");
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setAlignment(Pos.TOP_LEFT);
        button.setAccessibleText(accessibleText);
        button.setOnAction(event -> action.run());
        return button;
    }

    private void resizeExpansionTiles() {
        double width = expansionScroll.getViewportBounds().getWidth()
                - expansionTiles.snappedLeftInset() - expansionTiles.snappedRightInset();
        if (width <= 0) {
            return;
        }
        double gap = expansionTiles.getHgap();
        int columns = Math.max(1, Math.min(3, (int) ((width + gap) / (295 + gap))));
        double tileWidth = Math.floor((width - gap * (columns - 1) - 2) / columns);
        expansionTiles.setPrefColumns(columns);
        expansionTiles.setPrefTileWidth(tileWidth);
        for (Node node : expansionTiles.getChildren()) {
            Region tile = (Region) node;
            tile.setPrefWidth(tileWidth);
            tile.setMinWidth(0);
            tile.setMaxWidth(tileWidth);
        }
    }

    private void updateGrowthChart() {
        clearGrowthHover();
        growthChart.getData().clear();
        NumberAxis yAxis = (NumberAxis) growthChart.getYAxis();
        yAxis.setAutoRanging(true);
        yAxis.setForceZeroInRange(true);
        LocalDate today = LocalDate.now();
        NavigableMap<LocalDate, Snapshot> history = new TreeMap<>();
        for (Snapshot snapshot : data.history()) {
            if (!snapshot.date().isAfter(today)) {
                history.put(snapshot.date(), snapshot);
            }
        }
        historyEmpty.setVisible(history.isEmpty());
        if (history.isEmpty()) {
            growthValue.setText("—");
            growthCaption.setText("Growth appears when saved copies have an addition date.");
            return;
        }

        String range = selection(periodGroup);
        LocalDate start = today.withDayOfYear(1);

        if (range.equals("Month")) {
            start = today.withDayOfMonth(1);
        } else if (range.equals("Max")) {
            start = history.firstKey();
        }

        // Choose a label and a time interval that fit the selected period.
        boolean daily = range.equals("Month");
        boolean yearly = false;

        if (range.equals("Max")) {
            daily = ChronoUnit.DAYS.between(start, today) < 60;
            yearly = ChronoUnit.MONTHS.between(start, today) > 36;
        }

        String pattern = "MMM uu";

        if (daily) {
            pattern = "d MMM";
        } else if (yearly) {
            pattern = "uuuu";
        }

        DateTimeFormatter dates = DateTimeFormatter.ofPattern(pattern, Locale.UK);

        XYChart.Series<String, Number> total = new XYChart.Series<>();
        total.setName("Total cards");

        XYChart.Series<String, Number> unique = new XYChart.Series<>();
        unique.setName("Unique cards");

        LocalDate cursor = start;

        while (!cursor.isAfter(today)) {

            LocalDate end = cursor;

            if (yearly) {
                end = cursor.withDayOfYear(cursor.lengthOfYear());
            } else if (!daily) {
                end = cursor.withDayOfMonth(cursor.lengthOfMonth());
            }

            if (end.isAfter(today)) {
                end = today;
            }

            // Carry the last known total forward across days with no additions.
            Map.Entry<LocalDate, Snapshot> entry = history.floorEntry(end);
            if (entry != null) {
                String label = cursor.format(dates);
                Snapshot snapshot = entry.getValue();
                String summary = label + "\nTotal cards: " + number(snapshot.total())
                        + "\nUnique cards: " + number(snapshot.unique());
                total.getData().add(growthPoint(label, snapshot.total(), summary));
                unique.getData().add(growthPoint(label, snapshot.unique(), summary));
            }
            cursor = end.plusDays(1);
        }
        growthXAxis.setTickLabelRotation(total.getData().size() > 12 ? -65 : -30);
        if (range.equals("Month")) {
            // Leave room below the lowest dot while keeping the axis in whole cards.
            long lower = unique.getData().getFirst().getYValue().longValue();
            long upper = total.getData().getLast().getYValue().longValue();
            long padding = Math.max(1, (long) Math.ceil((upper - lower) * 0.10));
            long axisStart = Math.max(0, lower - padding);
            long span = upper - axisStart;
            double tick = Math.max(1, Math.ceil(span / 5.0));
            yAxis.setAutoRanging(false);
            yAxis.setForceZeroInRange(false);
            yAxis.setLowerBound(axisStart);
            yAxis.setUpperBound(axisStart + tick * Math.max(1, Math.ceil(span / tick)));
            yAxis.setTickUnit(tick);
        }
        growthChart.getData().addAll(List.of(total, unique));
        // The filled circles are styled separately from JavaFX's default chart symbols.
        for (var series : growthChart.getData()) {
            for (var point : series.getData()) {
                point.getNode().getStyleClass().remove("chart-line-symbol");
            }
        }
        Snapshot last = history.lastEntry().getValue();
        Map.Entry<LocalDate, Snapshot> before = history.lowerEntry(start);
        long previousTotal = before == null ? 0 : before.getValue().total();
        long change = last.total() - previousTotal;
        growthValue.setText((change > 0 ? "+" : "") + number(change));
        growthCaption.setText("Dated copies added in this period and still owned");
    }

    private XYChart.Data<String, Number> growthPoint(String date, long count, String summary) {
        Circle dot = new Circle(3);
        dot.getStyleClass().add("stats-growth-dot");
        StackPane marker = new StackPane(dot);
        marker.setPrefSize(12, 12);
        marker.setAccessibleRole(AccessibleRole.TEXT);
        XYChart.Data<String, Number> point = new XYChart.Data<>(date, count, summary);
        point.setNode(marker);
        return point;
    }

    private void showGrowthTooltip(MouseEvent event) {
        // Pick by distance so the axis and overlapping marker bounds cannot steal the hover.
        XYChart.Data<String, Number> closest = null;
        double distance = 12;
        for (var series : growthChart.getData()) {
            for (var point : series.getData()) {
                Node marker = point.getNode();
                var bounds = marker.getLayoutBounds();
                var center = marker.localToScene(bounds.getCenterX(), bounds.getCenterY());
                double candidate = center.distance(event.getSceneX(), event.getSceneY());
                if (candidate < distance) {
                    closest = point;
                    distance = candidate;
                }
            }
        }
        if (closest == null) {
            clearGrowthHover();
            return;
        }
        highlightGrowthDate(closest.getXValue());
        String summary = (String) closest.getExtraValue();
        if (!growthTooltip.isShowing() || !growthTooltip.getText().equals(summary)) {
            growthTooltip.setText(summary);
            growthTooltip.show(growthChart, event.getScreenX() + 10, event.getScreenY() + 14);
        }
    }

    private void clearGrowthHover() {
        highlightGrowthDate(null);
        growthTooltip.hide();
    }

    private void highlightGrowthDate(String date) {
        if (Objects.equals(activeGrowthDate, date)) {
            return;
        }

        activeGrowthDate = date;
        for (var series : growthChart.getData()) {
            for (var point : series.getData()) {
                point.getNode().pseudoClassStateChanged(GROWTH_ACTIVE, point.getXValue().equals(date));
            }
        }
    }

    private void renderOther(String tab) {
        otherContent.getChildren().clear();
        otherPane.getStyleClass().remove("stats-scroll-frame");
        if (tab.equals("Types")) {
            VBox types = breakdownPanel("Cards collected by type", data.types(), StatisticsController::typeColor, true);
            types.setSpacing(4);
            otherContent.getChildren().add(types);
        } else {
            otherPane.getStyleClass().add("stats-scroll-frame");
            VBox variants = breakdownPanel("Card variants", data.variants(), StatisticsController::finishColor, false);
            VBox rarity = breakdownPanel("Rarity breakdown", data.rarities(), null, false);
            otherContent.getChildren().addAll(panelRow(conditionPanel(), variants), panelRow(rarity, duplicatesPanel()));
        }
    }

    private static HBox panelRow(VBox left, VBox right) {
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        return new HBox(12, left, right);
    }

    private VBox duplicatesPanel() {
        VBox box = panel("Most owned cards");
        List<OwnedCard> cards = data.mostOwned();
        for (int i = 0; i < Math.min(15, cards.size()); i++) {
            OwnedCard card = cards.get(i);
            box.getChildren().add(fact(card.name() + " · " + card.details(), number(card.quantity() - 1) + " extra"));
        }
        if (cards.isEmpty()) {
            box.getChildren().add(muted("No duplicate records"));
        }
        return box;
    }

    private VBox conditionPanel() {
        VBox box = panel("Condition distribution");
        long total = data.totalCards();
        if (total == 0) {
            box.getChildren().add(muted("No condition data yet"));
            return box;
        }
        StackPane donut = new StackPane();
        Pane drawing = new Pane();
        drawing.setMinSize(220, 220);
        drawing.setPrefSize(220, 220);
        drawing.setMaxSize(220, 220);
        Circle track = new Circle(110, 110, 85, Color.TRANSPARENT);
        track.setStroke(Color.web("#ded5c1"));
        track.setStrokeWidth(24);
        drawing.getChildren().add(track);
        VBox legend = new VBox(10);
        legend.setMinWidth(0);
        double angle = 90;
        long highCondition = 0;
        for (Breakdown condition : data.conditions()) {
            double sweep = 360.0 * condition.count() / total;
            String color = conditionColor(condition.name());
            if (sweep > 0) {
                Arc arc = new Arc(110, 110, 85, 85, angle, -sweep);
                arc.setType(ArcType.OPEN);
                arc.setFill(Color.TRANSPARENT);
                arc.setStroke(Color.web(color));
                arc.setStrokeWidth(24);
                drawing.getChildren().add(arc);
            }
            angle -= sweep;
            if (condition.name().equals("Mint") || condition.name().equals("Near Mint")) {
                highCondition += condition.count();
            }
            Region swatch = new Region();
            swatch.setMinSize(10, 10);
            swatch.setMaxSize(10, 10);
            swatch.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 2;");
            String counts = number(condition.count()) + " · " + percent(condition.count(), total);
            HBox item = fact(condition.name(), counts);
            item.getChildren().add(0, swatch);
            legend.getChildren().add(item);
        }
        Label value = new Label(percent(highCondition, total));
        value.getStyleClass().add("stats-value");
        VBox middle = new VBox(2, value, muted("Near Mint or better"));
        middle.setAlignment(Pos.CENTER);
        donut.getChildren().addAll(drawing, middle);
        HBox layout = new HBox(12, donut, legend);
        layout.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(legend, Priority.ALWAYS);
        box.getChildren().add(layout);
        return box;
    }

    private VBox breakdownPanel(String title, List<Breakdown> rows, Function<String, String> color, boolean linkTypes) {
        VBox box = panel(title);
        if (rows.isEmpty()) {
            box.getChildren().add(muted("No data yet"));
            return box;
        }
        List<Breakdown> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.comparingLong(Breakdown::count).reversed());
        long max = sorted.getFirst().count();
        long sum = 0;
        for (Breakdown row : sorted) {
            sum += row.count();
        }
        for (Breakdown row : sorted) {
            ProgressBar progress = bar(row.count(), max);
            if (color != null) {
                progress.setStyle("-fx-accent: " + color.apply(row.name()) + ";");
            }
            String counts = number(row.count()) + " · " + percent(row.count(), sum);
            HBox label = fact(row.name(), counts);
            if (linkTypes && typeAction != null) {
                Button button = drilldownButton(new VBox(5, label, progress),
                        "View owned " + row.name() + " cards, " + counts, () -> openType(row.name()));
                button.getStyleClass().add("stats-type-row");
                button.setMaxWidth(Double.MAX_VALUE);
                box.getChildren().add(button);
            } else {
                box.getChildren().addAll(label, progress);
            }
        }
        return box;
    }

    private void openType(String name) {
        if (name.equals("Non-Pokémon")) {
            nonPokemonAction.run();
        } else {
            typeAction.accept(PokemonType.parse(name));
        }
    }

    private static String typeColor(String name) {
        return switch (name) {
            case "Water" -> "#477ead";
            case "Grass" -> "#648448";
            case "Psychic" -> "#9565a2";
            case "Fire" -> "#c46b48";
            case "Lightning" -> "#b58d35";
            case "Colorless" -> "#92928d";
            case "Fighting" -> "#a77654";
            case "Darkness" -> "#4d4d5c";
            case "Metal" -> "#85939e";
            case "Dragon" -> "#8573a9";
            case "Fairy" -> "#cb94b7";
            default -> "#b1a58f";
        };
    }

    private static String conditionColor(String name) {
        return switch (name) {
            case "Mint" -> "#348568";
            case "Near Mint" -> "#648448";
            case "Excellent" -> "#387bb1";
            case "Good" -> "#8d801e";
            case "Light Played" -> "#b77b22";
            case "Played" -> "#bd6b48";
            case "Poor" -> "#b45a68";
            case "Damaged" -> "#8b4650";
            default -> "#92928d";
        };
    }

    private static String finishColor(String name) {
        return name.equals("Holo") ? "#b6a16e" : "#354f89";
    }

    private static VBox panel(String title) {
        VBox box = new VBox(10, heading(title));
        box.getStyleClass().add("stats-panel");
        box.setMinWidth(0);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private static Label heading(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("stats-section-title");
        return label;
    }

    private static Label muted(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("stats-muted");
        label.setWrapText(true);
        return label;
    }

    private static HBox fact(String name, String value) {
        Label left = muted(name);
        Label right = new Label(value);
        right.getStyleClass().add("stats-fact-value");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(6, left, spacer, right);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static ProgressBar bar(long owned, long total) {
        ProgressBar progress = new ProgressBar(total == 0 ? 0 : (double) owned / total);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.getStyleClass().add("stats-progress");
        if (total > 0 && owned == total) {
            progress.getStyleClass().add("stats-progress-complete");
        }
        return progress;
    }

    private static VBox progress(String name, long owned, long total, boolean showCounts) {
        VBox box = new VBox(5, fact(name, percent(owned, total)), bar(owned, total));
        if (showCounts) {
            box.getChildren().add(muted(number(owned) + " / " + number(total) + " cards"));
        }
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }
}
