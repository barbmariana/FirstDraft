package org.example.model;

public class LocationEntry {

    public static final String INT = "INT";
    public static final String EXT = "EXT";
    public static final String INT_EXT = "INT./EXT";

    private String name;
    private String type;  // INT, EXT, INT./EXT
    private String description;

    public LocationEntry() {}

    public LocationEntry(String name, String type) {
        this.name = name;
        this.type = type;
    }

    public String getName() { return name != null ? name : ""; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type != null ? type : INT; }
    public void setType(String type) { this.type = type; }

    public String getDescription() { return description != null ? description : ""; }
    public void setDescription(String description) { this.description = description; }

    /** Formats this location as a scene heading: "INT. NAME - TIME" */
    public String toSceneHeading(String timeOfDay) {
        String t = timeOfDay != null && !timeOfDay.isBlank() ? timeOfDay : "DAY";
        return getType() + ". " + getName().toUpperCase() + " - " + t;
    }

    @Override
    public String toString() { return getType() + ". " + getName(); }
}
