package org.example.model;

public class CharacterEntry {

    private String name;
    private String gender;
    private String age;
    private String description;
    private String notes;

    public CharacterEntry() {}

    public CharacterEntry(String name) { this.name = name; }

    public String getName() { return name != null ? name : ""; }
    public void setName(String name) { this.name = name; }

    public String getGender() { return gender != null ? gender : ""; }
    public void setGender(String gender) { this.gender = gender; }

    public String getAge() { return age != null ? age : ""; }
    public void setAge(String age) { this.age = age; }

    public String getDescription() { return description != null ? description : ""; }
    public void setDescription(String description) { this.description = description; }

    public String getNotes() { return notes != null ? notes : ""; }
    public void setNotes(String notes) { this.notes = notes; }

    @Override
    public String toString() { return getName(); }
}
