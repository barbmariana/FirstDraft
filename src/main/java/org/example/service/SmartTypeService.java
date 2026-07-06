package org.example.service;

import org.example.model.ElementType;
import org.example.model.ScreenplayElement;
import org.example.model.ScreenplayProject;

import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Tracks character names and scene locations for SmartType auto-complete. */
public class SmartTypeService {

    private final TreeSet<String> characterNames = new TreeSet<>();
    private final TreeSet<String> locations = new TreeSet<>();

    /** Call when a paragraph is committed (Enter pressed) to grow the database. */
    public void onElementCompleted(ElementType type, String text) {
        if (text == null || text.isBlank()) return;
        String upper = text.trim().toUpperCase();
        if (type == ElementType.CHARACTER) {
            characterNames.add(upper);
        } else if (type == ElementType.SCENE_HEADING) {
            if (upper.startsWith("INT.") || upper.startsWith("EXT.") ||
                upper.startsWith("INT./EXT.") || upper.startsWith("EXT./INT.")) {
                locations.add(upper);
            }
        }
    }

    /** Returns matching suggestions for the current paragraph text. */
    public List<String> getSuggestions(ElementType type, String currentText) {
        if (currentText == null || currentText.isBlank()) return Collections.emptyList();
        String upper = currentText.trim().toUpperCase();
        TreeSet<String> source = type == ElementType.CHARACTER ? characterNames : locations;
        return source.stream()
                .filter(s -> s.startsWith(upper) && !s.equals(upper))
                .limit(6)
                .collect(Collectors.toList());
    }

    /** Rebuilds the database from a loaded project. */
    public void rebuildFromProject(ScreenplayProject project) {
        characterNames.clear();
        locations.clear();
        for (ScreenplayElement el : project.getElements()) {
            onElementCompleted(el.getType(), el.getText());
        }
    }

    public void clear() {
        characterNames.clear();
        locations.clear();
    }
}
