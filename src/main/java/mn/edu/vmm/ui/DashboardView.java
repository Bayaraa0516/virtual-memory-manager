package mn.edu.vmm.ui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import mn.edu.vmm.model.SimulationResult;

import java.util.Map;

public class DashboardView extends BorderPane {

    // =========================================
    // COLORS (Physical Memory, Page Table, legend бүгд ижил)
    // =========================================

    public static final String COLOR_DEFAULT_BG = "#f8fafc";
    public static final String COLOR_DEFAULT_BORDER = "#cbd5e1";

    public static final String COLOR_FAULT_BG = "#fed7aa";
    public static final String COLOR_FAULT_BORDER = "#f97316";

    public static final String COLOR_REPLACE_BG = "#fecaca";
    public static final String COLOR_REPLACE_BORDER = "#dc2626";

    public static final String COLOR_HIT_BG = "#bbf7d0";
    public static final String COLOR_HIT_BORDER = "#16a34a";

    public static final String COLOR_TLB_BG = "#93c5fd";
    public static final String COLOR_TLB_BORDER = "#1d4ed8";

    public static final String COLOR_EMPTY_BG = "#e5e7eb";
    public static final String COLOR_EMPTY_BORDER = "#9ca3af";

    private static final String PANEL_STYLE =
            "-fx-border-color: #cccccc;"
                    + "-fx-border-radius: 8;"
                    + "-fx-background-radius: 8;";

    private TextField frameCountField;
    private TextField referenceStringField;
    private ComboBox<String> algorithmBox;
    private ComboBox<String> inputModeBox;

    private Button startButton;
    private Button nextStepButton;
    private Button autoPlayButton;
    private Button resetButton;

    private Label statusLabel;
    private Label pageFaultLabel;
    private Label pageHitLabel;
    private Label tlbHitLabel;
    private Label memoryAccessLabel;
    private Label pageFaultRateLabel;
    private Label tlbHitRateLabel;

    private Label logicalAddressLabel;
    private Label pageNumberLabel;
    private Label offsetLabel;
    private Label frameNumberLabel;
    private Label physicalAddressLabel;
    private Label valueLabel;
    private Label pageFaultStatusLabel;
    private Label victimLabel;

    private FlowPane memoryFramesBox;
    private Label algorithmStateLabel;
    private Label tlbContentLabel;

    private TableView<String[]> pageTableView;
    private int highlightedPage = -1;
    private String highlightedRowStyle = "";

    private TableView<String[]> historyTable;

    public DashboardView() {

        setPadding(new Insets(15));

        createHeader();
        createLeftPanel();
        createMemoryPanel();
        createAddressTranslationPanel();
        createTablesPanel();
    }

    // =========================================
    // STYLE HELPERS
    // =========================================

    public static String frameStyle(String background, String border) {
        return "-fx-padding: 10;"
                + "-fx-background-color: " + background + ";"
                + "-fx-border-color: " + border + ";"
                + "-fx-border-width: 2;"
                + "-fx-border-radius: 5;"
                + "-fx-background-radius: 5;";
    }

    public static String rowStyle(String background) {
        return "-fx-background-color: " + background + ";";
    }

    // =========================================
    // HEADER
    // =========================================

    private void createHeader() {

        Label title = new Label("Virtual Memory Manager");

        title.setStyle(
                "-fx-font-size: 24px;"
                        + "-fx-font-weight: bold;"
        );

        Label subtitle = new Label(
                "Operating Systems - Virtual Memory Simulation"
        );

        VBox header = new VBox(5, title, subtitle);
        header.setPadding(new Insets(0, 0, 10, 0));

        setTop(header);
    }

    // =========================================
    // CONFIGURATION + STATISTICS
    // =========================================

    private void createLeftPanel() {

        frameCountField = new TextField("4");
        frameCountField.setPrefWidth(80);

        inputModeBox = new ComboBox<>();
        inputModeBox.getItems().addAll(
                "Page Numbers", "Logical Addresses"
        );
        inputModeBox.setValue("Page Numbers");

        referenceStringField = new TextField(
                "1, 2, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5"
        );
        referenceStringField.setPrefWidth(300);

        algorithmBox = new ComboBox<>();
        algorithmBox.getItems().addAll(
                "FIFO", "LRU", "OPT"
        );
        algorithmBox.setValue("FIFO");

        startButton = new Button("Start Simulation");
        nextStepButton = new Button("Next Step");
        autoPlayButton = new Button("Auto Play");
        resetButton = new Button("Reset");

        nextStepButton.setDisable(true);
        autoPlayButton.setDisable(true);
        resetButton.setDisable(true);

        Label hint = new Label(
                "Frames: 1-256. Page Numbers: 0-255.\n"
                        + "Logical Addresses: 0-65535 (or 0x hex)."
        );
        hint.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px;");

        VBox configuration = new VBox(
                10,
                boldLabel("Simulation Configuration"),
                new HBox(10, new Label("Number of Frames:"), frameCountField),
                new HBox(10, new Label("Algorithm:"), algorithmBox),
                new HBox(10, new Label("Input Mode:"), inputModeBox),
                new Label("Reference String:"),
                referenceStringField,
                hint,
                new HBox(8, startButton, nextStepButton),
                new HBox(8, autoPlayButton, resetButton)
        );

        configuration.setPadding(new Insets(15));
        configuration.setStyle(PANEL_STYLE);

        statusLabel = new Label("Status: Waiting");
        pageFaultLabel = new Label("Page Faults: 0");
        pageHitLabel = new Label("Page Hits: 0");
        tlbHitLabel = new Label("TLB Hits: 0");
        memoryAccessLabel = new Label("Memory Accesses: 0");
        pageFaultRateLabel = new Label("Page Fault Rate: 0.00%");
        tlbHitRateLabel = new Label("TLB Hit Rate: 0.00%");

        VBox statistics = new VBox(
                6,
                boldLabel("Simulation Statistics"),
                statusLabel,
                memoryAccessLabel,
                pageFaultLabel,
                pageHitLabel,
                tlbHitLabel,
                pageFaultRateLabel,
                tlbHitRateLabel
        );

        statistics.setPadding(new Insets(15));
        statistics.setStyle(PANEL_STYLE);

        VBox left = new VBox(10, configuration, statistics);
        left.setPrefWidth(340);
        left.setMinWidth(340);

        setLeft(left);
    }

    // =========================================
    // PHYSICAL MEMORY
    // =========================================

    private void createMemoryPanel() {

        memoryFramesBox = new FlowPane(10, 10);
        memoryFramesBox.setPadding(new Insets(5));
        memoryFramesBox.setPrefWrapLength(320);

        ScrollPane framesScroll = new ScrollPane(memoryFramesBox);
        framesScroll.setFitToWidth(true);
        framesScroll.setPrefViewportHeight(210);
        framesScroll.setMinViewportHeight(120);
        framesScroll.setStyle("-fx-background-color: transparent;");

        algorithmStateLabel = new Label("Algorithm State: -");
        algorithmStateLabel.setWrapText(true);

        tlbContentLabel = new Label("TLB: -");
        tlbContentLabel.setWrapText(true);

        VBox memoryPanel = new VBox(
                10,
                boldLabel("Physical Memory"),
                createLegend(),
                framesScroll,
                algorithmStateLabel,
                tlbContentLabel
        );

        memoryPanel.setPadding(new Insets(0, 15, 0, 15));

        setCenter(memoryPanel);
    }

    private FlowPane createLegend() {

        FlowPane legend = new FlowPane(12, 6);

        legend.getChildren().addAll(
                legendItem(COLOR_FAULT_BG, COLOR_FAULT_BORDER,
                        "Page Fault (free frame)"),
                legendItem(COLOR_REPLACE_BG, COLOR_REPLACE_BORDER,
                        "Page Replacement"),
                legendItem(COLOR_HIT_BG, COLOR_HIT_BORDER,
                        "Page Hit (TLB miss)"),
                legendItem(COLOR_TLB_BG, COLOR_TLB_BORDER,
                        "TLB Hit"),
                legendItem(COLOR_DEFAULT_BG, COLOR_DEFAULT_BORDER,
                        "Loaded / not accessed")
        );

        return legend;
    }

    private HBox legendItem(String background,
                            String border,
                            String text) {

        Region box = new Region();
        box.setPrefSize(14, 14);
        box.setMinSize(14, 14);
        box.setStyle(
                "-fx-background-color: " + background + ";"
                        + "-fx-border-color: " + border + ";"
                        + "-fx-border-width: 2;"
        );

        Label label = new Label(text);
        label.setStyle("-fx-font-size: 11px;");

        HBox item = new HBox(5, box, label);
        item.setAlignment(Pos.CENTER_LEFT);

        return item;
    }

    // =========================================
    // ADDRESS TRANSLATION
    // =========================================

    private void createAddressTranslationPanel() {

        logicalAddressLabel = new Label();
        pageNumberLabel = new Label();
        offsetLabel = new Label();
        frameNumberLabel = new Label();
        physicalAddressLabel = new Label();
        valueLabel = new Label();
        pageFaultStatusLabel = new Label();
        victimLabel = new Label();

        clearAddressTranslation();

        VBox translationPanel = new VBox(
                8,
                boldLabel("Address Translation"),
                logicalAddressLabel,
                pageNumberLabel,
                offsetLabel,
                frameNumberLabel,
                physicalAddressLabel,
                valueLabel,
                pageFaultStatusLabel,
                victimLabel
        );

        translationPanel.setPadding(new Insets(15));
        translationPanel.setStyle(PANEL_STYLE);
        translationPanel.setPrefWidth(230);
        translationPanel.setMinWidth(230);

        setRight(translationPanel);
    }

    // =========================================
    // PAGE TABLE + SIMULATION HISTORY
    // =========================================

    private void createTablesPanel() {

        createPageTable();
        createHistoryTable();

        VBox pageTablePanel = new VBox(
                8,
                boldLabel("Page Table"),
                pageTableView
        );
        pageTablePanel.setPrefWidth(260);
        pageTablePanel.setMinWidth(220);

        VBox historyPanel = new VBox(
                8,
                boldLabel("Simulation History"),
                historyTable
        );
        HBox.setHgrow(historyPanel, Priority.ALWAYS);

        HBox tables = new HBox(15, pageTablePanel, historyPanel);
        tables.setPadding(new Insets(15, 0, 0, 0));

        setBottom(tables);
    }

    private void createPageTable() {

        pageTableView = new TableView<>();

        pageTableView.getColumns().add(
                column("Page Number", 0)
        );
        pageTableView.getColumns().add(
                column("Frame Number", 1)
        );

        // Одоо хандсан Page-ийн мөрийг тодруулна
        pageTableView.setRowFactory(tableView -> new TableRow<>() {

            @Override
            protected void updateItem(String[] item, boolean empty) {

                super.updateItem(item, empty);

                if (empty || item == null) {
                    setStyle("");
                    return;
                }

                if (Integer.parseInt(item[0]) == highlightedPage) {
                    setStyle(highlightedRowStyle);
                } else {
                    setStyle("");
                }
            }
        });

        pageTableView.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );
        pageTableView.setPrefHeight(190);
        pageTableView.setPlaceholder(new Label("Empty"));
    }

    private void createHistoryTable() {

        historyTable = new TableView<>();

        String[] headers = {
                "Step",
                "Logical Address",
                "Page",
                "Offset",
                "Frame",
                "Physical Address",
                "Value",
                "Page Fault",
                "Page Hit",
                "TLB Hit",
                "Victim Page"
        };

        for (int i = 0; i < headers.length; i++) {
            historyTable.getColumns().add(column(headers[i], i));
        }

        historyTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );
        historyTable.setPrefHeight(190);
        historyTable.setPlaceholder(new Label("No accesses yet"));
    }

    private TableColumn<String[], String> column(String title,
                                                 int index) {

        TableColumn<String[], String> column =
                new TableColumn<>(title);

        column.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue()[index])
        );
        column.setSortable(false);

        return column;
    }

    private Label boldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold;");
        return label;
    }

    // =========================================
    // UPDATE ADDRESS TRANSLATION
    // =========================================

    public void updateAddressTranslation(SimulationResult result) {

        logicalAddressLabel.setText(
                "Logical Address: " + result.getLogicalAddress()
        );
        pageNumberLabel.setText(
                "Page Number: " + result.getPageNumber()
        );
        offsetLabel.setText(
                "Offset: " + result.getOffset()
        );
        frameNumberLabel.setText(
                "Frame Number: " + result.getFrameNumber()
        );
        physicalAddressLabel.setText(
                "Physical Address: " + result.getPhysicalAddress()
        );
        valueLabel.setText(
                "Value (byte): " + result.getValue()
        );
        pageFaultStatusLabel.setText(
                "Page Fault: " + (result.isPageFault() ? "Yes" : "No")
                        + (result.isTlbHit() ? "  (TLB hit)" : "")
        );
        victimLabel.setText(
                "Victim: " + (result.isPageReplacement()
                        ? "Page " + result.getVictimPageNumber()
                        + " (Frame " + result.getVictimFrameNumber() + ")"
                        : "-")
        );
    }

    public void clearAddressTranslation() {

        logicalAddressLabel.setText("Logical Address: -");
        pageNumberLabel.setText("Page Number: -");
        offsetLabel.setText("Offset: -");
        frameNumberLabel.setText("Frame Number: -");
        physicalAddressLabel.setText("Physical Address: -");
        valueLabel.setText("Value (byte): -");
        pageFaultStatusLabel.setText("Page Fault: -");
        victimLabel.setText("Victim: -");
    }

    // =========================================
    // UPDATE PAGE TABLE
    // =========================================

    public void updatePageTable(Map<Integer, Integer> mappings) {

        pageTableView.setItems(
                FXCollections.observableArrayList()
        );

        for (var entry : mappings.entrySet()) {

            pageTableView.getItems().add(
                    new String[]{
                            String.valueOf(entry.getKey()),
                            String.valueOf(entry.getValue())
                    }
            );
        }
    }

    public void highlightPageTableRow(int pageNumber,
                                      String background) {

        highlightedPage = pageNumber;
        highlightedRowStyle = rowStyle(background);

        pageTableView.refresh();

        for (int i = 0; i < pageTableView.getItems().size(); i++) {

            if (Integer.parseInt(pageTableView.getItems().get(i)[0])
                    == pageNumber) {

                pageTableView.scrollTo(i);
                break;
            }
        }
    }

    public void clearPageTableHighlight() {
        highlightedPage = -1;
        highlightedRowStyle = "";
        pageTableView.refresh();
    }

    // =========================================
    // SIMULATION HISTORY
    // =========================================

    public void addHistoryRow(int step, SimulationResult result) {

        historyTable.getItems().add(
                new String[]{
                        String.valueOf(step),
                        String.valueOf(result.getLogicalAddress()),
                        String.valueOf(result.getPageNumber()),
                        String.valueOf(result.getOffset()),
                        String.valueOf(result.getFrameNumber()),
                        String.valueOf(result.getPhysicalAddress()),
                        String.valueOf(result.getValue()),
                        result.isPageFault() ? "Yes" : "No",
                        result.isPageHit() ? "Yes" : "No",
                        result.isTlbHit() ? "Yes" : "No",
                        result.isPageReplacement()
                                ? String.valueOf(result.getVictimPageNumber())
                                : "-"
                }
        );

        historyTable.scrollTo(historyTable.getItems().size() - 1);
    }

    public void clearHistory() {
        historyTable.getItems().clear();
    }

    // =========================================
    // CONFIGURATION LOCK
    // =========================================

    public void setConfigurationDisabled(boolean disabled) {
        frameCountField.setDisable(disabled);
        algorithmBox.setDisable(disabled);
        inputModeBox.setDisable(disabled);
        referenceStringField.setDisable(disabled);
    }

    // =========================================
    // GETTERS
    // =========================================

    public TextField getFrameCountField() {
        return frameCountField;
    }

    public TextField getReferenceStringField() {
        return referenceStringField;
    }

    public ComboBox<String> getAlgorithmBox() {
        return algorithmBox;
    }

    public ComboBox<String> getInputModeBox() {
        return inputModeBox;
    }

    public Button getStartButton() {
        return startButton;
    }

    public Button getNextStepButton() {
        return nextStepButton;
    }

    public Button getAutoPlayButton() {
        return autoPlayButton;
    }

    public Button getResetButton() {
        return resetButton;
    }

    public Label getStatusLabel() {
        return statusLabel;
    }

    public Label getPageFaultLabel() {
        return pageFaultLabel;
    }

    public Label getPageHitLabel() {
        return pageHitLabel;
    }

    public Label getTlbHitLabel() {
        return tlbHitLabel;
    }

    public Label getMemoryAccessLabel() {
        return memoryAccessLabel;
    }

    public Label getPageFaultRateLabel() {
        return pageFaultRateLabel;
    }

    public Label getTlbHitRateLabel() {
        return tlbHitRateLabel;
    }

    public Label getAlgorithmStateLabel() {
        return algorithmStateLabel;
    }

    public Label getTlbContentLabel() {
        return tlbContentLabel;
    }

    public Pane getMemoryFramesBox() {
        return memoryFramesBox;
    }
}
