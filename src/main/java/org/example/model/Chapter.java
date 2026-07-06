package org.example.model;

import java.util.ArrayList;
import java.util.List;

public class Chapter {

    private String title;
    private String plainText;
    private List<StyleSpanRecord> styleSpans;

    public Chapter() {}

    public Chapter(String title, String plainText, List<StyleSpanRecord> styleSpans) {
        this.title = title;
        this.plainText = plainText;
        this.styleSpans = styleSpans;
    }

    public String getTitle() { return title != null ? title : ""; }
    public void setTitle(String title) { this.title = title; }

    public String getPlainText() { return plainText != null ? plainText : ""; }
    public void setPlainText(String plainText) { this.plainText = plainText; }

    public List<StyleSpanRecord> getStyleSpans() {
        return styleSpans != null ? styleSpans : new ArrayList<>();
    }
    public void setStyleSpans(List<StyleSpanRecord> styleSpans) { this.styleSpans = styleSpans; }

    @Override
    public String toString() { return getTitle(); }
}
