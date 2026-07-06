# FirstDraft — Product Specification

**Version:** 1.0-SNAPSHOT  
**Platform:** Desktop (Windows / macOS / Linux)  
**Runtime:** Java 21 + JavaFX 21.0.2  
**Build:** Maven

---

## 1. Purpose

FirstDraft is a professional desktop writing application for creative writers working in two formats: **novels** (chapter-based long-form prose) and **screenplays** (industry-standard formatted scripts). It covers the full writing workflow from first draft to export, with smart formatting assistance inspired by Final Draft.

---

## 2. Project Types

| Type | Format | File Extension |
|---|---|---|
| Novel | Chapter-based rich text | `.fdraft` (JSON) |
| Screenplay | Element-based formatted script | `.fdraft` (JSON) or `.fdx` (Final Draft XML) |

### 2.1 Screenplay Script Subtypes
- Feature Film
- TV — One Hour
- TV — Sitcom
- Stage Play

---

## 3. Features

### 3.1 Dual Writing Modes

**Novel Mode**
- Unlimited chapters with individual titles
- Chapter navigator panel (sidebar)
- Rich text inline formatting: Bold, Italic, Underline
- Font size selection (10–24pt) applied to selected text
- Text color presets: Red, Blue, Green, Yellow, Purple, Gray
- Character & Location reference sidebars

**Screenplay Mode**
- Industry-standard element types (see §3.2)
- Smart keyboard navigation (Tab / Enter progression)
- Auto-uppercase for headings, characters, and transitions
- Scene navigator panel (sidebar) — lists all scene headings, supports Add and Delete
- SmartType auto-complete for character names and scene headings
- Character & Location reference sidebars
- Custom transitions support
- Custom time-of-day support (stored per project)
- Visual page layout: white page (816 × 1056px) on grey background, matching US Letter

### 3.2 Screenplay Element Types

| Element | CSS Class | Auto-uppercase | Enter → Next | Tab → Next |
|---|---|---|---|---|
| Scene Heading | `scene-heading` | Yes | Action | Character |
| Action | `action` | No | Action | Character |
| Character | `character` | Yes | Dialogue | Parenthetical |
| Dialogue | `dialogue` | No | Action | Character |
| Parenthetical | `parenthetical` | No | Dialogue | Dialogue |
| Transition | `transition` | Yes | Scene Heading | Scene Heading |
| Subheader | `subheader` | Yes | Action | Character |

Final Draft XML mapping: `SUBHEADER` → `Shot`; all others use identical names.

### 3.3 Smart Keyboard Navigation (Screenplay)

Tab and Enter follow Final Draft's documented behavior:

- **Tab:** Jumps to the contextually logical next element type (`ElementType.tabAfter()`). Never blocks the user; does not insert a literal tab character.
- **Enter:** Creates a new paragraph with the logical successor type (`ElementType.defaultAfter()`). New paragraph type is set before any text-change handlers fire, preventing uppercase style inheritance.
- **SmartType popup:** Non-focus-stealing `Popup` + `ListView` (not a `ContextMenu`) appears when typing in `CHARACTER` or `SCENE_HEADING` paragraphs. Shows prefix-matched suggestions from the session database. Pressing Escape or clicking away dismisses it without blocking the cursor.

### 3.4 File Operations

| Operation | Format | Notes |
|---|---|---|
| New Project | — | Opens Welcome screen, choose type |
| Open | `.fdraft`, `.fdx` | Defaults to Documents folder |
| Save | `.fdraft` | Native JSON format; defaults to Documents folder |
| Save As | `.fdraft`, `.fdx` | Choose format in dialog; defaults to Documents folder |
| Export PDF | `.pdf` | Screenplay-formatted; industry-standard margins |
| Export TXT | `.txt` | Plain text with structural spacing |

File dialogs default to `~/Documents`. Cancelling the "Save before close?" dialog keeps the window open (does not close the project).

### 3.5 Auto-Save

- Configurable on/off (default: **on**).
- Configurable interval (default: **60 seconds**).
- Runs on the JavaFX Application Thread via a `Timeline` (safe to read UI state).
- If no file has been saved yet, auto-save automatically creates `~/Documents/<title>.fdraft` and updates the title bar.
- Settings persisted in `AppSettings` singleton.

### 3.6 Character Management

Fields per character:
- Name (required)
- Gender
- Age
- Description
- Notes

Actions: Add, Remove, Info, quick-insert name into editor.

### 3.7 Location Management

Fields per location:
- Name (required)
- Type: `INT` | `EXT` | `INT./EXT.`
- Notes

Method `toSceneHeading(timeOfDay)` generates formatted scene heading text (e.g., `INT. LIVING ROOM - DAY`).

### 3.8 Time of Day & Transitions (Screenplay)

**Time of Day** defaults: DAY, NIGHT, DAWN, DUSK, CONTINUOUS, LATER, MOMENTS LATER, SAME TIME.  
Custom times can be added via `+ Custom` and are stored in the project (persisted to `.fdraft`).

**Transitions** defaults: FADE IN:, FADE OUT., CUT TO:, DISSOLVE TO:, SMASH CUT TO:, MATCH CUT TO:, WIPE TO:, and more.  
Custom transitions can be added via `+ Custom` and are stored in the project.

### 3.9 Scene Navigator

The Scenes sidebar tab lists all scene headings by number. Actions:
- **Click scene** — navigates the text area to that paragraph
- **+ Scene** — appends a blank Scene Heading at the end of the script
- **Delete** — removes the selected scene heading (with confirmation dialog)

---

## 4. File Formats

### 4.1 `.fdraft` (Native)

JSON produced by Jackson `ObjectMapper`. Structure:

**Novel:**
```json
{
  "type": "NOVEL",
  "title": "...",
  "author": "...",
  "chapters": [
    {
      "title": "Chapter 1",
      "plainText": "...",
      "styleSpans": [
        { "length": 10, "styleClasses": ["bold"] }
      ]
    }
  ],
  "characters": [...],
  "locations": [...]
}
```

**Screenplay:**
```json
{
  "type": "SCREENPLAY",
  "title": "...",
  "author": "...",
  "scriptType": "Feature Film",
  "elements": [
    { "type": "SCENE_HEADING", "text": "INT. OFFICE - DAY" },
    { "type": "ACTION", "text": "A man enters." }
  ],
  "characters": [...],
  "locations": [...],
  "customTransitions": ["SMASH CUT TO:"],
  "customTimesOfDay": ["MAGIC HOUR"]
}
```

### 4.2 `.fdx` (Final Draft XML)

Produced by `FdxSerializer`. Compatible with Final Draft 12+. Each `ScreenplayElement` maps to a `<Paragraph Type="..."><Text>...</Text></Paragraph>` node. `SUBHEADER` maps to FDX type `Shot`.

### 4.3 PDF Export

Produced by Apache PDFBox 3.0.1. Screenplay formatting rules:
- Page size: Letter (8.5" × 11")
- Font: Courier 12pt (72pt per inch for PDF)
- Left margin: 1.5" (108pt), Right margin: 1.0" (72pt)
- Element indents: character 3.7", dialogue 2.5"–6.5", parenthetical 3.1"

### 4.4 TXT Export

Plain text with structural spacing preserved between elements.

---

## 5. UI Layout

### 5.1 Welcome Screen (`welcome.fxml`)

- Application branding / title
- Two entry points: **New Novel** / **New Screenplay** (with script type selector)
- Open existing project button

### 5.2 Main Window (`main.fxml`)

```
┌─────────────────────────────────────────────────────────────┐
│  Menu Bar: File | Edit | Format                             │
├─────────────────────────────────────────────────────────────┤
│  Toolbar: Undo Redo | Cut Copy Paste | B I U | Size | Color │
│           (Novel)   or   Undo Redo | Save | Scene Heading   │
│           Action | Character | ... (Screenplay)             │
├─────────────────────────────────────────────────────────────┤
│  Element bar: "Element: Scene Heading"  (screenplay only)   │
├──────────────┬──────────────────────────────────────────────┤
│  Sidebar     │                                              │
│  (320px)     │   Grey background                            │
│              │   ┌─────────────────────────┐               │
│  Scenes tab  │   │  White page (816×1056)  │               │
│  Characters  │   │  Courier 12pt           │               │
│  Locations   │   │  Left margin: 1.5in     │               │
│  Tools       │   │  Right margin: 1.0in    │               │
│  (screenplay)│   └─────────────────────────┘               │
│              │                                              │
│  Chapters    │   (Scrollable page container)               │
│  Characters  │                                              │
│  Locations   │                                              │
│  (novel)     │                                              │
└──────────────┴──────────────────────────────────────────────┘
│ Status Bar: Auto-save status | Word count (novel)           │
└─────────────────────────────────────────────────────────────┘
```

### 5.3 Menu Structure

**File**
- New Project (Ctrl+N)
- Open… (Ctrl+O)
- Save (Ctrl+S)
- Save As… (Ctrl+Shift+S)
- Export PDF…
- Export TXT…
- Auto-Save (CheckMenuItem)
- Set Auto-Save Interval…

**Edit**
- Undo (Ctrl+Z) / Redo (Ctrl+Y)
- Cut / Copy / Paste

**Format** *(dynamic by project type)*
- Novel: Bold (Ctrl+B), Italic (Ctrl+I), Underline (Ctrl+U)
- Screenplay: Scene Heading, Action, Character, Dialogue, Parenthetical, Transition, Subheader

### 5.4 Toolbar

**Novel mode:** Undo, Redo, | Cut, Copy, Paste, | B (Bold), I (Italic), U (Underline), | Size ComboBox (10–24pt), Color MenuButton  
**Screenplay mode:** Undo, Redo, | Save, | ToggleButton per ElementType (mutually exclusive group)

### 5.5 Close Behaviour

On window close: confirmation dialog (Yes / No / Cancel).  
- **Yes:** saves (opens Save As dialog if unsaved); if the dialog is cancelled, the window stays open.  
- **No:** closes without saving.  
- **Cancel:** closes the dialog, window stays open.

---

## 6. Settings

Managed by `AppSettings` (singleton, in-memory):

| Setting | Type | Default |
|---|---|---|
| `autoSaveEnabled` | boolean | true |
| `autoSaveIntervalSeconds` | int | 60 |

---

## 7. Build & Run

**Requirements:** JDK 21, Maven 3.8+

```bash
# Run the application
mvn javafx:run

# Compile only
mvn compile
```

**Key Maven coordinates:**
- `groupId`: `org.example`
- `artifactId`: `FirstDraft`
- `version`: `1.0-SNAPSHOT`
- `mainClass`: `org.example.Main`

---

## 8. Dependencies

| Library | Version | Purpose |
|---|---|---|
| JavaFX Controls | 21.0.2 | Desktop UI framework |
| JavaFX FXML | 21.0.2 | Declarative UI layout |
| RichTextFX | 0.11.2 | Styled text editor widget |
| Jackson Databind | 2.16.1 | JSON serialization (`.fdraft`) |
| Apache PDFBox | 3.0.1 | PDF export |

---

## 9. Constraints & Known Limitations

- Test suite is not yet implemented (`src/test/` directory is empty).
- `AppSettings` is in-memory only; settings are not persisted to disk between sessions.
- SmartType database is session-scoped; rebuilt from the loaded project on open, not independently persisted.
- No spell-check or grammar features.
- PDF export is screenplay-only; novel PDF export is not implemented.
- Font size and text color (novel mode) are applied as CSS style classes to text spans; the font size ComboBox applies to selected text only.
- Text color uses preset classes only; no arbitrary color picker.
