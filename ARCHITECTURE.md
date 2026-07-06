# FirstDraft — Architecture Documentation

---

## 1. High-Level Overview

FirstDraft is a **layered JavaFX desktop application** organized into four distinct layers: UI, Service, Model, and Persistence. Each layer has a single responsibility and communicates downward — the UI depends on services and models; services depend on models; persistence depends on models only.

```mermaid
graph TD
    subgraph UI["UI Layer (JavaFX / FXML)"]
        WC[WelcomeController]
        MW[MainWindowController]
        NE[NovelEditorPane]
        SE[ScreenplayEditorPane]
        CP[CharacterPanel]
        LP[LocationPanel]
        SN[SceneNavigatorPanel]
        ST[ScreenplayToolsPanel]
    end

    subgraph SVC["Service Layer"]
        AS[AutoSaveService]
        FS[FileService]
        STS[SmartTypeService]
    end

    subgraph MDL["Model Layer"]
        NP[NovelProject]
        SP[ScreenplayProject]
        CH[Chapter]
        SE2[ScreenplayElement]
        ET[ElementType]
        CE[CharacterEntry]
        LE[LocationEntry]
        SSR[StyleSpanRecord]
    end

    subgraph PER["Persistence Layer"]
        PS[ProjectSerializer]
        FDX[FdxSerializer]
        PDF[PdfExporter]
        TXT[TxtExporter]
        APP[AppSettings]
    end

    UI --> SVC
    UI --> MDL
    SVC --> MDL
    SVC --> PER
    UI --> PER
    PER --> MDL
```

---

## 2. Package Structure

```
org.example
├── Main.java                     ← JavaFX Application bootstrap
├── model/                        ← Pure data; no JavaFX imports
│   ├── ProjectType.java          ← Enum: NOVEL | SCREENPLAY
│   ├── NovelProject.java
│   ├── Chapter.java
│   ├── StyleSpanRecord.java
│   ├── ScreenplayProject.java    ← includes customTransitions, customTimesOfDay
│   ├── ScreenplayElement.java
│   ├── ElementType.java          ← Enum with smart formatting logic
│   ├── CharacterEntry.java
│   └── LocationEntry.java
├── persistence/                  ← File I/O; depends on model only
│   ├── ProjectSerializer.java    ← JSON read/write (.fdraft)
│   ├── FdxSerializer.java        ← Final Draft XML read/write (.fdx)
│   ├── PdfExporter.java          ← PDF generation (screenplay)
│   ├── TxtExporter.java          ← Plain text export
│   └── AppSettings.java          ← Singleton: global settings
├── service/                      ← Business logic; no UI
│   ├── AutoSaveService.java      ← JavaFX Timeline-based background saves
│   ├── FileService.java          ← File dialog wrappers (defaults to ~/Documents)
│   └── SmartTypeService.java     ← Auto-complete suggestion engine
└── ui/                           ← JavaFX controllers and panes
    ├── WelcomeController.java    ← Start screen
    ├── MainWindowController.java ← Menu bar, toolbar, window orchestration
    ├── NovelEditorPane.java      ← Novel writing pane (font size, color)
    ├── ScreenplayEditorPane.java ← Screenplay writing pane (page layout)
    ├── CharacterPanel.java       ← Character sidebar
    ├── LocationPanel.java        ← Location sidebar
    ├── SceneNavigatorPanel.java  ← Scene list with Add / Delete actions
    └── ScreenplayToolsPanel.java ← Transitions, time-of-day tools
```

---

## 3. Application Startup Flow

```mermaid
sequenceDiagram
    participant JVM
    participant Main
    participant WelcomeController
    participant MainWindowController
    participant ProjectSerializer

    JVM->>Main: launch()
    Main->>WelcomeController: load welcome.fxml
    WelcomeController-->>User: Show welcome screen

    alt New Project
        User->>WelcomeController: Click "New Novel" or "New Screenplay"
        WelcomeController->>MainWindowController: open with empty project
    else Open Existing
        User->>WelcomeController: Click "Open Project"
        WelcomeController->>ProjectSerializer: load(file, type)
        ProjectSerializer-->>WelcomeController: NovelProject | ScreenplayProject
        WelcomeController->>MainWindowController: open with loaded project
    end

    MainWindowController->>MainWindowController: mount EditorPane + build toolbar
    MainWindowController->>AutoSaveService: start(interval)
    note over MainWindowController: stage.setOnCloseRequest → handleCloseRequest
```

---

## 4. Data Models

```mermaid
classDiagram
    class NovelProject {
        +String title
        +String author
        +int activeChapterIndex
        +List~Chapter~ chapters
        +List~CharacterEntry~ characters
        +List~LocationEntry~ locations
    }

    class Chapter {
        +String title
        +String plainText
        +List~StyleSpanRecord~ styleSpans
    }

    class StyleSpanRecord {
        +int length
        +List~String~ styleClasses
    }

    class ScreenplayProject {
        +String title
        +String author
        +String scriptType
        +List~ScreenplayElement~ elements
        +List~CharacterEntry~ characters
        +List~LocationEntry~ locations
        +List~String~ customTransitions
        +List~String~ customTimesOfDay
    }

    class ScreenplayElement {
        +ElementType type
        +String text
    }

    class ElementType {
        <<enumeration>>
        SCENE_HEADING
        ACTION
        CHARACTER
        DIALOGUE
        PARENTHETICAL
        TRANSITION
        SUBHEADER
        +next() ElementType
        +defaultAfter() ElementType
        +tabAfter() ElementType
        +cssClass() String
        +fdxType() String
        +isUpperCase() boolean
        +displayName() String
    }

    class CharacterEntry {
        +String name
        +String gender
        +String age
        +String description
        +String notes
    }

    class LocationEntry {
        +String name
        +String type
        +String description
        +toSceneHeading(timeOfDay) String
    }

    NovelProject "1" *-- "many" Chapter
    NovelProject "1" *-- "many" CharacterEntry
    NovelProject "1" *-- "many" LocationEntry
    Chapter "1" *-- "many" StyleSpanRecord
    ScreenplayProject "1" *-- "many" ScreenplayElement
    ScreenplayProject "1" *-- "many" CharacterEntry
    ScreenplayProject "1" *-- "many" LocationEntry
    ScreenplayElement --> ElementType
```

---

## 5. Screenplay Element State Machine

Tab and Enter behavior follows Final Draft's documented key logic:

```mermaid
stateDiagram-v2
    [*] --> TRANSITION : New script (FADE IN:)
    TRANSITION --> SCENE_HEADING : Enter / Tab

    SCENE_HEADING --> ACTION : Enter
    SCENE_HEADING --> CHARACTER : Tab

    ACTION --> ACTION : Enter
    ACTION --> CHARACTER : Tab

    CHARACTER --> DIALOGUE : Enter
    CHARACTER --> PARENTHETICAL : Tab

    DIALOGUE --> ACTION : Enter
    DIALOGUE --> CHARACTER : Tab

    PARENTHETICAL --> DIALOGUE : Enter
    PARENTHETICAL --> DIALOGUE : Tab

    SUBHEADER --> ACTION : Enter
    SUBHEADER --> CHARACTER : Tab

    note right of CHARACTER : Auto-uppercase\nBold
    note right of SCENE_HEADING : Auto-uppercase\nBold
    note right of TRANSITION : Auto-uppercase\nRight-aligned
    note right of SUBHEADER : Auto-uppercase\nBold
```

### Key implementation detail — Enter / new paragraph

When Enter is pressed:
1. The key event is **consumed** before RichTextFX processes it.
2. `"\n"` is inserted manually with `isRebuilding = true`.
3. The new paragraph's style is set immediately via `setParagraphStyle()`.
4. `isRebuilding` is set back to `false`.

This prevents RichTextFX from inheriting the previous paragraph's CSS style class (including uppercase enforcement) onto the new paragraph before its type is assigned.

---

## 6. SmartType Auto-Complete Flow

```mermaid
sequenceDiagram
    participant User
    participant ScreenplayEditorPane
    participant SmartTypeService
    participant Popup

    User->>ScreenplayEditorPane: Type in CHARACTER or SCENE_HEADING paragraph
    ScreenplayEditorPane->>SmartTypeService: getSuggestions(type, currentText)
    SmartTypeService-->>ScreenplayEditorPane: List of prefix-matched suggestions

    alt Suggestions found
        ScreenplayEditorPane->>Popup: show(window, x, y)
        note over Popup: Non-focus-stealing Popup + ListView\nfocusTraversable=false\nconsumeAutoHidingEvents=false
        User->>Popup: Click suggestion
        Popup->>ScreenplayEditorPane: applySmartTypeSuggestion(text)
        ScreenplayEditorPane->>SmartTypeService: onElementCompleted(type, text)
    else No suggestions
        ScreenplayEditorPane->>Popup: hide()
    end

    note over SmartTypeService: TreeSet sorted; prefix-matched\nDatabase grows as user types completed elements
```

---

## 7. File Operations & Export

```mermaid
flowchart LR
    subgraph Input
        FDR[".fdraft\n(JSON)"]
        FDX[".fdx\n(Final Draft XML)"]
    end

    subgraph Core
        PS[ProjectSerializer]
        FS2[FdxSerializer]
        NP2[NovelProject]
        SP2[ScreenplayProject]
    end

    subgraph Output
        FDR2[".fdraft\n(JSON)"]
        FDX2[".fdx\n(Final Draft XML)"]
        PDF2[".pdf\n(PDFBox)"]
        TXT2[".txt\n(Plain text)"]
    end

    FDR -->|load| PS
    FDX -->|load| FS2
    PS --> NP2
    PS --> SP2
    FS2 --> SP2

    NP2 -->|save| PS --> FDR2
    SP2 -->|save| PS --> FDR2
    SP2 -->|export| FS2 --> FDX2
    SP2 -->|export| PdfExporter --> PDF2
    NP2 -->|export| TxtExporter --> TXT2
    SP2 -->|export| TxtExporter --> TXT2
```

### Auto-create on first save

`saveCurrentProject()` checks `currentFile == null`. If true, it creates `~/Documents/<title>.fdraft` automatically and updates the title bar. This ensures auto-save works from the moment a project is created, without requiring the user to manually save first.

---

## 8. Auto-Save Service

```mermaid
sequenceDiagram
    participant MainWindowController
    participant AutoSaveService
    participant Timeline
    participant ProjectSerializer

    MainWindowController->>AutoSaveService: start(intervalSeconds)
    AutoSaveService->>Timeline: new KeyFrame(Duration.seconds(n), callback)
    Timeline->>Timeline: setCycleCount(INDEFINITE); play()

    loop Every N seconds (if enabled)
        Timeline->>MainWindowController: saveCurrentProject()
        MainWindowController->>ProjectSerializer: save(project, currentFile)
        note over MainWindowController: If currentFile==null, auto-creates\n~/Documents/<title>.fdraft
    end

    MainWindowController->>AutoSaveService: stop()
    AutoSaveService->>Timeline: stop()
```

`AutoSaveService` uses a JavaFX `Timeline` (not `java.util.Timer` or `ScheduledExecutorService`) so the callback runs on the FX Application Thread — safe to read and write UI state directly.

---

## 9. UI Component Composition

```mermaid
graph TD
    MW[MainWindowController\nmain.fxml\nMenuBar + ToolBar]

    MW --> NE[NovelEditorPane\nChapters + StyleClassedTextArea\nFont size / Color toolbar]
    MW --> SE[ScreenplayEditorPane\nPage layout + StyleClassedTextArea\nStackPane page container]

    NE --> CP1[CharacterPanel]
    NE --> LP1[LocationPanel]

    SE --> SN[SceneNavigatorPanel\nListView + Add/Delete]
    SE --> CP2[CharacterPanel]
    SE --> LP2[LocationPanel]
    SE --> STP[ScreenplayToolsPanel\nTime-of-day + Transitions\n+ Custom for both]

    SE --> RTA2[StyleClassedTextArea\n816×1056px white page\n96px/in margins]

    SN -->|navigate| SE
    SN -->|add scene| SE
    SN -->|delete scene| SE
    CP2 -->|insert name| SE
    LP2 -->|insert heading| SE
    STP -->|insert transition| SE
    STP -->|set time-of-day| SE
```

---

## 10. Close / Save Guard

```mermaid
flowchart TD
    A[User clicks window X] --> B{Show:\nSave before close?}
    B -->|Cancel| C[Consume event\nWindow stays open]
    B -->|No| D[Close window]
    B -->|Yes + currentFile set| E[saveCurrentProject\nClose window]
    B -->|Yes + no file| F[Show Save As dialog]
    F -->|User picks file| E
    F -->|User cancels| C
```

---

## 11. Design Patterns

| Pattern | Where Applied | Purpose |
|---|---|---|
| **Singleton** | `AppSettings.getInstance()` | Global app configuration |
| **MVC** | FXML + Controllers + Models | Separates view layout from logic |
| **Service Layer** | `AutoSaveService`, `FileService`, `SmartTypeService` | Keeps business logic out of controllers |
| **Strategy / Factory** | `ProjectSerializer.load(file, type)` | Polymorphic project loading |
| **Observer** | RichTextFX `plainTextChanges()` | Reactive text processing pipeline |
| **State Machine** | `ElementType.defaultAfter()` + `tabAfter()` | Keyboard-driven element progression |
| **Lazy Init** | All model `getX()` methods | Creates empty lists on demand |
| **Callback / Consumer** | `SceneNavigatorPanel` constructors | Decoupled add/delete/navigate actions |

---

## 12. CSS Theming

Two stylesheets applied to the main scene:

**`app.css`** — global UI theme (dark sidebar, menu bar, toolbar, buttons, smart-type popup)

Key specificity rule: all button overrides use compound class selectors (e.g., `.button.panel-button`) to achieve specificity 2 and reliably beat JavaFX Modena's single-class rules.

**`screenplay.css`** — paragraph-level formatting applied by CSS class per `ElementType` (96px per inch):

| CSS Class | Page Left | Extra indent from 1.5in margin | Right padding | Alignment |
|---|---|---|---|---|
| `.scene-heading` | 1.5in (144px) | 0 | 0 | left, **bold** |
| `.action` | 1.5in (144px) | 0 | 0 | left |
| `.character` | 3.7in → +211px | 211px | 0 | left, **bold** |
| `.dialogue` | 2.5in → +96px | 96px | 144px | left |
| `.parenthetical` | 3.1in → +154px | 154px | 144px | left |
| `.transition` | 1.5in (144px) | 0 | 0 | **right-aligned** |
| `.subheader` | 1.5in (144px) | 0 | 0 | left, **bold** |

The screenplay text area (`StyleClassedTextArea`) is constrained to 816 × 1056px (US Letter at 96dpi) with `setPrefWidth`, `setMinWidth`, `setMaxWidth`. It sits inside a `StackPane` page container on a grey (#e5e7eb) background.

---

## 13. Key Invariants

- `ScreenplayProject.getElements()` always returns a non-null list (lazy init).
- `ScreenplayProject.getCustomTimesOfDay()` and `getCustomTransitions()` always return non-null lists (lazy init).
- `ElementType.isUpperCase()` controls auto-casing at keystroke level; must remain consistent with which element types visually appear uppercase.
- `ElementType.tabAfter()` and `defaultAfter()` encode Final Draft's documented Tab/Enter progression; changes affect user muscle memory.
- `SmartTypeService` database is session-scoped; rebuilt via `rebuildFromProject()` on file open.
- `AppSettings` is in-memory; any setting change must be applied before the next save cycle to take effect.
- `FdxSerializer` maps `SUBHEADER` ↔ FDX `"Shot"` — must be maintained if new element types are added.
- The Enter key handler **must** consume the event and use `isRebuilding = true` when inserting `"\n"` — without this, RichTextFX inherits the previous paragraph's style class onto the new paragraph, causing incorrect auto-uppercase on Action lines.
