package pokemon.presentation;

import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.shape.Arc;
import javafx.scene.shape.Circle;
import pokemon.domain.card.CardCatalogue;
import pokemon.domain.card.CardDetails;
import pokemon.domain.card.PokemonType;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.statistics.StatisticsData;
import pokemon.domain.statistics.StatisticsDemoData;
import pokemon.domain.statistics.StatisticsData.*;
import pokemon.persistence.UserFileReader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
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
    private List<ExpansionProgress> catalogueExpansions = List.of();
    private List<CollectionCardDetails> collection = List.of();
    private CollectionVersion collectionVersion;
    private Consumer<ExpansionProgress> expansionAction;
    private Consumer<PokemonType> typeAction;
    private Runnable nonPokemonAction;
    private boolean expansionTilesDirty = true;
    private static final String ALL_SERIES = "All series";
    private static final String COMPLETION = "Highest completion";
    private static final String MISSING = "Fewest missing";
    private static final String OWNED = "Most owned";
    private static final String NAME = "Alphabetical";
    private static final Path COLLECTION_FILE = Path.of("data/collection.csv");

    private record CollectionVersion(Object fileKey, FileTime modified, long size) {}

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
        seriesFilter.valueProperty().addListener((obs, old, value) -> {
            expansionTilesDirty = true;
            renderExpansionTiles();
        });
        sortFilter.valueProperty().addListener((obs, old, value) -> {
            expansionTilesDirty = true;
            renderExpansionTiles();
        });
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
        this.data = Objects.requireNonNull(data);
        expansionTilesDirty = true;
        String previousSeries = seriesFilter.getValue();
        seriesFilter.getItems().setAll(ALL_SERIES);
        seriesFilter.getItems().addAll(expansions().stream().map(ExpansionProgress::series).distinct().sorted().toList());
        seriesFilter.setValue(seriesFilter.getItems().contains(previousSeries) ? previousSeries : ALL_SERIES);
        updateOverview();
        renderExpansionSummary();
        renderExpansionTiles();
        showSelectedView();
    }

    public void showDemo() {
        setData(StatisticsDemoData.create());
    }

    void setCatalogue(CardCatalogue catalogue) {
        this.catalogue = catalogue;
        collectionVersion = readCollectionVersion();
        catalogueExpansions = buildExpansionProgress(UserFileReader.readCollectedCardIds(catalogue));
        showDemo();
    }

    void refreshExpansionsIfChanged() {
        CollectionVersion version = readCollectionVersion();
        if (!Objects.equals(collectionVersion, version)) {
            collectionVersion = version;
            updateExpansionProgress(UserFileReader.readCollectedCardIds(catalogue));
        }
    }

    private static CollectionVersion readCollectionVersion() {
        try {
            var attributes = Files.readAttributes(COLLECTION_FILE, BasicFileAttributes.class);
            return new CollectionVersion(attributes.fileKey(), attributes.lastModifiedTime(), attributes.size());
        } catch (IOException exception) {
            return null;
        }
    }

    private void updateExpansionProgress(Set<String> owned) {
        var updated = buildExpansionProgress(owned);
        if (!catalogueExpansions.equals(updated)) {
            catalogueExpansions = updated;
            setData(data);
        }
    }

    private List<ExpansionProgress> buildExpansionProgress(Set<String> owned) {
        Map<String, List<CardDetails>> cardsBySet = new LinkedHashMap<>();
        for (CardDetails card : catalogue.getCards()) {
            cardsBySet.computeIfAbsent(card.getSetId(), key -> new ArrayList<>()).add(card);
        }
        return cardsBySet.values().stream().map(cards -> {
            CardDetails first = cards.getFirst();
            long count = cards.stream().map(CardDetails::getId).filter(owned::contains).distinct().count();
            return new ExpansionProgress(first.getSetName(), Objects.toString(first.getSeries(), ""),
                    count, cards.size(), null, first.getSetId());
        }).toList();
    }

    private List<ExpansionProgress> expansions() {
        return catalogue == null ? data.expansions() : catalogueExpansions;
    }

    @FXML private void importCollection() {
        if (catalogue == null) {
            showCollectionStatus("The card catalogue is not loaded.");
            return;
        }
        collectionVersion = readCollectionVersion();
        collection = UserFileReader.importCompleteCollection(catalogue);
        Set<String> owned = new HashSet<>();
        for (CollectionCardDetails card : collection) {
            owned.add(card.getCardId());
        }
        updateExpansionProgress(owned);
        showCollectionStatus(collection.isEmpty()
                ? "No complete collection loaded from data/collection.csv."
                : "Imported " + collection.size() + " cards from data/collection.csv.");
    }

    void reloadImportedCollection() {
        if (!collection.isEmpty()) {
            collection = UserFileReader.importCompleteCollection(catalogue);
        }
    }

    @FXML private void exportCollection() {
        if (collection.isEmpty()) {
            showCollectionStatus("Load a collection before exporting.");
            return;
        }
        if (UserFileReader.exportToCSV(collection)) {
            refreshExpansionsIfChanged();
            showCollectionStatus("Exported " + collection.size() + " cards to data/collection.csv.");
        } else {
            showCollectionStatus("Could not export the collection to data/collection.csv.");
        }
    }

    private void showCollectionStatus(String message) {
        collectionStatus.setText(message);
        show(collectionStatus, true);
    }

    public void setExpansionAction(Consumer<ExpansionProgress> action) {
        expansionAction = action;
        expansionTilesDirty = true;
        renderExpansionTiles();
    }

    void setTypeAction(Consumer<PokemonType> action) {
        typeAction = action;
    }

    void setNonPokemonAction(Runnable action) {
        nonPokemonAction = action;
    }
    // Return to the existing main catalogue view.
    @FXML
    private void goBack() {
        ViewNavigator.showCatalogue();
    }

    private static String selection(ToggleGroup group) {
        return group.getSelectedToggle() instanceof ToggleButton b ? b.getText() : "";
    }
    private void showSelectedView() {
        clearGrowthHover();
        String tab = selection(navigationGroup);
        show(overviewPane, tab.equals("Overview"));
        show(expansionsPane, tab.equals("Expansions"));
        show(otherPane, !tab.equals("Overview") && !tab.equals("Expansions"));
        if (tab.equals("Overview")) updateGrowthChart();
        else if (tab.equals("Expansions")) renderExpansionTiles();
        else renderOther(tab);
    }
    private static void show(Node node, boolean visible) { node.setVisible(visible); node.setManaged(visible); }
    private static String number(long value) { return String.format(Locale.UK, "%,d", value); }
    private static String percent(long owned, long total) { return total == 0 ? "—" : String.format(Locale.UK, "%.1f%%", 100.0 * owned / total); }
    private long started() { return expansions().stream().filter(e -> e.owned() > 0).count(); }
    private long completed() { return expansions().stream().filter(ExpansionProgress::complete).count(); }

    private void updateOverview() {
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
                fact("Expansions started", number(started())),
                fact("Expansions completed", number(completed())));
        closestSets.getChildren().clear();
        expansions().stream().filter(e -> e.owned() > 0 && !e.complete())
                .sorted(Comparator.comparingDouble(ExpansionProgress::completion).reversed()).limit(3)
                .forEach(e -> {
                    VBox box = progress(e.name(), e.owned(), e.total(), false);
                    HBox.setHgrow(box, Priority.ALWAYS);
                    closestSets.getChildren().add(box);
                });
        if (closestSets.getChildren().isEmpty()) closestSets.getChildren().add(muted("No incomplete started sets"));
    }

    private void renderExpansionSummary() {
        expansionFacts.getChildren().setAll(fact("Sets started", number(started())),
                fact("Sets completed", number(completed())), fact("Sets in progress", number(started()-completed())));
        Map<String, long[]> totals = new TreeMap<>();
        for (ExpansionProgress e : expansions()) {
            long[] t = totals.computeIfAbsent(e.series(), key -> new long[2]);
            t[0] += e.owned(); t[1] += e.total();
        }
        seriesProgress.getChildren().clear();
        totals.forEach((name, t) -> seriesProgress.getChildren().add(progress(name, t[0], t[1], true)));
        if (totals.isEmpty()) seriesProgress.getChildren().add(muted("No expansions loaded"));
    }

    private void renderExpansionTiles() {
        if (expansionTiles == null || !expansionTilesDirty) return;
        String series = seriesFilter.getValue();
        String sort = sortFilter.getValue();
        Comparator<ExpansionProgress> comparator = switch (sort == null ? COMPLETION : sort) {
            case MISSING -> Comparator.comparingLong(ExpansionProgress::missing);
            case OWNED -> Comparator.comparingLong(ExpansionProgress::owned).reversed();
            case NAME -> Comparator.comparing(ExpansionProgress::name, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparingDouble(ExpansionProgress::completion).reversed();
        };
        var visible = expansions().stream().filter(e -> series == null || ALL_SERIES.equals(series) || e.series().equals(series))
                .sorted(comparator.thenComparing(ExpansionProgress::name)).toList();
        expansionCount.setText(visible.size() + " expansions");
        expansionTiles.getChildren().clear();
        for (ExpansionProgress e : visible) expansionTiles.getChildren().add(expansionTile(e));
        resizeExpansionTiles();
        expansionTilesDirty = false;
    }

    private Region expansionTile(ExpansionProgress e) {
        Label name = heading(e.name()); name.setWrapText(true);
        VBox info = new VBox(3, name, muted(e.series()));
        info.setMinWidth(0); HBox.setHgrow(info, Priority.ALWAYS);
        HBox top = new HBox(8); top.setAlignment(Pos.CENTER_LEFT);
        if (e.logoUrl() != null && !e.logoUrl().isBlank()) {
            try {
                ImageView logo = new ImageView(new Image(e.logoUrl(), 65, 38, true, true, true));
                logo.setFitWidth(65); logo.setFitHeight(38); logo.setPreserveRatio(true);
                top.getChildren().add(logo);
            } catch (IllegalArgumentException ignored) { /* Optional logo must not prevent rendering. */ }
        }
        Label value = new Label(percent(e.owned(), e.total()));
        value.getStyleClass().add(e.complete() ? "stats-complete-value" : "stats-tile-value");
        top.getChildren().addAll(info, value);
        VBox details = new VBox(9, top, bar(e.owned(), e.total()),
                fact(number(e.owned()) + " / " + number(e.total()) + " cards", e.complete() ? "Complete" : number(e.missing()) + " missing"));
        if (expansionAction == null || e.setId() == null) {
            details.getStyleClass().addAll("stats-panel", "stats-expansion-tile");
            return details;
        }
        Button tile = drilldownButton(details, "View cards and highlight collected cards in " + e.name(),
                () -> expansionAction.accept(e));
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
        if (width <= 0) return;
        double gap = expansionTiles.getHgap();
        int columns = Math.max(1, Math.min(3, (int) ((width + gap) / (295 + gap))));
        double tileWidth = Math.floor((width - gap * (columns - 1) - 2) / columns);
        expansionTiles.setPrefColumns(columns);
        expansionTiles.setPrefTileWidth(tileWidth);
        for (Node node : expansionTiles.getChildren()) if (node instanceof Region region) {
            region.setPrefWidth(tileWidth); region.setMinWidth(0); region.setMaxWidth(tileWidth);
        }
    }

    // Historical snapshots are cumulative totals, not fictional monthly purchases.
    // Duplicate dates retain the last provided snapshot. Missing days carry forward only
    // after a real snapshot exists. Never invent a zero balance before recorded history.
    private NavigableMap<LocalDate, Snapshot> snapshots() {
        NavigableMap<LocalDate, Snapshot> result = new TreeMap<>();
        for (Snapshot s : data.history()) if (!s.date().isAfter(LocalDate.now())) result.put(s.date(), s);
        return result;
    }
    private void updateGrowthChart() {
        clearGrowthHover();
        growthChart.getData().clear();
        NumberAxis yAxis = (NumberAxis) growthChart.getYAxis();
        yAxis.setAutoRanging(true);
        yAxis.setForceZeroInRange(true);
        var history = snapshots();
        historyEmpty.setVisible(history.isEmpty());
        if (history.isEmpty()) {
            growthValue.setText("—"); growthCaption.setText("Record collection totals to enable growth statistics.");
            return;
        }
        LocalDate today = LocalDate.now();
        String range = selection(periodGroup);
        LocalDate start = switch (range) {
            case "Month" -> today.withDayOfMonth(1);
            case "Max" -> history.firstKey();
            default -> today.withDayOfYear(1);
        };
        boolean daily = range.equals("Month") || (range.equals("Max") && ChronoUnit.DAYS.between(start, today) < 60);
        boolean yearly = range.equals("Max") && ChronoUnit.MONTHS.between(start, today) > 36;
        var total = new XYChart.Series<String, Number>(); total.setName("Total cards");
        var unique = new XYChart.Series<String, Number>(); unique.setName("Unique cards");
        LocalDate cursor = start;
        while (!cursor.isAfter(today)) {
            LocalDate end = daily ? cursor : yearly ? cursor.withDayOfYear(1).plusYears(1).minusDays(1)
                    : cursor.withDayOfMonth(1).plusMonths(1).minusDays(1);
            if (end.isAfter(today)) end = today;
            var entry = history.floorEntry(end);
            if (entry != null) {
                String label = cursor.format(DateTimeFormatter.ofPattern(daily ? "d MMM" : yearly ? "uuuu" : "MMM uu", Locale.UK));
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
            long lower = unique.getData().stream()
                    .mapToLong(point -> point.getYValue().longValue()).min().orElseThrow();
            long upper = total.getData().stream()
                    .mapToLong(point -> point.getYValue().longValue()).max().orElseThrow();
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
        growthChart.getData().addAll(total, unique);
        // The filled circles are styled separately from JavaFX's default chart symbols.
        for (var series : growthChart.getData()) {
            for (var point : series.getData()) {
                point.getNode().getStyleClass().remove("chart-line-symbol");
            }
        }
        Snapshot last = history.lastEntry().getValue();
        var before = history.lowerEntry(start);
        var firstInRange = history.ceilingEntry(start);
        Snapshot baseline = before != null ? before.getValue() : firstInRange != null ? firstInRange.getValue() : last;
        long change = last.total() - baseline.total();
        growthValue.setText((change > 0 ? "+" : "") + number(change));
        growthCaption.setText(before != null ? "Net cards added in selected period" : "Net change since first recorded snapshot");
    }

    private XYChart.Data<String, Number> growthPoint(String date, long count, String summary) {
        var dot = new Circle(3);
        dot.getStyleClass().add("stats-growth-dot");
        var marker = new StackPane(dot);
        marker.setPrefSize(12, 12);
        marker.setAccessibleRole(AccessibleRole.TEXT);
        var point = new XYChart.Data<String, Number>(date, count, summary);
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
        if (Objects.equals(activeGrowthDate, date)) return;
        activeGrowthDate = date;
        for (var series : growthChart.getData()) {
            for (var point : series.getData()) {
                point.getNode().pseudoClassStateChanged(GROWTH_ACTIVE, point.getXValue().equals(date));
            }
        }
    }

    private void renderOther(String tab) {
        otherContent.getChildren().clear();
        switch (tab) {
            case "Types" -> {
                VBox types = breakdownPanel("Cards collected by type", data.types(), row -> {
                    if ("Non-Pokémon".equals(row.name())) {
                        return nonPokemonAction;
                    }
                    PokemonType type = PokemonType.parse(row.name());
                    return type == null || typeAction == null ? null : () -> typeAction.accept(type);
                });
                types.setSpacing(4);
                otherContent.getChildren().add(types);
            }
            case "Conditions, rarity & duplicates" -> {
                HBox row = new HBox(12, conditionPanel(), breakdownPanel("Card variants", data.variants()));
                for (Node n : row.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);
                otherContent.getChildren().add(row);
                VBox rarity = breakdownPanel("Rarity breakdown", data.rarities());
                VBox duplicates = panel(); duplicates.getChildren().add(heading("Most owned cards"));
                data.mostOwned().stream().filter(c -> c.quantity() > 1).sorted(Comparator.comparingLong(OwnedCard::quantity).reversed())
                        .limit(15).forEach(c -> duplicates.getChildren().add(fact(c.name()+" · "+c.details(), number(c.quantity()-1)+" extra")));
                if (duplicates.getChildren().size() == 1) duplicates.getChildren().add(muted("No duplicate records"));
                HBox rarityRow = new HBox(12, rarity, duplicates);
                HBox.setHgrow(rarity, Priority.ALWAYS); HBox.setHgrow(duplicates, Priority.ALWAYS);
                otherContent.getChildren().add(rarityRow);
            }
            default -> { }
        }
    }

    private VBox conditionPanel() {
        VBox box = panel(); box.setMinWidth(0); box.getChildren().add(heading("Condition distribution"));
        long total = data.conditions().stream().mapToLong(Breakdown::count).sum();
        if (total == 0) { box.getChildren().add(muted("No condition data yet")); return box; }
        StackPane donut = new StackPane();
        Pane drawing = new Pane(); drawing.setMinSize(220,220); drawing.setPrefSize(220,220); drawing.setMaxSize(220,220);
        var track = new javafx.scene.shape.Circle(110,110,85,javafx.scene.paint.Color.TRANSPARENT);
        track.setStroke(javafx.scene.paint.Color.web("#ded5c1")); track.setStrokeWidth(24);
        drawing.getChildren().add(track);
        VBox legend = new VBox(10); legend.setMinWidth(0);
        double angle = 90;
        long highCondition = 0;
        for (Breakdown condition : data.conditions()) {
            double sweep = 360.0 * condition.count() / total;
            String color = condition.color() != null && condition.color().matches("#[0-9a-fA-F]{6}") ? condition.color() : "#354f89";
            if (sweep > 0) {
                Arc arc = new Arc(110,110,85,85,angle,-sweep);
                arc.setType(javafx.scene.shape.ArcType.OPEN);
                arc.setFill(javafx.scene.paint.Color.TRANSPARENT);
                arc.setStroke(javafx.scene.paint.Color.web(color)); arc.setStrokeWidth(24);
                drawing.getChildren().add(arc);
            }
            angle -= sweep;
            if (condition.name().equalsIgnoreCase("Mint") || condition.name().equalsIgnoreCase("Near Mint")) highCondition += condition.count();
            Region swatch = new Region(); swatch.setMinSize(10,10); swatch.setMaxSize(10,10);
            swatch.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 2;");
            HBox item = fact(condition.name(), percent(condition.count(), total));
            item.getChildren().add(0,swatch); legend.getChildren().add(item);
        }
        Label value = new Label(percent(highCondition,total)); value.getStyleClass().add("stats-value");
        VBox middle = new VBox(2,value,muted("Near Mint or better")); middle.setAlignment(Pos.CENTER);
        donut.getChildren().addAll(drawing,middle);
        HBox layout = new HBox(12,donut,legend); layout.setAlignment(Pos.CENTER_LEFT); HBox.setHgrow(legend,Priority.ALWAYS);
        box.getChildren().add(layout);
        return box;
    }

    private VBox breakdownPanel(String title, List<Breakdown> rows) {
        return breakdownPanel(title, rows, null);
    }

    private VBox breakdownPanel(String title, List<Breakdown> rows, Function<Breakdown, Runnable> action) {
        VBox box = panel(); box.setMinWidth(0); box.getChildren().add(heading(title));
        long sum = rows.stream().mapToLong(Breakdown::count).sum();
        long max = rows.stream().mapToLong(Breakdown::count).max().orElse(0);
        for (Breakdown row : rows.stream().sorted(Comparator.comparingLong(Breakdown::count).reversed()).toList()) {
            ProgressBar p = bar(row.count(), max);
            if (row.color() != null && row.color().matches("#[0-9a-fA-F]{6}")) p.setStyle("-fx-accent: " + row.color() + ";");
            String counts = number(row.count()) + " · " + percent(row.count(), sum);
            HBox label = fact(row.name(), counts);
            Runnable openCards = action == null ? null : action.apply(row);
            if (openCards == null) {
                box.getChildren().addAll(label, p);
            } else {
                Button button = drilldownButton(new VBox(5, label, p),
                        "View " + row.name() + " cards, " + counts, openCards);
                button.getStyleClass().add("stats-type-row");
                button.setMaxWidth(Double.MAX_VALUE);
                box.getChildren().add(button);
            }
        }
        if (rows.isEmpty()) box.getChildren().add(muted("No data yet"));
        return box;
    }

    private static VBox panel() { VBox v = new VBox(10); v.getStyleClass().add("stats-panel"); v.setMaxWidth(Double.MAX_VALUE); return v; }
    private static Label heading(String text) { Label l = new Label(text); l.getStyleClass().add("stats-section-title"); return l; }
    private static Label muted(String text) { Label l = new Label(text); l.getStyleClass().add("stats-muted"); l.setWrapText(true); return l; }
    private static HBox fact(String name, String value) {
        Label left = muted(name); Label right = new Label(value); right.getStyleClass().add("stats-fact-value");
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(6, left, spacer, right); row.setAlignment(Pos.CENTER_LEFT); return row;
    }
    private static ProgressBar bar(long owned, long total) {
        ProgressBar p = new ProgressBar(total == 0 ? 0 : (double) owned / total);
        p.setMaxWidth(Double.MAX_VALUE); p.getStyleClass().add("stats-progress");
        if (total > 0 && owned == total) p.getStyleClass().add("stats-progress-complete");
        return p;
    }
    private static VBox progress(String name, long owned, long total, boolean showCounts) {
        VBox v = new VBox(5, fact(name, percent(owned, total)), bar(owned, total));
        if (showCounts) v.getChildren().add(muted(number(owned)+" / "+number(total)+" cards"));
        v.setMaxWidth(Double.MAX_VALUE); return v;
    }
}
