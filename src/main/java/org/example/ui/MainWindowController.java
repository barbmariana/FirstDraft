package org.example.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import org.example.model.ElementType;
import org.example.model.NovelProject;
import org.example.model.ProjectType;
import org.example.model.ScreenplayProject;
import org.example.persistence.*;
import org.example.service.AutoSaveService;
import org.example.service.FileService;

import java.io.File;
import java.util.List;
import java.util.Optional;

public class MainWindowController {

    @FXML private MenuBar menuBar;
    @FXML private ToolBar toolBar;
    @FXML private Menu formatMenu;
    @FXML private CheckMenuItem autoSaveToggle;
    @FXML private Label elementTypeLabel;
    @FXML private StackPane editorContainer;
    @FXML private Label autoSaveStatusLabel;
    @FXML private Label wordCountLabel;

    private ProjectType projectType;
    private Object currentProject;
    private File currentFile;
    private AutoSaveService autoSaveService;
    private NovelEditorPane novelEditor;
    private ScreenplayEditorPane screenplayEditor;
    private ToggleGroup elementTypeGroup;
    private final FileService fileService = new FileService();

    public void setup(ProjectType type, Object project) {
        this.projectType = type;
        this.currentProject = project;

        editorContainer.getChildren().clear();
        novelEditor = null;
        screenplayEditor = null;

        if (type == ProjectType.NOVEL) {
            novelEditor = new NovelEditorPane((NovelProject) project, wordCountLabel);
            novelEditor.prefWidthProperty().bind(editorContainer.widthProperty());
            novelEditor.prefHeightProperty().bind(editorContainer.heightProperty());
            editorContainer.getChildren().add(novelEditor);
            elementTypeLabel.setVisible(false);
            elementTypeLabel.setManaged(false);
            buildNovelFormatMenu();
            wordCountLabel.setVisible(true);
        } else {
            screenplayEditor = new ScreenplayEditorPane((ScreenplayProject) project, elementTypeLabel);
            screenplayEditor.prefWidthProperty().bind(editorContainer.widthProperty());
            screenplayEditor.prefHeightProperty().bind(editorContainer.heightProperty());
            editorContainer.getChildren().add(screenplayEditor);
            elementTypeLabel.setVisible(true);
            elementTypeLabel.setManaged(true);
            buildScreenplayFormatMenu();
            wordCountLabel.setVisible(false);
        }

        if (autoSaveService != null) autoSaveService.stop();
        autoSaveService = new AutoSaveService(this::saveCurrentProject);
        autoSaveToggle.setSelected(AppSettings.getInstance().isAutoSaveEnabled());
        if (AppSettings.getInstance().isAutoSaveEnabled()) {
            autoSaveService.start(AppSettings.getInstance().getAutoSaveIntervalSeconds());
        }
        updateStatusBar();
    }

    private void buildNovelFormatMenu() {
        formatMenu.getItems().clear();
        addFormatItem("Bold (Ctrl+B)",      "Ctrl+B", () -> { if (novelEditor != null) novelEditor.applyBold(); });
        addFormatItem("Italic (Ctrl+I)",    "Ctrl+I", () -> { if (novelEditor != null) novelEditor.applyItalic(); });
        addFormatItem("Underline (Ctrl+U)", "Ctrl+U", () -> { if (novelEditor != null) novelEditor.applyUnderline(); });
        buildNovelToolbar();
    }

    private void buildScreenplayFormatMenu() {
        formatMenu.getItems().clear();
        for (ElementType et : ElementType.values()) {
            MenuItem item = new MenuItem(et.displayName());
            item.setOnAction(e -> { if (screenplayEditor != null) screenplayEditor.setElementType(et); });
            formatMenu.getItems().add(item);
        }
        buildScreenplayToolbar();
    }

    private void buildNovelToolbar() {
        toolBar.getItems().clear();

        // Font size ComboBox
        ComboBox<String> sizeBox = new ComboBox<>();
        sizeBox.getItems().addAll("10", "11", "12", "14", "16", "18", "20", "24");
        sizeBox.setPromptText("Size");
        sizeBox.getStyleClass().add("toolbar-combo");
        sizeBox.setOnAction(e -> {
            String v = sizeBox.getValue();
            if (v != null && novelEditor != null) novelEditor.applyFontSize(v);
            sizeBox.setValue(null);
        });

        // Text color MenuButton
        MenuButton colorBtn = new MenuButton("Color");
        colorBtn.getStyleClass().add("toolbar-menu-btn");
        for (String[] pair : List.of(
                new String[]{"Default", ""},
                new String[]{"Red",     "color-red"},
                new String[]{"Blue",    "color-blue"},
                new String[]{"Green",   "color-green"},
                new String[]{"Yellow",  "color-yellow"},
                new String[]{"Purple",  "color-purple"},
                new String[]{"Gray",    "color-gray"})) {
            String label = pair[0], cls = pair[1];
            MenuItem item = new MenuItem(label);
            item.setOnAction(e -> { if (novelEditor != null) novelEditor.applyColor(cls); });
            colorBtn.getItems().add(item);
        }

        toolBar.getItems().addAll(
                toolBtn("Undo",      this::onUndo),
                toolBtn("Redo",      this::onRedo),
                new Separator(),
                toolBtn("Cut",       this::onCut),
                toolBtn("Copy",      this::onCopy),
                toolBtn("Paste",     this::onPaste),
                new Separator(),
                toolToggle("B",      "Bold",      () -> { if (novelEditor != null) novelEditor.applyBold(); }),
                toolToggle("I",      "Italic",    () -> { if (novelEditor != null) novelEditor.applyItalic(); }),
                toolToggle("U",      "Underline", () -> { if (novelEditor != null) novelEditor.applyUnderline(); }),
                new Separator(),
                sizeBox,
                colorBtn
        );
    }

    private void buildScreenplayToolbar() {
        toolBar.getItems().clear();
        elementTypeGroup = new ToggleGroup();

        toolBar.getItems().addAll(
                toolBtn("Undo",  this::onUndo),
                toolBtn("Redo",  this::onRedo),
                new Separator(),
                toolBtn("Save",  this::onSave),
                new Separator()
        );

        for (ElementType et : ElementType.values()) {
            ToggleButton tb = new ToggleButton(et.displayName());
            tb.setToggleGroup(elementTypeGroup);
            tb.getStyleClass().add("toolbar-element-btn");
            tb.setOnAction(e -> {
                if (screenplayEditor != null) screenplayEditor.setElementType(et);
            });
            toolBar.getItems().add(tb);
        }

        // Keep one always selected; sync with the element type label
        elementTypeGroup.selectedToggleProperty().addListener((obs, old, newVal) -> {
            if (newVal == null && old != null) elementTypeGroup.selectToggle(old);
        });
        elementTypeLabel.textProperty().addListener((obs, old, newText) ->
                syncToolbarSelection(newText));
        syncToolbarSelection(elementTypeLabel.getText());
    }

    private void syncToolbarSelection(String displayName) {
        if (elementTypeGroup == null) return;
        for (Toggle t : elementTypeGroup.getToggles()) {
            if (t instanceof ToggleButton tb && tb.getText().equals(displayName)) {
                elementTypeGroup.selectToggle(tb);
                return;
            }
        }
    }

    private Button toolBtn(String text, Runnable action) {
        Button btn = new Button(text);
        btn.getStyleClass().add("toolbar-btn");
        btn.setOnAction(e -> action.run());
        return btn;
    }

    private ToggleButton toolToggle(String text, String tooltip, Runnable action) {
        ToggleButton tb = new ToggleButton(text);
        tb.getStyleClass().add("toolbar-btn");
        tb.setTooltip(new Tooltip(tooltip));
        tb.setOnAction(e -> action.run());
        return tb;
    }

    private void addFormatItem(String text, String shortcut, Runnable action) {
        MenuItem item = new MenuItem(text);
        item.setAccelerator(javafx.scene.input.KeyCombination.keyCombination(shortcut));
        item.setOnAction(e -> action.run());
        formatMenu.getItems().add(item);
    }

    // --- File menu ---

    @FXML private void onNewProject() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/org/example/welcome.fxml"));
            Scene scene = new Scene(loader.load(), 680, 460);
            scene.getStylesheets().add(
                    getClass().getResource("/org/example/styles/app.css").toExternalForm());
            Stage stage = new Stage();
            stage.setTitle("FirstDraft");
            stage.setScene(scene);
            stage.show();
            ((Stage) menuBar.getScene().getWindow()).close();
        } catch (Exception e) {
            showError("Could not open welcome screen: " + e.getMessage());
        }
    }

    @FXML private void onOpen() {
        Stage stage = (Stage) menuBar.getScene().getWindow();
        File file = fileService.showOpenDialog(stage);
        if (file == null) return;
        try {
            Object project;
            ProjectType type;
            if (file.getName().endsWith(".fdx")) {
                project = new FdxSerializer().load(file);
                type = ProjectType.SCREENPLAY;
            } else {
                ProjectSerializer serializer = new ProjectSerializer();
                type = serializer.detectType(file);
                project = serializer.load(file, type);
            }
            currentFile = file;
            setup(type, project);
            stage.setTitle("FirstDraft — " + file.getName());
        } catch (Exception e) {
            showError("Could not open file: " + e.getMessage());
        }
    }

    @FXML private void onSave() {
        if (currentFile == null) { doSaveAs(); return; }
        saveCurrentProject();
    }

    @FXML private void onSaveAs() {
        doSaveAs();
    }

    private boolean doSaveAs() {
        Stage stage = (Stage) menuBar.getScene().getWindow();
        File file = fileService.showSaveDialog(stage);
        if (file == null) return false;
        currentFile = file;
        saveCurrentProject();
        stage.setTitle("FirstDraft — " + file.getName());
        return true;
    }

    @FXML private void onExportPdf() {
        if (projectType != ProjectType.SCREENPLAY) {
            showError("PDF export is only available for screenplays.");
            return;
        }
        Stage stage = (Stage) menuBar.getScene().getWindow();
        File file = fileService.showExportDialog(stage, "PDF Files", "*.pdf");
        if (file == null) return;
        try {
            new PdfExporter().export(collectCurrentProject(), file);
        } catch (Exception e) {
            showError("PDF export failed: " + e.getMessage());
        }
    }

    @FXML private void onExportTxt() {
        Stage stage = (Stage) menuBar.getScene().getWindow();
        File file = fileService.showExportDialog(stage, "Text Files", "*.txt");
        if (file == null) return;
        try {
            new TxtExporter().export(collectCurrentProject(), file);
        } catch (Exception e) {
            showError("TXT export failed: " + e.getMessage());
        }
    }

    @FXML private void onToggleAutoSave() {
        boolean enabled = autoSaveToggle.isSelected();
        AppSettings.getInstance().setAutoSaveEnabled(enabled);
        if (enabled) autoSaveService.start(AppSettings.getInstance().getAutoSaveIntervalSeconds());
        else autoSaveService.stop();
        updateStatusBar();
    }

    @FXML private void onSetAutoSaveInterval() {
        TextInputDialog dialog = new TextInputDialog(
                String.valueOf(AppSettings.getInstance().getAutoSaveIntervalSeconds()));
        dialog.setTitle("Auto-Save Interval");
        dialog.setHeaderText("Set auto-save interval:");
        dialog.setContentText("Seconds:");
        dialog.showAndWait().ifPresent(s -> {
            try {
                int seconds = Integer.parseInt(s.trim());
                if (seconds > 0) {
                    AppSettings.getInstance().setAutoSaveIntervalSeconds(seconds);
                    if (autoSaveToggle.isSelected()) autoSaveService.restart(seconds);
                    updateStatusBar();
                }
            } catch (NumberFormatException ignored) {}
        });
    }

    // --- Edit menu ---

    @FXML private void onUndo() {
        if (novelEditor != null) novelEditor.undo();
        else if (screenplayEditor != null) screenplayEditor.undo();
    }

    @FXML private void onRedo() {
        if (novelEditor != null) novelEditor.redo();
        else if (screenplayEditor != null) screenplayEditor.redo();
    }

    @FXML private void onCut() {
        if (novelEditor != null) novelEditor.cut();
        else if (screenplayEditor != null) screenplayEditor.cut();
    }

    @FXML private void onCopy() {
        if (novelEditor != null) novelEditor.copy();
        else if (screenplayEditor != null) screenplayEditor.copy();
    }

    @FXML private void onPaste() {
        if (novelEditor != null) novelEditor.paste();
        else if (screenplayEditor != null) screenplayEditor.paste();
    }

    // --- Internal ---

    private void saveCurrentProject() {
        if (currentFile == null) {
            // Auto-save: create a file in Documents using the project title
            File docs = new File(System.getProperty("user.home"), "Documents");
            if (!docs.exists()) docs = new File(System.getProperty("user.home"));
            String title = getProjectTitle().replaceAll("[^a-zA-Z0-9 _-]", "").trim();
            if (title.isEmpty()) title = "untitled";
            currentFile = new File(docs, title + ".fdraft");
            if (menuBar != null && menuBar.getScene() != null) {
                Stage stage = (Stage) menuBar.getScene().getWindow();
                if (stage != null) stage.setTitle("FirstDraft — " + currentFile.getName());
            }
        }
        try {
            Object project = collectCurrentProject();
            if (currentFile.getName().endsWith(".fdx") && project instanceof ScreenplayProject sp) {
                new FdxSerializer().save(sp, currentFile);
            } else {
                new ProjectSerializer().save(project, currentFile);
            }
        } catch (Exception e) {
            showError("Save failed: " + e.getMessage());
        }
    }

    private String getProjectTitle() {
        Object p = collectCurrentProject();
        if (p instanceof NovelProject np) return np.getTitle();
        if (p instanceof ScreenplayProject sp) return sp.getTitle();
        return "untitled";
    }

    private Object collectCurrentProject() {
        if (novelEditor != null) return novelEditor.collectProject();
        if (screenplayEditor != null) return screenplayEditor.collectProject();
        return currentProject;
    }

    private void updateStatusBar() {
        boolean on = AppSettings.getInstance().isAutoSaveEnabled();
        int secs = AppSettings.getInstance().getAutoSaveIntervalSeconds();
        autoSaveStatusLabel.setText(on ? "Auto-save: ON | every " + secs + "s" : "Auto-save: OFF");
    }

    public void handleCloseRequest(WindowEvent event) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Do you want to save your work before closing?",
                ButtonType.YES, ButtonType.NO, ButtonType.CANCEL);
        alert.setTitle("Save Project");
        alert.setHeaderText(null);
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isEmpty() || result.get() == ButtonType.CANCEL) {
            event.consume();
        } else if (result.get() == ButtonType.YES) {
            boolean saved;
            if (currentFile != null) {
                saveCurrentProject();
                saved = true;
            } else {
                saved = doSaveAs();
            }
            if (!saved) event.consume(); // user cancelled the file dialog — stay open
        }
        // ButtonType.NO → allow close without saving
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
