package org.example.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.example.model.LocationEntry;

import java.util.List;
import java.util.function.Consumer;

/** Sidebar panel for managing and inserting scene locations. */
public class LocationPanel extends BorderPane {

    private final List<LocationEntry> locations;
    private final Consumer<LocationEntry> onInsert;
    private final ListView<LocationEntry> listView = new ListView<>();

    public LocationPanel(List<LocationEntry> locations, Consumer<LocationEntry> onInsert) {
        this.locations = locations;
        this.onInsert  = onInsert;
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        buildUI();
    }

    private void buildUI() {
        Label title = new Label("Locations");
        title.getStyleClass().add("panel-title-label");
        title.setPadding(new Insets(6, 8, 4, 8));

        listView.getItems().addAll(locations);
        listView.setPlaceholder(new Label("No locations yet"));
        listView.getStyleClass().add("panel-list-view");
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(LocationEntry item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
        listView.setOnMouseClicked(e -> {
            LocationEntry selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null && e.getClickCount() == 1) {
                onInsert.accept(selected);
            }
        });

        Button addBtn    = new Button("+ Add");
        Button removeBtn = new Button("Remove");
        addBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        addBtn.getStyleClass().add("panel-button");
        removeBtn.getStyleClass().add("panel-button");

        addBtn.setOnAction(e -> showAddDialog());
        removeBtn.setOnAction(e -> removeSelected());

        HBox buttons = new HBox(4, addBtn, removeBtn);
        buttons.setPadding(new Insets(4));
        HBox.setHgrow(addBtn,    Priority.ALWAYS);
        HBox.setHgrow(removeBtn, Priority.ALWAYS);

        setTop(title);
        setCenter(listView);
        setBottom(buttons);
    }

    private void showAddDialog() {
        Dialog<LocationEntry> dialog = new Dialog<>();
        dialog.setTitle("Add Location");
        dialog.setHeaderText("Location Details");

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(12));

        TextField nameField  = new TextField();
        ChoiceBox<String> typeBox = new ChoiceBox<>();
        typeBox.getItems().addAll(LocationEntry.INT, LocationEntry.EXT, LocationEntry.INT_EXT);
        typeBox.setValue(LocationEntry.INT);
        TextArea descArea = new TextArea();
        descArea.setPrefRowCount(2);
        descArea.setWrapText(true);

        grid.addRow(0, new Label("Name *"), nameField);
        grid.addRow(1, new Label("Type"),   typeBox);
        grid.addRow(2, new Label("Notes"),  descArea);
        GridPane.setHgrow(nameField, Priority.ALWAYS);
        GridPane.setHgrow(typeBox,   Priority.ALWAYS);
        GridPane.setHgrow(descArea,  Priority.ALWAYS);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setDisable(true);
        nameField.textProperty().addListener((obs, o, n) -> okBtn.setDisable(n.isBlank()));

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !nameField.getText().isBlank()) {
                return new LocationEntry(nameField.getText().trim().toUpperCase(),
                        typeBox.getValue());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(entry -> {
            locations.add(entry);
            listView.getItems().add(entry);
        });
    }

    private void removeSelected() {
        LocationEntry selected = listView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Remove \"" + selected.getName() + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().filter(bt -> bt == ButtonType.YES).ifPresent(bt -> {
            locations.remove(selected);
            listView.getItems().remove(selected);
        });
    }

    public void refresh() {
        listView.getItems().setAll(locations);
    }
}
