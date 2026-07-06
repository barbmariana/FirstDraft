package org.example.persistence;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.example.model.ElementType;
import org.example.model.NovelProject;
import org.example.model.ScreenplayElement;
import org.example.model.ScreenplayProject;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PdfExporter {

    private static final float PW = PDRectangle.LETTER.getWidth();   // 612pt
    private static final float PH = PDRectangle.LETTER.getHeight();  // 792pt
    private static final float ML = 108f;  // 1.5" left margin
    private static final float MR = 72f;   // 1" right margin
    private static final float MT = 72f;   // 1" top margin
    private static final float MB = 72f;   // 1" bottom margin
    private static final float FS = 12f;   // font size
    private static final float LH = 14.4f; // line height (12pt * 1.2)

    // Screenplay column positions
    private static final float X_ACTION     = ML;
    private static final float X_CHARACTER  = 266f;  // ~3.7"
    private static final float X_DIALOGUE   = 180f;  // ~2.5"
    private static final float X_PAREN      = 223f;  // ~3.1"
    private static final float W_DIALOGUE   = 288f;  // ~4" wide
    private static final float W_PAREN      = 252f;
    private static final float W_ACTION     = PW - ML - MR;

    public void export(Object project, File file) throws IOException {
        if (project instanceof ScreenplayProject sp) {
            exportScreenplay(sp, file);
        } else if (project instanceof NovelProject np) {
            exportNovel(np, file);
        }
    }

    private void exportScreenplay(ScreenplayProject sp, File file) throws IOException {
        PDType1Font courier     = new PDType1Font(Standard14Fonts.FontName.COURIER);
        PDType1Font courierBold = new PDType1Font(Standard14Fonts.FontName.COURIER_BOLD);

        try (PDDocument doc = new PDDocument()) {
            // Title page
            PDPage titlePage = new PDPage(PDRectangle.LETTER);
            doc.addPage(titlePage);
            try (PDPageContentStream cs = new PDPageContentStream(doc, titlePage)) {
                float midY = PH / 2f;
                String title = sp.getTitle().toUpperCase();
                float tw = courierBold.getStringWidth(title) / 1000 * FS;
                drawText(cs, courierBold, FS, (PW - tw) / 2, midY + 30, title);
                drawText(cs, courier, FS, ML, midY - 10, "Written by");
                if (!sp.getAuthor().isBlank()) {
                    drawText(cs, courier, FS, ML, midY - 10 - LH, sp.getAuthor());
                }
            }

            // Content pages
            PageState state = new PageState(doc, courier);
            for (ScreenplayElement el : sp.getElements()) {
                String text = el.getText().trim();
                if (text.isEmpty()) continue;

                PDFont font = el.getType() == ElementType.SCENE_HEADING ? courierBold : courier;
                if (el.getType().isUpperCase()) text = text.toUpperCase();

                // Extra spacing before scene headings
                if (el.getType() == ElementType.SCENE_HEADING) state.advanceLine();

                float x = getX(el.getType());
                float w = getW(el.getType());
                List<String> lines = wrapText(text, font, w);

                for (String line : lines) {
                    float xFinal = x;
                    if (el.getType() == ElementType.TRANSITION) {
                        float lw = courier.getStringWidth(line) / 1000 * FS;
                        xFinal = PW - MR - lw;
                    }
                    state.writeLine(doc, font, xFinal, line);
                }

                // Spacing after element
                if (el.getType() == ElementType.SCENE_HEADING ||
                    el.getType() == ElementType.DIALOGUE ||
                    el.getType() == ElementType.TRANSITION ||
                    el.getType() == ElementType.ACTION) {
                    state.advanceLine();
                }
            }
            state.close();
            doc.save(file);
        }
    }

    private void exportNovel(NovelProject np, File file) throws IOException {
        PDType1Font courier     = new PDType1Font(Standard14Fonts.FontName.COURIER);
        PDType1Font courierBold = new PDType1Font(Standard14Fonts.FontName.COURIER_BOLD);

        try (PDDocument doc = new PDDocument()) {
            PageState state = new PageState(doc, courier);
            for (var ch : np.getChapters()) {
                List<String> titleLines = wrapText(ch.getTitle().toUpperCase(), courierBold, W_ACTION);
                for (String l : titleLines) state.writeLine(doc, courierBold, ML, l);
                state.advanceLine();

                if (!ch.getPlainText().isBlank()) {
                    List<String> bodyLines = wrapText(ch.getPlainText(), courier, W_ACTION);
                    for (String l : bodyLines) state.writeLine(doc, courier, ML, l);
                }
                state.advanceLine();
                state.advanceLine();
            }
            state.close();
            doc.save(file);
        }
    }

    private float getX(ElementType type) {
        return switch (type) {
            case CHARACTER   -> X_CHARACTER;
            case DIALOGUE    -> X_DIALOGUE;
            case PARENTHETICAL -> X_PAREN;
            default          -> X_ACTION;
        };
    }

    private float getW(ElementType type) {
        return switch (type) {
            case DIALOGUE    -> W_DIALOGUE;
            case PARENTHETICAL -> W_PAREN;
            default          -> W_ACTION;
        };
    }

    private List<String> wrapText(String text, PDFont font, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        for (String word : words) {
            String test = line.isEmpty() ? word : line + " " + word;
            float w = font.getStringWidth(test) / 1000 * FS;
            if (w > maxWidth && !line.isEmpty()) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (!line.isEmpty()) lines.add(line.toString());
        if (lines.isEmpty()) lines.add("");
        return lines;
    }

    private void drawText(PDPageContentStream cs, PDFont font, float size, float x, float y, String text)
            throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
    }

    /** Tracks current page and Y position across multiple pages. */
    private static class PageState {
        PDDocument doc;
        PDFont defaultFont;
        PDPage page;
        PDPageContentStream cs;
        float y;

        PageState(PDDocument doc, PDFont defaultFont) throws IOException {
            this.doc = doc;
            this.defaultFont = defaultFont;
            newPage();
        }

        void newPage() throws IOException {
            if (cs != null) cs.close();
            page = new PDPage(PDRectangle.LETTER);
            doc.addPage(page);
            cs = new PDPageContentStream(doc, page);
            y = PH - MT;
        }

        void writeLine(PDDocument doc, PDFont font, float x, String text) throws IOException {
            if (y < MB + LH) newPage();
            cs.beginText();
            cs.setFont(font, FS);
            cs.newLineAtOffset(x, y);
            cs.showText(text);
            cs.endText();
            y -= LH;
        }

        void advanceLine() { y -= LH; }

        void close() throws IOException { if (cs != null) cs.close(); }
    }
}
