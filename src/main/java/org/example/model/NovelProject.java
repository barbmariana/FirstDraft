package org.example.model;

import java.util.ArrayList;
import java.util.List;

public class NovelProject {

    private String title;
    private String author;
    private List<Chapter> chapters;
    private int activeChapterIndex;
    private List<CharacterEntry> characters;
    private List<LocationEntry> locations;

    public NovelProject() {}

    public String getType() { return "NOVEL"; }
    public void setType(String type) {}

    public String getTitle() { return title != null ? title : "Untitled Novel"; }
    public void setTitle(String title) { this.title = title; }

    public String getAuthor() { return author != null ? author : ""; }
    public void setAuthor(String author) { this.author = author; }

    public List<Chapter> getChapters() {
        if (chapters == null) chapters = new ArrayList<>();
        return chapters;
    }
    public void setChapters(List<Chapter> chapters) { this.chapters = chapters; }

    public int getActiveChapterIndex() { return activeChapterIndex; }
    public void setActiveChapterIndex(int v) { this.activeChapterIndex = v; }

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
}
