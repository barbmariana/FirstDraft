package org.example.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.example.model.Chapter;
import org.example.model.NovelProject;
import org.example.model.StyleSpanRecord;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.StyleClassedTextArea;
import org.fxmisc.richtext.model.StyleSpansBuilder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class NovelEditorPane extends BorderPane {

    private final NovelProject project;
    private final Label wordCountLabel;
    private final StyleClassedTextArea textArea = new StyleClassedTextArea();
    private final ListView<Chapter> chapterListView = new ListView<>();
    private Chapter currentChapter;
    private boolean loading = false;

    public NovelEditorPane(NovelProject project, Label wordCountLabel) {
        this.project = project;
        this.wordCountLabel = wordCountLabel;
        buildUI();
        loadInitialChapter();
    }

    private void buildUI() {
        // --- Sidebar TabPane ---
        TabPane sidebar = new TabPane();
        sidebar.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        sidebar.setPrefWidth(220);
        sidebar.setMinWidth(170);
        sidebar.setMaxHeight(Double.MAX_VALUE);

        Tab chaptersTab  = new Tab("Chapters",   buildChapterPane());
        Tab charsTab     = new Tab("Characters", new CharacterPanel(
                project.getCharacters(), this::insertTextAtCaret));
        Tab locationsTab = new Tab("Locations",  new LocationPanel(
                project.getLocations(), loc -> insertTextAtCaret(loc.getName())));

        sidebar.getTabs().addAll(chaptersTab, charsTab, locationsTab);

        // --- Text area ---
        textArea.setWrapText(true);
        textArea.getStyleClass().add("novel-text-area");
        textArea.setPadding(new Insets(20, 32, 20, 32));
        textArea.textProperty().addListener((obs, old, text) -> {
            if (!loading && wordCountLabel != null) {
                int count = text.isBlank() ? 0 : text.trim().split("\\s+").length;
                wordCountLabel.setText("Words: " + count);
            }
        });

        VirtualizedScrollPane<StyleClassedTextArea> scroll = new VirtualizedScrollPane<>(textArea);

        setLeft(sidebar);
        setCenter(scroll);
        getStyleClass().add("novel-editor");
    }

    private VBox buildChapterPane() {
        chapterListView.getItems().addAll(project.getChapters());
        chapterListView.setPlaceholder(new Label("No chapters"));
        chapterListView.getStyleClass().add("panel-list-view");
        chapterListView.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> {
                    if (!loading && selected != null && selected != currentChapter) {
                        loadChapter(selected);
                    }
                });

        Button addBtn    = new Button("+ Chapter");
        Button renameBtn = new Button("Rename");
        Button removeBtn = new Button("Remove");
        addBtn.setMaxWidth(Double.MAX_VALUE);
        renameBtn.setMaxWidth(Double.MAX_VALUE);
        removeBtn.setMaxWidth(Double.MAX_VALUE);
        addBtn.getStyleClass().add("panel-button");
        renameBtn.getStyleClass().add("panel-button");
        removeBtn.getStyleClass().add("panel-button");
        addBtn.setOnAction(e -> addChapter());
        renameBtn.setOnAction(e -> renameChapter());
        removeBtn.setOnAction(e -> removeChapter());

        HBox buttons = new HBox(3, addBtn, renameBtn, removeBtn);
        buttons.setPadding(new Insets(4));
        HBox.setHgrow(addBtn, Priority.ALWAYS);

        VBox pane = new VBox(chapterListView, buttons);
        VBox.setVgrow(chapterListView, Priority.ALWAYS);
        return pane;
    }

    private void loadInitialChapter() {
        List<Chapter> chapters = project.getChapters();
        if (chapters.isEmpty()) return;
        int idx = Math.max(0, Math.min(project.getActiveChapterIndex(), chapters.size() - 1));
        chapterListView.getSelectionModel().select(idx);
        loadChapter(chapters.get(idx));
    }

    private void loadChapter(Chapter chapter) {
        saveCurrentChapterContent();
        loading = true;
        currentChapter = chapter;
        textArea.replaceText(chapter.getPlainText());

        List<StyleSpanRecord> recs = chapter.getStyleSpans();
        if (!recs.isEmpty() && !chapter.getPlainText().isEmpty()) {
            int total = recs.stream().mapToInt(StyleSpanRecord::getLength).sum();
            if (total == chapter.getPlainText().length()) {
                StyleSpansBuilder<Collection<String>> builder = new StyleSpansBuilder<>();
                recs.forEach(r -> builder.add(r.getStyleClasses(), r.getLength()));
                textArea.setStyleSpans(0, builder.create());
            }
        }
        textArea.moveTo(0);
        loading = false;
    }

    public void saveCurrentChapterContent() {
        if (currentChapter == null) return;
        currentChapter.setPlainText(textArea.getText());
        List<StyleSpanRecord> recs = new ArrayList<>();
        if (textArea.getLength() > 0) {
            textArea.getStyleSpans(0, textArea.getLength()).forEach(span ->
                    recs.add(new StyleSpanRecord(span.getLength(), new ArrayList<>(span.getStyle()))));
        }
        currentChapter.setStyleSpans(recs);
        int idx = project.getChapters().indexOf(currentChapter);
        if (idx >= 0) project.setActiveChapterIndex(idx);
    }

    private void insertTextAtCaret(String text) {
        textArea.requestFocus();
        textArea.insertText(textArea.getCaretPosition(), text);
    }

    // --- Chapter management ---

    private void addChapter() {
        saveCurrentChapterContent();
        Chapter ch = new Chapter("Chapter " + (project.getChapters().size() + 1), "", new ArrayList<>());
        project.getChapters().add(ch);
        chapterListView.getItems().add(ch);
        chapterListView.getSelectionModel().select(ch);
    }

    private void renameChapter() {
        Chapter sel = chapterListView.getSelectionModel().getSelectedItem();
        if (sel == null) return;
        TextInputDialog d = new TextInputDialog(sel.getTitle());
        d.setTitle("Rename Chapter");
        d.setHeaderText("New name:");
        d.showAndWait().ifPresent(name -> {
            if (!name.isBlank()) { sel.setTitle(name.trim()); chapterListView.refresh(); }
        });
    }

    private void removeChapter() {
        Chapter sel = chapterListView.getSelectionModel().getSelectedItem();
        if (sel == null || project.getChapters().size() <= 1) return;
        new Alert(Alert.AlertType.CONFIRMATION,
                "Delete \"" + sel.getTitle() + "\"? This cannot be undone.",
                ButtonType.YES, ButtonType.NO)
                .showAndWait().ifPresent(bt -> {
                    if (bt == ButtonType.YES) {
                        if (currentChapter == sel) { currentChapter = null; textArea.replaceText(""); }
                        project.getChapters().remove(sel);
                        chapterListView.getItems().remove(sel);
                        if (!project.getChapters().isEmpty())
                            chapterListView.getSelectionModel().select(0);
                    }
                });
    }

    // --- Format operations ---

    public void applyBold()      { toggleStyleClass("bold"); }
    public void applyItalic()    { toggleStyleClass("italic"); }
    public void applyUnderline() { toggleStyleClass("underline"); }

    public void applyFontSize(String size) {
        int start = textArea.getSelection().getStart();
        int end   = textArea.getSelection().getEnd();
        if (start == end) return;
        var spans = textArea.getStyleSpans(start, end);
        textArea.setStyleSpans(start, spans.mapStyles(s -> {
            List<String> n = new ArrayList<>(s);
            n.removeIf(c -> c.startsWith("size-"));
            if (!size.isEmpty()) n.add("size-" + size);
            return n;
        }));
    }

    public void applyColor(String colorClass) {
        int start = textArea.getSelection().getStart();
        int end   = textArea.getSelection().getEnd();
        if (start == end) return;
        var spans = textArea.getStyleSpans(start, end);
        textArea.setStyleSpans(start, spans.mapStyles(s -> {
            List<String> n = new ArrayList<>(s);
            n.removeIf(c -> c.startsWith("color-"));
            if (!colorClass.isEmpty()) n.add(colorClass);
            return n;
        }));
    }

    private void toggleStyleClass(String cls) {
        int start = textArea.getSelection().getStart();
        int end   = textArea.getSelection().getEnd();
        if (start == end) return;
        var spans = textArea.getStyleSpans(start, end);
        boolean has = spans.stream().anyMatch(s -> s.getStyle().contains(cls));
        textArea.setStyleSpans(start, spans.mapStyles(s -> {
            List<String> n = new ArrayList<>(s);
            if (has) n.remove(cls); else if (!n.contains(cls)) n.add(cls);
            return n;
        }));
    }

    public void undo()  { textArea.undo(); }
    public void redo()  { textArea.redo(); }
    public void cut()   { textArea.cut(); }
    public void copy()  { textArea.copy(); }
    public void paste() { textArea.paste(); }

    public NovelProject collectProject() {
        saveCurrentChapterContent();
        return project;
    }
}
