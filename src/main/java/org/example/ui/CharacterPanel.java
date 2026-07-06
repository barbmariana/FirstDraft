package org.example.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.example.model.CharacterEntry;

import java.util.List;
import java.util.function.Consumer;

/** Sidebar panel for managing and inserting character names. */
public class CharacterPanel extends BorderPane {

    private final List<CharacterEntry> characters;
    private final Consumer<String> onInsert;
    private final ListView<CharacterEntry> listView = new ListView<>();

    public CharacterPanel(List<CharacterEntry> characters, Consumer<String> onInsert) {
        this.characters = characters;
        this.onInsert = onInsert;
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        buildUI();
    }

    private void buildUI() {
        Label title = new Label("Characters");
        title.getStyleClass().add("panel-title-label");
        title.setPadding(new Insets(6, 8, 4, 8));

        listView.getItems().addAll(characters);
        listView.setPlaceholder(new Label("No characters yet"));
        listView.getStyleClass().add("panel-list-view");
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(CharacterEntry item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getName());
            }
        });
        // Single click inserts the character name
        listView.setOnMouseClicked(e -> {
            CharacterEntry selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null && e.getClickCount() == 1) {
                onInsert.accept(selected.getName().toUpperCase());
            }
        });

        // Add / Remove / Info buttons
        Button addBtn    = new Button("+ Add");
        Button removeBtn = new Button("Remove");
        Button infoBtn   = new Button("Info");
        addBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        infoBtn.setMaxWidth(Double.MAX_VALUE);
        addBtn.getStyleClass().add("panel-button");
        removeBtn.getStyleClass().add("panel-button");
        infoBtn.getStyleClass().add("panel-button");

        addBtn.setOnAction(e -> showAddDialog());
        removeBtn.setOnAction(e -> removeSelected());
        infoBtn.setOnAction(e -> showInfo());

        HBox buttons = new HBox(3, addBtn, removeBtn, infoBtn);
        buttons.setPadding(new Insets(4));
        HBox.setHgrow(addBtn, Priority.ALWAYS);
        HBox.setHgrow(removeBtn, Priority.ALWAYS);
        HBox.setHgrow(infoBtn, Priority.ALWAYS);

        setTop(title);
        setCenter(listView);
        setBottom(buttons);
    }

    private void showAddDialog() {
        Dialog<CharacterEntry> dialog = new Dialog<>();
        dialog.setTitle("Add Character");
        dialog.setHeaderText("Character Details");

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(12));

        TextField nameField   = new TextField();
        TextField genderField = new TextField();
        TextField ageField    = new TextField();
        TextArea  descArea    = new TextArea();
        descArea.setPrefRowCount(2);
        descArea.setWrapText(true);
        TextArea notesArea = new TextArea();
        notesArea.setPrefRowCount(2);
        notesArea.setWrapText(true);

        grid.addRow(0, new Label("Name *"), nameField);
        grid.addRow(1, new Label("Gender"), genderField);
        grid.addRow(2, new Label("Age"), ageField);
        grid.addRow(3, new Label("Description"), descArea);
        grid.addRow(4, new Label("Notes"), notesArea);
        GridPane.setHgrow(nameField,   Priority.ALWAYS);
        GridPane.setHgrow(genderField, Priority.ALWAYS);
        GridPane.setHgrow(ageField,    Priority.ALWAYS);
        GridPane.setHgrow(descArea,    Priority.ALWAYS);
        GridPane.setHgrow(notesArea,   Priority.ALWAYS);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setDisable(true);
        nameField.textProperty().addListener((obs, o, n) -> okBtn.setDisable(n.isBlank()));

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !nameField.getText().isBlank()) {
                CharacterEntry entry = new CharacterEntry();
                entry.setName(nameField.getText().trim());
                entry.setGender(genderField.getText().trim());
                entry.setAge(ageField.getText().trim());
                entry.setDescription(descArea.getText().trim());
                entry.setNotes(notesArea.getText().trim());
                return entry;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(entry -> {
            characters.add(entry);
            listView.getItems().add(entry);
        });
    }

    private void removeSelected() {
        CharacterEntry selected = listView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Remove \"" + selected.getName() + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().filter(bt -> bt == ButtonType.YES).ifPresent(bt -> {
            characters.remove(selected);
            listView.getItems().remove(selected);
        });
    }

    private void showInfo() {
        CharacterEntry selected = listView.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle(selected.getName());
        info.setHeaderText(selected.getName());
        info.setContentText(
                "Gender: " + selected.getGender() + "\n" +
                "Age: " + selected.getAge() + "\n\n" +
                "Description:\n" + selected.getDescription() + "\n\n" +
                "Notes:\n" + selected.getNotes());
        info.showAndWait();
    }

    /** Sync list view when characters are loaded from file. */
    public void refresh() {
        listView.getItems().setAll(characters);
    }
}
