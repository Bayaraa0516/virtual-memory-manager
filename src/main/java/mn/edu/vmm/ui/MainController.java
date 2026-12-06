package mn.edu.vmm.ui;

import mn.edu.vmm.algorithm.*;
import mn.edu.vmm.core.AddressTranslator;
import mn.edu.vmm.core.BackingStore;
import mn.edu.vmm.core.TLB;
import mn.edu.vmm.core.VirtualMemorySimulator;
import mn.edu.vmm.model.Frame;
import mn.edu.vmm.model.SimulationResult;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;

import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;

import javafx.util.Duration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static mn.edu.vmm.ui.DashboardView.*;

public class MainController {

    public static final int MAX_FRAMES = 256;

    private static final Duration AUTO_PLAY_DELAY = Duration.millis(600);

    private final DashboardView view;
    private final AddressTranslator addressTranslator = new AddressTranslator();

    private VirtualMemorySimulator simulator;

    // Reference String-ийн логик хаягууд болон харгалзах Page дугаарууд
    private List<Integer> referenceAddresses = new ArrayList<>();
    private List<Integer> referencePages = new ArrayList<>();
    private int currentIndex;

    // Animation control
    private Animation currentAnimation;
    private boolean animationRunning = false;

    private boolean autoPlay = false;
    private final PauseTransition autoPlayTimer =
            new PauseTransition(AUTO_PLAY_DELAY);

    public MainController(DashboardView view) {
        this.view = view;
        initialize();
    }

    // =========================================
    // INITIALIZE
    // =========================================

    private void initialize() {

        view.getStartButton().setOnAction(event ->
                startSimulation()
        );

        view.getNextStepButton().setOnAction(event ->
                nextStep()
        );

        view.getAutoPlayButton().setOnAction(event ->
                toggleAutoPlay()
        );

        view.getResetButton().setOnAction(event ->
                resetSimulation()
        );

        autoPlayTimer.setOnFinished(event -> {
            if (autoPlay && simulator != null) {
                nextStep();
            }
        });
    }

    // =========================================
    // START SIMULATION
    // =========================================

    private void startSimulation() {

        if (animationRunning) {
            return;
        }

        int frameCount;

        try {
            frameCount = parseFrameCount(
                    view.getFrameCountField().getText()
            );

            boolean addressMode = "Logical Addresses".equals(
                    view.getInputModeBox().getValue()
            );

            referenceAddresses =
                    addressTranslator.parseReferenceString(
                            view.getReferenceStringField().getText(),
                            addressMode
                    );

        } catch (IllegalArgumentException exception) {

            showError(exception.getMessage());
            return;
        }

        referencePages = new ArrayList<>();

        for (int address : referenceAddresses) {
            referencePages.add(
                    addressTranslator.extractPageNumber(address)
            );
        }

        simulator = new VirtualMemorySimulator(
                frameCount,
                new BackingStore("BACKING_STORE.bin"),
                createAlgorithm(view.getAlgorithmBox().getValue())
        );

        simulator.setReferenceString(referencePages);

        currentIndex = 0;

        view.clearHistory();
        view.clearPageTableHighlight();
        view.updatePageTable(Collections.emptyMap());
        view.clearAddressTranslation();

        // Ажиллаж байх үед тохиргоог өөрчлөхгүй
        view.setConfigurationDisabled(true);

        view.getStartButton().setDisable(true);
        view.getNextStepButton().setDisable(false);
        view.getAutoPlayButton().setDisable(false);
        view.getResetButton().setDisable(false);

        view.getStatusLabel().setText(
                "Status: Simulation Started"
        );

        updateStatistics();
        refreshMemoryFrames(null);
        updateStatePanels();

        nextStep();
    }

    // Frame-ийн тоо 1-256. Page 256 тул түүнээс их frame утгагүй.
    private int parseFrameCount(String text) {

        int frameCount;

        try {
            frameCount = Integer.parseInt(text.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Number of Frames: '" + text.trim()
                            + "' is not a whole number."
            );
        }

        if (frameCount < 1 || frameCount > MAX_FRAMES) {
            throw new IllegalArgumentException(
                    "Number of Frames must be between 1 and "
                            + MAX_FRAMES + "."
            );
        }

        return frameCount;
    }

    // =========================================
    // NEXT STEP
    // =========================================

    private void nextStep() {

        if (animationRunning || simulator == null) {
            return;
        }

        if (currentIndex >= referenceAddresses.size()) {
            completeSimulation();
            return;
        }

        SimulationResult result;

        try {
            result = simulator.accessMemory(
                    referenceAddresses.get(currentIndex)
            );

        } catch (IOException exception) {

            stopAutoPlay();

            showError(
                    "Backing Store error: "
                            + exception.getMessage()
                            + "\nCheck that BACKING_STORE.bin is in the "
                            + "folder the program was started from."
            );
            return;
        }

        currentIndex++;

        updateStatistics();
        view.updateAddressTranslation(result);
        view.updatePageTable(simulator.getPageTable().getMappings());
        view.highlightPageTableRow(
                result.getPageNumber(),
                backgroundFor(result)
        );
        view.addHistoryRow(currentIndex, result);
        updateStatePanels();

        view.getStatusLabel().setText(
                "Status: Access "
                        + currentIndex
                        + " / "
                        + referenceAddresses.size()
        );

        animationRunning = true;
        view.getNextStepButton().setDisable(true);

        refreshMemoryFrames(result);
    }

    private void completeSimulation() {

        stopAutoPlay();

        view.getNextStepButton().setDisable(true);
        view.getAutoPlayButton().setDisable(true);

        view.getStatusLabel().setText(
                "Status: Simulation Completed"
        );
    }

    // =========================================
    // STATISTICS
    // =========================================

    private void updateStatistics() {

        view.getMemoryAccessLabel().setText(
                "Memory Accesses: " + simulator.getTotalReferences()
        );
        view.getPageFaultLabel().setText(
                "Page Faults: " + simulator.getPageFaultCount()
        );
        view.getPageHitLabel().setText(
                "Page Hits: " + simulator.getPageHitCount()
        );
        view.getTlbHitLabel().setText(
                "TLB Hits: " + simulator.getTlbHitCount()
        );
        view.getPageFaultRateLabel().setText(
                String.format("Page Fault Rate: %.2f%%",
                        simulator.getPageFaultRate() * 100)
        );
        view.getTlbHitRateLabel().setText(
                String.format("TLB Hit Rate: %.2f%%",
                        simulator.getTlbHitRate() * 100)
        );
    }

    // =========================================
    // ALGORITHM STATE + TLB CONTENT
    // =========================================

    private void updateStatePanels() {

        PageReplacementAlgorithm algorithm = simulator.getAlgorithm();
        String state;

        if (algorithm instanceof FIFOAlgorithm fifo) {

            state = "FIFO queue (oldest first): "
                    + joinOrDash(fifo.getInsertionOrder());

        } else if (algorithm instanceof LRUAlgorithm lru) {

            state = "LRU order (least recently used first): "
                    + joinOrDash(lru.getUsageOrder());

        } else {

            List<String> parts = new ArrayList<>();

            for (int page : simulator.getPageTable().getMappings().keySet()) {

                int nextUse = OptimalAlgorithm.findNextUse(
                        page,
                        referencePages,
                        currentIndex - 1
                );

                parts.add("Page " + page + " → "
                        + (nextUse == -1 ? "never" : "step " + (nextUse + 1)));
            }

            state = "OPT next use: "
                    + (parts.isEmpty() ? "-" : String.join(", ", parts));
        }

        view.getAlgorithmStateLabel().setText(state);

        TLB tlb = simulator.getTLB();
        List<String> entries = new ArrayList<>();

        for (Map.Entry<Integer, Integer> entry : tlb.getEntries().entrySet()) {
            entries.add(entry.getKey() + "→" + entry.getValue());
        }

        view.getTlbContentLabel().setText(
                "TLB (" + tlb.getSize() + "/" + tlb.getCapacity()
                        + ", page→frame, oldest first): "
                        + (entries.isEmpty() ? "-" : String.join(", ", entries))
        );
    }

    private String joinOrDash(List<Integer> values) {

        if (values.isEmpty()) {
            return "-";
        }

        List<String> parts = new ArrayList<>();
        for (int value : values) {
            parts.add(String.valueOf(value));
        }

        return String.join(", ", parts);
    }

    // =========================================
    // MEMORY VISUALIZATION
    // =========================================

    private String backgroundFor(SimulationResult result) {

        if (result.isPageReplacement()) {
            return COLOR_REPLACE_BG;
        }
        if (result.isPageFault()) {
            return COLOR_FAULT_BG;
        }
        if (result.isTlbHit()) {
            return COLOR_TLB_BG;
        }
        return COLOR_HIT_BG;
    }

    private void refreshMemoryFrames(SimulationResult result) {

        Pane memoryBox = view.getMemoryFramesBox();
        memoryBox.getChildren().clear();

        Label accessedLabel = null;

        for (Frame frame : simulator.getPhysicalMemory().getFrames()) {

            String content = frame.getPage() == null
                    ? "Empty"
                    : "Page " + frame.getPage().getPageNumber();

            Label frameLabel = new Label(
                    "Frame " + frame.getFrameNumber() + "  →  " + content
            );

            frameLabel.setPrefWidth(150);
            frameLabel.setPrefHeight(40);
            frameLabel.setStyle(
                    frameStyle(COLOR_DEFAULT_BG, COLOR_DEFAULT_BORDER)
            );

            if (result != null
                    && frame.getFrameNumber() == result.getFrameNumber()) {
                accessedLabel = frameLabel;
            }

            memoryBox.getChildren().add(frameLabel);
        }

        if (result == null) {
            return;
        }

        if (accessedLabel == null) {
            finishAnimation();
            return;
        }

        // Нэг алхамд зөвхөн нэг animation
        if (result.isPageReplacement()) {
            animatePageReplacement(accessedLabel, result);
        } else if (result.isPageFault()) {
            animatePulse(accessedLabel, COLOR_FAULT_BG, COLOR_FAULT_BORDER);
        } else if (result.isTlbHit()) {
            animatePulse(accessedLabel, COLOR_TLB_BG, COLOR_TLB_BORDER);
        } else {
            animatePulse(accessedLabel, COLOR_HIT_BG, COLOR_HIT_BORDER);
        }
    }

    // =========================================
    // PAGE REPLACEMENT TRANSITION
    // =========================================

    private void animatePageReplacement(Label frameLabel,
                                        SimulationResult result) {

        int victimPage = result.getVictimPageNumber();
        int newPage = result.getPageNumber();
        int frameNumber = result.getVictimFrameNumber();

        // Stage 1: Victim Page гарна
        frameLabel.setText(
                "Frame " + frameNumber
                        + "  →  Page " + victimPage + " (Removing...)"
        );
        frameLabel.setStyle(
                frameStyle(COLOR_EMPTY_BG, COLOR_REPLACE_BORDER)
        );

        TranslateTransition moveOut =
                new TranslateTransition(Duration.millis(400), frameLabel);
        moveOut.setFromX(0);
        moveOut.setToX(-200);

        FadeTransition fadeOut =
                new FadeTransition(Duration.millis(400), frameLabel);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);

        ParallelTransition exitAnimation =
                new ParallelTransition(moveOut, fadeOut);

        // Stage 2: Шинэ Page орно
        TranslateTransition moveIn =
                new TranslateTransition(Duration.millis(500), frameLabel);
        moveIn.setFromX(200);
        moveIn.setToX(0);

        FadeTransition fadeIn =
                new FadeTransition(Duration.millis(500), frameLabel);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);

        ParallelTransition enterAnimation =
                new ParallelTransition(moveIn, fadeIn);

        exitAnimation.setOnFinished(event -> {

            if (!animationRunning) {
                return;
            }

            frameLabel.setText(
                    "Frame " + frameNumber + "  →  Page " + newPage
            );
            frameLabel.setStyle(
                    frameStyle(COLOR_REPLACE_BG, COLOR_REPLACE_BORDER)
            );

            currentAnimation = enterAnimation;
            enterAnimation.play();
        });

        enterAnimation.setOnFinished(event -> {

            if (!animationRunning) {
                return;
            }

            frameLabel.setTranslateX(0);
            frameLabel.setOpacity(1.0);

            finishAnimation();
        });

        currentAnimation = exitAnimation;
        exitAnimation.play();
    }

    // =========================================
    // FAULT / HIT / TLB HIT
    // =========================================

    // Бүдгээс тод руу нэг удаа, бүрэн тодоор дуусна
    private void animatePulse(Label frameLabel,
                              String background,
                              String border) {

        frameLabel.setStyle(frameStyle(background, border));

        FadeTransition animation =
                new FadeTransition(Duration.millis(450), frameLabel);

        animation.setFromValue(0.3);
        animation.setToValue(1.0);

        animation.setOnFinished(event -> {
            if (animationRunning) {
                finishAnimation();
            }
        });

        currentAnimation = animation;
        animation.play();
    }

    // =========================================
    // FINISH ANIMATION
    // =========================================

    private void finishAnimation() {

        animationRunning = false;
        currentAnimation = null;

        if (simulator == null) {
            return;
        }

        if (currentIndex < referenceAddresses.size()) {

            view.getNextStepButton().setDisable(autoPlay);

            if (autoPlay) {
                autoPlayTimer.playFromStart();
            }

        } else {
            completeSimulation();
        }
    }

    private void stopCurrentAnimation() {

        animationRunning = false;

        if (currentAnimation != null) {
            currentAnimation.stop();
            currentAnimation = null;
        }
    }

    // =========================================
    // AUTO PLAY
    // =========================================

    private void toggleAutoPlay() {

        if (autoPlay) {
            stopAutoPlay();
            view.getNextStepButton().setDisable(animationRunning);
            return;
        }

        autoPlay = true;
        view.getAutoPlayButton().setText("Pause");
        view.getNextStepButton().setDisable(true);

        if (!animationRunning) {
            nextStep();
        }
    }

    private void stopAutoPlay() {
        autoPlay = false;
        autoPlayTimer.stop();
        view.getAutoPlayButton().setText("Auto Play");
    }

    // =========================================
    // RESET SIMULATION
    // =========================================

    private void resetSimulation() {

        stopAutoPlay();
        stopCurrentAnimation();

        simulator = null;
        referenceAddresses = new ArrayList<>();
        referencePages = new ArrayList<>();
        currentIndex = 0;

        view.getMemoryFramesBox().getChildren().clear();

        view.getStatusLabel().setText("Status: Waiting");
        view.getMemoryAccessLabel().setText("Memory Accesses: 0");
        view.getPageFaultLabel().setText("Page Faults: 0");
        view.getPageHitLabel().setText("Page Hits: 0");
        view.getTlbHitLabel().setText("TLB Hits: 0");
        view.getPageFaultRateLabel().setText("Page Fault Rate: 0.00%");
        view.getTlbHitRateLabel().setText("TLB Hit Rate: 0.00%");
        view.getAlgorithmStateLabel().setText("Algorithm State: -");
        view.getTlbContentLabel().setText("TLB: -");

        view.clearPageTableHighlight();
        view.updatePageTable(Collections.emptyMap());
        view.clearHistory();
        view.clearAddressTranslation();

        view.setConfigurationDisabled(false);

        view.getStartButton().setDisable(false);
        view.getNextStepButton().setDisable(true);
        view.getAutoPlayButton().setDisable(true);
        view.getResetButton().setDisable(true);
    }

    // =========================================
    // ALGORITHM FACTORY
    // =========================================

    private PageReplacementAlgorithm createAlgorithm(String algorithmName) {

        return switch (algorithmName) {
            case "FIFO" -> new FIFOAlgorithm();
            case "LRU" -> new LRUAlgorithm();
            case "OPT" -> new OptimalAlgorithm();
            default -> throw new IllegalArgumentException(
                    "Unknown page replacement algorithm."
            );
        };
    }

    // =========================================
    // ERROR MESSAGE
    // =========================================

    private void showError(String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle("Simulation Error");
        alert.setHeaderText("Invalid input or simulation error");
        alert.setContentText(message);

        // Animation/timer дотроос дуудагдсан ч ажиллахын тулд
        Platform.runLater(alert::showAndWait);
    }
}
