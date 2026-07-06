package org.example.model;

import java.util.ArrayList;
import java.util.List;

/** Serializable record of a single RichTextFX style span (length + CSS classes). */
public class StyleSpanRecord {

    private int length;
    private List<String> styleClasses;

    public StyleSpanRecord() {}

    public StyleSpanRecord(int length, List<String> styleClasses) {
        this.length = length;
        this.styleClasses = styleClasses;
    }

    public int getLength() { return length; }
    public void setLength(int length) { this.length = length; }

    public List<String> getStyleClasses() {
        return styleClasses != null ? styleClasses : new ArrayList<>();
    }
    public void setStyleClasses(List<String> styleClasses) { this.styleClasses = styleClasses; }
}
