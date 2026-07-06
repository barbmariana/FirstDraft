package org.example.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.function.Consumer;

/** Sidebar panel showing all scene headings; click to navigate. */
public class SceneNavigatorPanel extends BorderPane {

    public record SceneItem(int paragraphIndex, int sceneNumber, String text) {
        @Override
        public String toString() {
            String label = text.isBlank() ? "(Untitled Scene)" : text;
            return sceneNumber + ".  " + label;
        }
    }

    private final ListView<SceneItem> listView = new ListView<>();
    private final Consumer<Integer> onNavigate;
    private final Runnable onAddScene;
    private final Consumer<Integer> onDeleteScene;

    public SceneNavigatorPanel(Consumer<Integer> onNavigate,
                               Runnable onAddScene,
                               Consumer<Integer> onDeleteScene) {
        this.onNavigate    = onNavigate;
        this.onAddScene    = onAddScene;
        this.onDeleteScene = onDeleteScene;
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        buildUI();
    }

    private void buildUI() {
        Label title = new Label("Scenes");
        title.getStyleClass().add("panel-title-label");
        title.setPadding(new Insets(6, 8, 4, 8));

        listView.setPlaceholder(new Label("No scenes yet"));
        listView.getStyleClass().add("panel-list-view");
        listView.setOnMouseClicked(e -> {
            SceneItem sel = listView.getSelectionModel().getSelectedItem();
            if (sel != null && e.getClickCount() >= 1) {
                onNavigate.accept(sel.paragraphIndex());
            }
        });

        Button addBtn = new Button("+ Scene");
        Button delBtn = new Button("Delete");
        addBtn.setMaxWidth(Double.MAX_VALUE);
        delBtn.setMaxWidth(Double.MAX_VALUE);
        addBtn.getStyleClass().add("panel-button");
        delBtn.getStyleClass().add("panel-button");
        addBtn.setOnAction(e -> onAddScene.run());
        delBtn.setOnAction(e -> {
            SceneItem sel = listView.getSelectionModel().getSelectedItem();
            if (sel != null) onDeleteScene.accept(sel.paragraphIndex());
        });

        HBox buttons = new HBox(4, addBtn, delBtn);
        buttons.setPadding(new Insets(4));
        HBox.setHgrow(addBtn, Priority.ALWAYS);
        HBox.setHgrow(delBtn, Priority.ALWAYS);

        setTop(title);
        setCenter(listView);
        setBottom(buttons);
    }

    public void refresh(List<SceneItem> scenes) {
        listView.getItems().setAll(scenes);
    }

    /** Highlight the scene that contains the given paragraph index. */
    public void selectForParagraph(int paragraphIndex) {
        int best = -1;
        for (int i = 0; i < listView.getItems().size(); i++) {
            if (listView.getItems().get(i).paragraphIndex() <= paragraphIndex) best = i;
        }
        if (best >= 0) {
            listView.getSelectionModel().select(best);
            listView.scrollTo(best);
        } else {
            listView.getSelectionModel().clearSelection();
        }
    }
}
