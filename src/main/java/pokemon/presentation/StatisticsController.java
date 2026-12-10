package pokemon.presentation;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Arc;
import pokemon.domain.card.CardCatalogue;
import pokemon.domain.collection.CollectionCardDetails;
import pokemon.domain.statistics.StatisticsData;
import pokemon.domain.statistics.StatisticsDemoData;
import pokemon.domain.statistics.StatisticsData.*;
import pokemon.persistence.UserFileReader;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Consumer;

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

    private StatisticsData data = StatisticsData.empty();
    private CardCatalogue catalogue;
    private List<CollectionCardDetails> collection = List.of();
    private Consumer<ExpansionProgress> expansionAction;
    private static final String ALL_SERIES = "All series";
    private static final String COMPLETION = "Highest completion";
    private static final String MISSING = "Fewest missing";
    private static final String OWNED = "Most owned";
    private static final String NAME = "Alphabetical";

    @FXML private void initialize() {
        keepSelection(navigationGroup, this::showSelectedView);
        keepSelection(periodGroup, this::updateGrowthChart);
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
        this.data = Objects.requireNonNull(data);
        String previousSeries = seriesFilter.getValue();
        seriesFilter.getItems().setAll(ALL_SERIES);
        seriesFilter.getItems().addAll(data.expansions().stream().map(ExpansionProgress::series).distinct().sorted().toList());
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
    }

    @FXML private void importCollection() {
        if (catalogue == null) {
            showCollectionStatus("The card catalogue is not loaded.");
            return;
        }
        collection = UserFileReader.importFromCSV(catalogue);
        showCollectionStatus(collection.isEmpty()
                ? "No cards found in data/collection.csv."
                : "Imported " + collection.size() + " cards from data/collection.csv.");
    }

    @FXML private void exportCollection() {
        if (collection.isEmpty()) {
            showCollectionStatus("Load a collection before exporting.");
            return;
        }
        showCollectionStatus(UserFileReader.exportToCSV(collection)
                ? "Exported " + collection.size() + " cards to data/collection.csv."
                : "Could not export the collection to data/collection.csv.");
    }

    private void showCollectionStatus(String message) {
        collectionStatus.setText(message);
        show(collectionStatus, true);
    }

    public void setExpansionAction(Consumer<ExpansionProgress> action) {
        expansionAction = action;
        renderExpansionTiles();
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
    private long started() { return data.expansions().stream().filter(e -> e.owned() > 0).count(); }
    private long completed() { return data.expansions().stream().filter(ExpansionProgress::complete).count(); }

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
        data.expansions().stream().filter(e -> e.owned() > 0 && !e.complete())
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
        for (ExpansionProgress e : data.expansions()) {
            long[] t = totals.computeIfAbsent(e.series(), key -> new long[2]);
            t[0] += e.owned(); t[1] += e.total();
        }
        seriesProgress.getChildren().clear();
        totals.forEach((name, t) -> seriesProgress.getChildren().add(progress(name, t[0], t[1], true)));
        if (totals.isEmpty()) seriesProgress.getChildren().add(muted("No expansions loaded"));
    }

    private void renderExpansionTiles() {
        if (expansionTiles == null) return;
        String series = seriesFilter.getValue();
        String sort = sortFilter.getValue();
        Comparator<ExpansionProgress> comparator = switch (sort == null ? COMPLETION : sort) {
            case MISSING -> Comparator.comparingLong(ExpansionProgress::missing);
            case OWNED -> Comparator.comparingLong(ExpansionProgress::owned).reversed();
            case NAME -> Comparator.comparing(ExpansionProgress::name, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparingDouble(ExpansionProgress::completion).reversed();
        };
        var visible = data.expansions().stream().filter(e -> series == null || ALL_SERIES.equals(series) || e.series().equals(series))
                .sorted(comparator.thenComparing(ExpansionProgress::name)).toList();
        expansionCount.setText(visible.size() + " expansions");
        expansionTiles.getChildren().clear();
        for (ExpansionProgress e : visible) expansionTiles.getChildren().add(expansionTile(e));
        resizeExpansionTiles();
    }

    private VBox expansionTile(ExpansionProgress e) {
        VBox tile = panel(); tile.getStyleClass().add("stats-expansion-tile");
        tile.setSpacing(9);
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
        tile.getChildren().addAll(top, bar(e.owned(), e.total()),
                fact(number(e.owned()) + " / " + number(e.total()) + " cards", e.complete() ? "Complete" : number(e.missing()) + " missing"));
        if (expansionAction != null) {
            Button open = new Button("View cards");
            open.setOnAction(event -> expansionAction.accept(e));
            tile.getChildren().add(open);
        }
        return tile;
    }

    private void resizeExpansionTiles() {
        double width = expansionScroll.getViewportBounds().getWidth();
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
                total.getData().add(new XYChart.Data<>(label, entry.getValue().total()));
                unique.getData().add(new XYChart.Data<>(label, entry.getValue().unique()));
            }
            cursor = end.plusDays(1);
        }
        growthXAxis.setTickLabelRotation(total.getData().size() > 12 ? -65 : -30);
        growthChart.setCreateSymbols(total.getData().size() <= 1);
        if (range.equals("Month")) {
            // Both series share the axis, so include the lower opening count and any later dips.
            long lower = unique.getData().stream()
                    .mapToLong(point -> point.getYValue().longValue()).min().orElseThrow();
            long upper = total.getData().stream()
                    .mapToLong(point -> point.getYValue().longValue()).max().orElseThrow();
            long span = upper - lower;
            double tick = Math.max(1, Math.ceil(span / 5.0));
            yAxis.setAutoRanging(false);
            yAxis.setForceZeroInRange(false);
            yAxis.setLowerBound(lower);
            yAxis.setUpperBound(lower + tick * Math.max(1, Math.ceil(span / tick)));
            yAxis.setTickUnit(tick);
        }
        growthChart.getData().addAll(total, unique);
        Snapshot last = history.lastEntry().getValue();
        var before = history.lowerEntry(start);
        var firstInRange = history.ceilingEntry(start);
        Snapshot baseline = before != null ? before.getValue() : firstInRange != null ? firstInRange.getValue() : last;
        long change = last.total() - baseline.total();
        growthValue.setText((change > 0 ? "+" : "") + number(change));
        growthCaption.setText(before != null ? "Net cards added in selected period" : "Net change since first recorded snapshot");
    }

    private void renderOther(String tab) {
        otherContent.getChildren().clear();
        switch (tab) {
            case "Types" -> otherContent.getChildren().add(breakdownPanel("Cards collected by Pokémon type", data.types()));
            case "Conditions" -> {
                HBox row = new HBox(12, conditionPanel(), breakdownPanel("Card variants", data.variants()));
                for (Node n : row.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);
                otherContent.getChildren().add(row);
            }
            case "Rarity & duplicates" -> {
                VBox rarity = breakdownPanel("Rarity breakdown", data.rarities());
                VBox duplicates = panel(); duplicates.getChildren().add(heading("Most owned cards"));
                data.mostOwned().stream().filter(c -> c.quantity() > 1).sorted(Comparator.comparingLong(OwnedCard::quantity).reversed())
                        .limit(15).forEach(c -> duplicates.getChildren().add(fact(c.name()+" · "+c.details(), number(c.quantity()-1)+" extra")));
                if (duplicates.getChildren().size() == 1) duplicates.getChildren().add(muted("No duplicate records"));
                HBox row = new HBox(12, rarity, duplicates); HBox.setHgrow(rarity, Priority.ALWAYS); HBox.setHgrow(duplicates, Priority.ALWAYS);
                otherContent.getChildren().add(row);
            }
            case "History" -> otherContent.getChildren().add(historyPanel());
            default -> { }
        }
    }

    private VBox historyPanel() {
        VBox panel = panel(); panel.getChildren().add(heading("Monthly net collection changes"));
        var history = snapshots();
        if (history.size() < 2) { panel.getChildren().add(muted("At least two recorded snapshots are needed.")); return panel; }
        CategoryAxis x = new CategoryAxis(); NumberAxis y = new NumberAxis();
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setAnimated(false); chart.setLegendVisible(false); chart.setPrefHeight(420);
        chart.getStyleClass().add("stats-history-chart");
        var values = new XYChart.Series<String, Number>();
        LocalDate now = LocalDate.now();
        LocalDate start = now.withDayOfMonth(1).minusMonths(11);
        for (int i = 0; i < 12; i++) {
            LocalDate month = start.plusMonths(i);
            var previous = history.lowerEntry(month);
            var current = history.lowerEntry(month.plusMonths(1));
            if (previous != null && current != null) values.getData().add(new XYChart.Data<>(month.format(DateTimeFormatter.ofPattern("MMM uu", Locale.UK)), current.getValue().total()-previous.getValue().total()));
        }
        chart.getData().add(values);
        panel.getChildren().addAll(chart, muted("Months without a recorded starting balance are omitted. Negative values represent net removals."));
        return panel;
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
        VBox box = panel(); box.setMinWidth(0); box.getChildren().add(heading(title));
        long sum = rows.stream().mapToLong(Breakdown::count).sum();
        long max = rows.stream().mapToLong(Breakdown::count).max().orElse(0);
        for (Breakdown row : rows.stream().sorted(Comparator.comparingLong(Breakdown::count).reversed()).toList()) {
            ProgressBar p = bar(row.count(), max);
            if (row.color() != null && row.color().matches("#[0-9a-fA-F]{6}")) p.setStyle("-fx-accent: " + row.color() + ";");
            box.getChildren().addAll(fact(row.name(), number(row.count()) + " · " + percent(row.count(), sum)), p);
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
