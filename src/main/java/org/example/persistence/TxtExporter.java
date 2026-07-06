package org.example.persistence;

import org.example.model.*;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

public class TxtExporter {

    public void export(Object project, File file) throws IOException {
        StringBuilder sb = new StringBuilder();
        if (project instanceof ScreenplayProject sp) {
            exportScreenplay(sp, sb);
        } else if (project instanceof NovelProject np) {
            exportNovel(np, sb);
        }
        Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
    }

    private void exportScreenplay(ScreenplayProject sp, StringBuilder sb) {
        sb.append(sp.getTitle().toUpperCase()).append("\n\n");
        if (!sp.getAuthor().isBlank()) {
            sb.append("Written by ").append(sp.getAuthor()).append("\n\n\n");
        }

        for (ScreenplayElement el : sp.getElements()) {
            String text = el.getText().trim();
            if (text.isEmpty()) continue;

            switch (el.getType()) {
                case SCENE_HEADING  -> sb.append("\n").append(text.toUpperCase()).append("\n\n");
                case ACTION         -> sb.append(wrapText(text, 0, 60)).append("\n\n");
                case CHARACTER      -> sb.append(spaces(37)).append(text.toUpperCase()).append("\n");
                case DIALOGUE       -> sb.append(wrapText(text, 25, 60)).append("\n\n");
                case PARENTHETICAL  -> {
                    String t = text.startsWith("(") ? text : "(" + text + ")";
                    sb.append(spaces(31)).append(t).append("\n");
                }
                case TRANSITION     -> {
                    String t = text.toUpperCase();
                    int pad = Math.max(0, 67 - t.length());
                    sb.append(spaces(pad)).append(t).append("\n\n");
                }
            }
        }
    }

    private void exportNovel(NovelProject np, StringBuilder sb) {
        sb.append(np.getTitle()).append("\n");
        if (!np.getAuthor().isBlank()) sb.append("by ").append(np.getAuthor()).append("\n");
        sb.append("\n\n");

        for (Chapter ch : np.getChapters()) {
            sb.append(ch.getTitle().toUpperCase()).append("\n\n");
            sb.append(ch.getPlainText()).append("\n\n\n");
        }
    }

    private String wrapText(String text, int leftIndent, int maxCol) {
        StringBuilder result = new StringBuilder();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder(spaces(leftIndent));
        int lineLen = leftIndent;
        for (String word : words) {
            if (lineLen + word.length() + 1 > maxCol && lineLen > leftIndent) {
                result.append(line).append("\n");
                line = new StringBuilder(spaces(leftIndent));
                lineLen = leftIndent;
            }
            if (lineLen > leftIndent) { line.append(" "); lineLen++; }
            line.append(word);
            lineLen += word.length();
        }
        if (!line.toString().isBlank()) result.append(line);
        return result.toString();
    }

    private String spaces(int n) {
        return " ".repeat(Math.max(0, n));
    }
}
