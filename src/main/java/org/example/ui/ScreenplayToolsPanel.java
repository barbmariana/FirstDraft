package org.example.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.example.model.ScreenplayProject;

import java.util.List;
import java.util.function.Consumer;

/** Sidebar panel for Time of Day and Transitions in screenplay mode. */
public class ScreenplayToolsPanel extends VBox {

    private static final List<String> DEFAULT_TRANSITIONS = List.of(
            "FADE IN:", "FADE OUT.", "CUT TO:", "DISSOLVE TO:",
            "SMASH CUT TO:", "MATCH CUT TO:", "WIPE TO:", "IRIS IN:", "IRIS OUT.");

    private static final List<String> DEFAULT_TIMES = List.of(
            "DAY", "NIGHT", "DAWN", "DUSK",
            "CONTINUOUS", "LATER", "MOMENTS LATER", "SAME TIME");

    private final ScreenplayProject project;
    private final Consumer<String> onInsertTime;
    private final Consumer<String> onInsertTransition;
    private final FlowPane timePane = new FlowPane();
    private final FlowPane transitionPane = new FlowPane();

    public ScreenplayToolsPanel(ScreenplayProject project,
                                Consumer<String> onInsertTime,
                                Consumer<String> onInsertTransition) {
        this.project            = project;
        this.onInsertTime       = onInsertTime;
        this.onInsertTransition = onInsertTransition;
        getStyleClass().add("screenplay-tools-panel");

        setSpacing(8);
        setPadding(new Insets(10, 0, 10, 0));
        setFillWidth(true);

        setMinWidth(230);
        setPrefWidth(260);
        setMaxWidth(260);

        setMinHeight(0);
        setPrefHeight(Region.USE_COMPUTED_SIZE);
        setMaxHeight(Double.MAX_VALUE);

        VBox.setVgrow(this, Priority.ALWAYS);

        buildUI();
    }

    private void buildUI() {
        // --- Time of Day ---
        Label timeTitle = new Label("Time of Day");
        timeTitle.getStyleClass().add("panel-title-label");
        timeTitle.setPadding(new Insets(6, 8, 2, 8));

        timePane.setHgap(4);
        timePane.setVgap(4);
        timePane.setPadding(new Insets(2, 6, 6, 6));
        refreshTimes();

        Button addTimeBtn = new Button("+ Custom");
        addTimeBtn.getStyleClass().add("panel-button");
        addTimeBtn.setPadding(new Insets(4, 8, 4, 8));
        addTimeBtn.setOnAction(e -> addCustomTime());

        HBox timeAddRow = new HBox(addTimeBtn);
        timeAddRow.setPadding(new Insets(0, 6, 4, 6));

        // --- Transitions ---
        Label transTitle = new Label("Transitions");
        transTitle.getStyleClass().add("panel-title-label");
        transTitle.setPadding(new Insets(6, 8, 2, 8));

        transitionPane.setHgap(4);
        transitionPane.setVgap(4);
        transitionPane.setPadding(new Insets(2, 6, 6, 6));
        refreshTransitions();

        Button addTransBtn = new Button("+ Custom");
        addTransBtn.getStyleClass().add("panel-button");
        addTransBtn.setPadding(new Insets(4, 8, 4, 8));
        addTransBtn.setOnAction(e -> addCustomTransition());

        HBox transAddRow = new HBox(addTransBtn);
        transAddRow.setPadding(new Insets(0, 6, 4, 6));

        getChildren().addAll(
                timeTitle, timePane, timeAddRow,
                new Separator(),
                transTitle, transitionPane, transAddRow);
    }

    private void refreshTimes() {
        timePane.getChildren().clear();
        for (String t : DEFAULT_TIMES) {
            Button btn = chipButton(t, () -> onInsertTime.accept(t));
            btn.getStyleClass().add("time-chip");
            timePane.getChildren().add(btn);
        }
        for (String t : project.getCustomTimesOfDay()) {
            Button btn = chipButton(t, () -> onInsertTime.accept(t));
            btn.getStyleClass().addAll("time-chip", "custom-chip");
            timePane.getChildren().add(btn);
        }
    }

    private void refreshTransitions() {
        transitionPane.getChildren().clear();
        for (String t : DEFAULT_TRANSITIONS) {
            Button btn = chipButton(t, () -> onInsertTransition.accept(t));
            btn.getStyleClass().add("transition-chip");
            transitionPane.getChildren().add(btn);
        }
        for (String t : project.getCustomTransitions()) {
            Button btn = chipButton(t, () -> onInsertTransition.accept(t));
            btn.getStyleClass().addAll("transition-chip", "custom-chip");
            transitionPane.getChildren().add(btn);
        }
    }

    private void addCustomTime() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Custom Time of Day");
        dialog.setHeaderText("Add a custom time of day:");
        dialog.setContentText("e.g. MORNING");
        dialog.showAndWait().ifPresent(text -> {
            if (!text.isBlank()) {
                String t = text.trim().toUpperCase();
                project.getCustomTimesOfDay().add(t);
                Button btn = chipButton(t, () -> onInsertTime.accept(t));
                btn.getStyleClass().addAll("time-chip", "custom-chip");
                timePane.getChildren().add(btn);
            }
        });
    }

    private void addCustomTransition() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Custom Transition");
        dialog.setHeaderText("Add a custom transition:");
        dialog.setContentText("e.g. JUMP CUT TO:");
        dialog.showAndWait().ifPresent(text -> {
            if (!text.isBlank()) {
                String t = text.trim().toUpperCase();
                project.getCustomTransitions().add(t);
                Button btn = chipButton(t, () -> onInsertTransition.accept(t));
                btn.getStyleClass().addAll("transition-chip", "custom-chip");
                transitionPane.getChildren().add(btn);
            }
        });
    }

    private Button chipButton(String label, Runnable action) {
        Button btn = new Button(label);
        btn.setOnAction(e -> action.run());
        btn.getStyleClass().add("chip-button");
        return btn;
    }
}
