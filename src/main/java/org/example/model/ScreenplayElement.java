package org.example.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class ScreenplayElement {

    private ElementType type;
    private String text;

    public ScreenplayElement() {}

    @JsonCreator
    public ScreenplayElement(@JsonProperty("type") ElementType type,
                             @JsonProperty("text") String text) {
        this.type = type;
        this.text = text;
    }

    public ElementType getType() { return type; }
    public void setType(ElementType type) { this.type = type; }
    public String getText() { return text != null ? text : ""; }
    public void setText(String text) { this.text = text; }
}
