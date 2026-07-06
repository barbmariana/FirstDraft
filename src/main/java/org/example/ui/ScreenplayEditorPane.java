package org.example.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.stage.Popup;
import org.example.model.*;
import org.example.service.SmartTypeService;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.StyleClassedTextArea;

import java.util.*;
import java.util.stream.Collectors;
import javafx.geometry.Pos;

public class ScreenplayEditorPane extends BorderPane {

    private static final List<String> DEFAULT_TRANSITIONS = List.of(
            "FADE IN:", "FADE OUT.", "CUT TO:", "DISSOLVE TO:",
            "SMASH CUT TO:", "MATCH CUT TO:", "WIPE TO:");

    private final ScreenplayProject project;
    private final Label externalTypeLabel;
    private final Label internalTypeLabel = new Label("Scene Heading");
    private final StyleClassedTextArea textArea  = new StyleClassedTextArea();
    private final SmartTypeService smartTypeService = new SmartTypeService();

    // Non-focus-stealing suggestion popup
    private final Popup smartTypePopup = new Popup();
    private final ListView<String> suggestionList = new ListView<>();

    private SceneNavigatorPanel scenePanel;
    private String currentTimeOfDay = "DAY";
    private boolean isUpdatingCase = false;
    private boolean isRebuilding   = false;

    public ScreenplayEditorPane(ScreenplayProject project, Label externalTypeLabel) {
        this.project = project;
        this.externalTypeLabel = externalTypeLabel;
        initSuggestionPopup();
        buildUI();
        rebuildFromProject();
    }

    // =========== Suggestion Popup (Popup, not ContextMenu) ===========

    private void initSuggestionPopup() {
        suggestionList.setFocusTraversable(false);  // Never steal keyboard focus
        suggestionList.setPrefWidth(300);
        suggestionList.setMaxHeight(200);
        suggestionList.getStyleClass().add("smart-type-list");
        suggestionList.setOnMouseClicked(e -> {
            String sel = suggestionList.getSelectionModel().getSelectedItem();
            if (sel != null) applySmartTypeSuggestion(sel);
            textArea.requestFocus();
        });
        smartTypePopup.getContent().add(suggestionList);
        smartTypePopup.setAutoHide(true);
        // Don't swallow the click that closes the popup so user can reposition cursor
        smartTypePopup.setConsumeAutoHidingEvents(false);
    }

    // =========== UI Build ===========

    private void buildUI() {
        scenePanel = new SceneNavigatorPanel(
            para -> {
                textArea.moveTo(para, 0);
                textArea.requestFollowCaret();
                textArea.requestFocus();
            },
            this::addNewScene,
            this::deleteScene
        );

        CharacterPanel charPanel = new CharacterPanel(
                project.getCharacters(), this::insertCharacter);
        LocationPanel locPanel = new LocationPanel(
                project.getLocations(), this::insertLocation);

        scenePanel.getStyleClass().add("sidebar-content-panel");
        charPanel.getStyleClass().add("sidebar-content-panel");
        locPanel.getStyleClass().add("sidebar-content-panel");
        ScreenplayToolsPanel toolsPanel =
                new ScreenplayToolsPanel(project, this::insertTimeOfDay, this::insertTransition);

        toolsPanel.getStyleClass().add("sidebar-content-panel");

        ScrollPane toolsScroll = new ScrollPane(toolsPanel);
        toolsScroll.setFitToWidth(true);
        toolsScroll.setFitToHeight(true);
        toolsScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        toolsScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        toolsScroll.getStyleClass().add("sidebar-scroll");

        TabPane sidebar = new TabPane();
        sidebar.getStyleClass().add("screenplay-sidebar");

        sidebar.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        /* aumenta a largura real da sidebar */
        sidebar.setPrefWidth(320);
        sidebar.setMinWidth(320);
        sidebar.setMaxWidth(320);
        sidebar.setMaxHeight(Double.MAX_VALUE);

        /* ajuda a caberem mais abas sem aparecer aquele botão de seta */
        sidebar.setTabMinWidth(65);
        sidebar.setTabMaxWidth(90);

        sidebar.getTabs().addAll(
                new Tab("Scenes",     scenePanel),
                new Tab("Characters", charPanel),
                new Tab("Locations",  locPanel),
                new Tab("Tools",      toolsScroll));

        Label prefix = new Label("Element: ");
        prefix.getStyleClass().add("element-prefix-label");
        internalTypeLabel.getStyleClass().add("element-type-label");
        HBox contextBar = new HBox(4, prefix, internalTypeLabel);
        contextBar.getStyleClass().add("element-type-bar");
        contextBar.setPadding(new Insets(4, 12, 4, 12));

        textArea.setWrapText(true);
        textArea.getStyleClass().add("screenplay-text-area");

        // US Letter at 96px/in: 8.5×96=816 wide, 11×96=1056 tall
        // Margins: top=96, right=96, bottom=96, left=144 (1.5in)
        textArea.setPadding(new Insets(96, 96, 96, 144));
        textArea.setPrefWidth(816);
        textArea.setMinWidth(816);
        textArea.setMaxWidth(816);
        textArea.setMinHeight(1056);

        registerKeyHandlers();
        registerTextChangeHandlers();

        VirtualizedScrollPane<StyleClassedTextArea> scroll = new VirtualizedScrollPane<>(textArea);
        scroll.getStyleClass().add("screenplay-page-scroll");
        scroll.setPadding(Insets.EMPTY);
        // 816 page + 24px extra so the scroll bar doesn't overlap the page edge
        scroll.setPrefWidth(840);
        scroll.setMinWidth(840);
        scroll.setMaxWidth(840);

        StackPane pageContainer = new StackPane(scroll);
        pageContainer.getStyleClass().add("screenplay-page-container");
        StackPane.setAlignment(scroll, Pos.TOP_CENTER);

        setPadding(Insets.EMPTY);
        BorderPane.setMargin(sidebar, Insets.EMPTY);
        BorderPane.setMargin(pageContainer, Insets.EMPTY);

        setLeft(sidebar);
        setTop(contextBar);
        setCenter(pageContainer);
        getStyleClass().add("screenplay-editor");
    }

    // =========== Key Handlers ===========

    private void registerKeyHandlers() {
        textArea.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            switch (e.getCode()) {

                case TAB -> {
                    // TAB = Final Draft-style context jump, never blocks the user
                    e.consume();
                    hideSmartTypePopup();
                    int para = textArea.getCurrentParagraph();
                    ElementType current = getElementTypeForParagraph(para);
                    ElementType next = current.tabAfter();
                    setElementTypeForParagraph(para, next);
                    if (textArea.getParagraph(para).getText().isEmpty()) {
                        showQuickInsertForType(next);
                    }
                }

                case ENTER -> {
                    // Consume Enter so we can set the new paragraph type BEFORE
                    // any text-change handlers fire — prevents uppercase inheritance.
                    e.consume();
                    hideSmartTypePopup();

                    int prevPara = textArea.getCurrentParagraph();
                    ElementType prev = getElementTypeForParagraph(prevPara);
                    String completedText = textArea.getParagraph(prevPara).getText();

                    // Insert newline while blocking change handlers
                    isRebuilding = true;
                    textArea.replaceSelection("\n");
                    int newPara = textArea.getCurrentParagraph();
                    if (newPara != prevPara) {
                        ElementType nextType = prev.defaultAfter();
                        textArea.setParagraphStyle(newPara,
                                Collections.singletonList(nextType.cssClass()));
                        updateTypeLabels(nextType);
                    }
                    isRebuilding = false;

                    smartTypeService.onElementCompleted(prev, completedText);
                    refreshScenePanel();
                }

                case ESCAPE -> hideSmartTypePopup();
            }
        });
    }

    private void registerTextChangeHandlers() {
        textArea.plainTextChanges().subscribe(change -> {
            if (isUpdatingCase || isRebuilding) return;
            int para = textArea.getCurrentParagraph();
            ElementType type = getElementTypeForParagraph(para);

            // Auto-uppercase for scene headings, characters, subheaders, transitions
            if (type.isUpperCase()) {
                String text  = textArea.getParagraph(para).getText();
                String upper = text.toUpperCase();
                if (!text.equals(upper)) {
                    isUpdatingCase = true;
                    int paraStart = textArea.getAbsolutePosition(para, 0);
                    int caretCol  = textArea.getCaretColumn();
                    Collection<String> savedStyle = textArea.getParagraph(para).getParagraphStyle();
                    textArea.replaceText(paraStart, paraStart + text.length(), upper);
                    textArea.setParagraphStyle(para, savedStyle);
                    textArea.moveTo(para, Math.min(caretCol, upper.length()));
                    isUpdatingCase = false;
                }
            }

            // SmartType suggestions while typing
            if (type == ElementType.CHARACTER || type == ElementType.SCENE_HEADING) {
                String currentText = textArea.getParagraph(para).getText();
                List<String> suggestions = smartTypeService.getSuggestions(type, currentText);
                if (!suggestions.isEmpty()) showSmartTypePopup(suggestions);
                else hideSmartTypePopup();
            } else {
                hideSmartTypePopup();
            }

            refreshScenePanel();
        });

        textArea.currentParagraphProperty().addListener((obs, old, paraIdx) -> {
            int idx = paraIdx.intValue();
            updateTypeLabels(getElementTypeForParagraph(idx));
            if (scenePanel != null) scenePanel.selectForParagraph(idx);
        });
    }

    // =========== Element Type ===========

    private ElementType getElementTypeForParagraph(int paraIndex) {
        if (paraIndex < 0 || paraIndex >= textArea.getParagraphs().size()) return ElementType.ACTION;
        Collection<String> style = textArea.getParagraph(paraIndex).getParagraphStyle();
        if (style.isEmpty()) return ElementType.ACTION;
        return ElementType.fromCssClass(style.iterator().next());
    }

    private void setElementTypeForParagraph(int paraIndex, ElementType type) {
        if (paraIndex < 0 || paraIndex >= textArea.getParagraphs().size()) return;
        textArea.setParagraphStyle(paraIndex, Collections.singletonList(type.cssClass()));
        updateTypeLabels(type);
        if (!isRebuilding) refreshScenePanel();
    }

    private void refreshScenePanel() {
        if (scenePanel == null) return;
        List<SceneNavigatorPanel.SceneItem> scenes = new ArrayList<>();
        int sceneNum = 0;
        for (int i = 0; i < textArea.getParagraphs().size(); i++) {
            if (getElementTypeForParagraph(i) == ElementType.SCENE_HEADING) {
                scenes.add(new SceneNavigatorPanel.SceneItem(i, ++sceneNum,
                        textArea.getParagraph(i).getText()));
            }
        }
        scenePanel.refresh(scenes);
        scenePanel.selectForParagraph(textArea.getCurrentParagraph());
    }

    private void updateTypeLabels(ElementType type) {
        internalTypeLabel.setText(type.displayName());
        if (externalTypeLabel != null) externalTypeLabel.setText(type.displayName());
    }

    // =========== SmartType Popup ===========

    private void showQuickInsertForType(ElementType type) {
        List<String> items = switch (type) {
            case SCENE_HEADING -> project.getLocations().stream()
                    .map(loc -> loc.toSceneHeading(currentTimeOfDay))
                    .collect(Collectors.toList());
            case CHARACTER -> project.getCharacters().stream()
                    .map(c -> c.getName().toUpperCase())
                    .collect(Collectors.toList());
            case TRANSITION -> {
                List<String> t = new ArrayList<>(DEFAULT_TRANSITIONS);
                t.addAll(project.getCustomTransitions());
                yield t;
            }
            default -> Collections.emptyList();
        };
        if (!items.isEmpty()) showSmartTypePopup(items);
        else hideSmartTypePopup();
    }

    private void showSmartTypePopup(List<String> suggestions) {
        suggestionList.getItems().setAll(suggestions);
        suggestionList.setPrefHeight(Math.min(suggestions.size() * 28.0 + 4, 200));

        textArea.getCaretBounds().ifPresent(bounds -> {
            if (textArea.getScene() == null) return;
            var win = textArea.getScene().getWindow();
            double x = win.getX() + textArea.getScene().getX() + bounds.getMinX();
            double y = win.getY() + textArea.getScene().getY() + bounds.getMaxY() + 4;
            if (smartTypePopup.isShowing()) {
                smartTypePopup.setX(x);
                smartTypePopup.setY(y);
            } else {
                smartTypePopup.show(win, x, y);
            }
        });
    }

    private void hideSmartTypePopup() { smartTypePopup.hide(); }

    private void applySmartTypeSuggestion(String suggestion) {
        int para = textArea.getCurrentParagraph();
        Collection<String> style = textArea.getParagraph(para).getParagraphStyle();
        replaceCurrentParagraph(para, suggestion);
        textArea.setParagraphStyle(para, style);
        hideSmartTypePopup();
    }

    // =========== Sidebar Insert Actions ===========

    private void insertCharacter(String name) {
        textArea.requestFocus();
        int para = textArea.getCurrentParagraph();
        if (textArea.getParagraph(para).getText().isEmpty()) {
            setElementTypeForParagraph(para, ElementType.CHARACTER);
            replaceCurrentParagraph(para, name.toUpperCase());
        } else {
            textArea.insertText(textArea.getCaretPosition(), name.toUpperCase());
        }
    }

    private void insertLocation(LocationEntry loc) {
        textArea.requestFocus();
        int para = textArea.getCurrentParagraph();
        ElementType type = getElementTypeForParagraph(para);
        if (type == ElementType.SCENE_HEADING || textArea.getParagraph(para).getText().isEmpty()) {
            setElementTypeForParagraph(para, ElementType.SCENE_HEADING);
            replaceCurrentParagraph(para, loc.toSceneHeading(currentTimeOfDay));
        } else {
            textArea.insertText(textArea.getCaretPosition(), loc.getName());
        }
    }

    private void insertTimeOfDay(String time) {
        this.currentTimeOfDay = time;
        textArea.requestFocus();
        int para = textArea.getCurrentParagraph();
        if (getElementTypeForParagraph(para) == ElementType.SCENE_HEADING) {
            String text = textArea.getParagraph(para).getText();
            int dashIdx = text.lastIndexOf(" - ");
            String newText = dashIdx >= 0
                    ? text.substring(0, dashIdx) + " - " + time
                    : (!text.isEmpty() ? text + " - " + time : time);
            replaceCurrentParagraph(para, newText);
        }
    }

    private void insertTransition(String transition) {
        textArea.requestFocus();
        int para = textArea.getCurrentParagraph();
        setElementTypeForParagraph(para, ElementType.TRANSITION);
        replaceCurrentParagraph(para, transition);
    }

    private void replaceCurrentParagraph(int para, String newText) {
        isUpdatingCase = true;
        int paraStart = textArea.getAbsolutePosition(para, 0);
        int paraEnd   = paraStart + textArea.getParagraph(para).length();
        Collection<String> style = textArea.getParagraph(para).getParagraphStyle();
        textArea.replaceText(paraStart, paraEnd, newText);
        textArea.setParagraphStyle(para, style);
        isUpdatingCase = false;
    }

    // =========== Rebuild from Project ===========

    private void rebuildFromProject() {
        isRebuilding = true;
        List<ScreenplayElement> elements = project.getElements();

        if (elements.isEmpty()) {
            textArea.replaceText("FADE IN:\n");
            setElementTypeForParagraph(0, ElementType.TRANSITION);
            setElementTypeForParagraph(1, ElementType.SCENE_HEADING);
            textArea.moveTo(1, 0);
            isRebuilding = false;
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < elements.size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append(elements.get(i).getText());
        }
        textArea.replaceText(sb.toString());
        for (int i = 0; i < elements.size(); i++) {
            setElementTypeForParagraph(i, elements.get(i).getType());
        }
        smartTypeService.rebuildFromProject(project);
        isRebuilding = false;
        if (!elements.isEmpty()) updateTypeLabels(getElementTypeForParagraph(0));
        refreshScenePanel();
    }

    // =========== Scene Add / Delete ===========

    private void addNewScene() {
        // Append a blank SCENE_HEADING at the end of the document
        int lastPara = textArea.getParagraphs().size() - 1;
        int lastLen  = textArea.getParagraph(lastPara).length();
        int insertPos = textArea.getAbsolutePosition(lastPara, lastLen);
        isRebuilding = true;
        textArea.insertText(insertPos, "\n");
        int newPara = textArea.getParagraphs().size() - 1;
        textArea.setParagraphStyle(newPara, Collections.singletonList(ElementType.SCENE_HEADING.cssClass()));
        textArea.moveTo(newPara, 0);
        textArea.requestFollowCaret();
        isRebuilding = false;
        updateTypeLabels(ElementType.SCENE_HEADING);
        refreshScenePanel();
        textArea.requestFocus();
    }

    private void deleteScene(int paragraphIndex) {
        if (paragraphIndex < 0 || paragraphIndex >= textArea.getParagraphs().size()) return;
        String heading = textArea.getParagraph(paragraphIndex).getText();
        String label   = heading.isBlank() ? "this scene heading" : "\"" + heading + "\"";
        javafx.scene.control.Alert confirm = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.CONFIRMATION,
                "Delete " + label + "?",
                javafx.scene.control.ButtonType.YES,
                javafx.scene.control.ButtonType.NO);
        confirm.showAndWait().filter(bt -> bt == javafx.scene.control.ButtonType.YES).ifPresent(bt -> {
            isRebuilding = true;
            int paraStart = textArea.getAbsolutePosition(paragraphIndex, 0);
            int paraLen   = textArea.getParagraph(paragraphIndex).length();
            // Remove paragraph: delete from just before the preceding newline (if any)
            if (paragraphIndex > 0) {
                textArea.deleteText(paraStart - 1, paraStart + paraLen);
            } else {
                // First paragraph: delete up to and including the newline after it
                int deleteEnd = paraStart + paraLen + (textArea.getParagraphs().size() > 1 ? 1 : 0);
                textArea.deleteText(paraStart, Math.min(deleteEnd, textArea.getLength()));
            }
            isRebuilding = false;
            refreshScenePanel();
        });
    }

    // =========== Public API ===========

    public void setElementType(ElementType type) {
        setElementTypeForParagraph(textArea.getCurrentParagraph(), type);
    }

    public ScreenplayProject collectProject() {
        List<ScreenplayElement> elements = new ArrayList<>();
        for (int i = 0; i < textArea.getParagraphs().size(); i++) {
            elements.add(new ScreenplayElement(
                    getElementTypeForParagraph(i),
                    textArea.getParagraph(i).getText()));
        }
        project.setElements(elements);
        return project;
    }

    public void undo()  { textArea.undo(); }
    public void redo()  { textArea.redo(); }
    public void cut()   { textArea.cut(); }
    public void copy()  { textArea.copy(); }
    public void paste() { textArea.paste(); }
}
