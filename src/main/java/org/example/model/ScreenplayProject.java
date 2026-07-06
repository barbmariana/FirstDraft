package org.example.model;

import java.util.ArrayList;
import java.util.List;

public class ScreenplayProject {

    private String title;
    private String author;
    private String scriptType;
    private List<ScreenplayElement> elements;
    private List<CharacterEntry> characters;
    private List<LocationEntry> locations;
    private List<String> customTransitions;
    private List<String> customTimesOfDay;

    public ScreenplayProject() {}

    public String getType() { return "SCREENPLAY"; }
    public void setType(String type) {}

    public String getTitle() { return title != null ? title : "Untitled Screenplay"; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author != null ? author : ""; }
    public void setAuthor(String author) { this.author = author; }

    public String getScriptType() { return scriptType != null ? scriptType : "Feature Film"; }
    public void setScriptType(String scriptType) { this.scriptType = scriptType; }

    public List<ScreenplayElement> getElements() {
        if (elements == null) elements = new ArrayList<>();
        return elements;
    }
    public void setElements(List<ScreenplayElement> elements) { this.elements = elements; }

    public List<CharacterEntry> getCharacters() {
        if (characters == null) characters = new ArrayList<>();
        return characters;
    }
    public void setCharacters(List<CharacterEntry> characters) { this.characters = characters; }

    public List<LocationEntry> getLocations() {
        if (locations == null) locations = new ArrayList<>();
        return locations;
    }
    public void setLocations(List<LocationEntry> locations) { this.locations = locations; }

    public List<String> getCustomTransitions() {
        if (customTransitions == null) customTransitions = new ArrayList<>();
        return customTransitions;
    }
    public void setCustomTransitions(List<String> customTransitions) {
        this.customTransitions = customTransitions;
    }

    public List<String> getCustomTimesOfDay() {
        if (customTimesOfDay == null) customTimesOfDay = new ArrayList<>();
        return customTimesOfDay;
    }
    public void setCustomTimesOfDay(List<String> customTimesOfDay) {
        this.customTimesOfDay = customTimesOfDay;
    }
}
