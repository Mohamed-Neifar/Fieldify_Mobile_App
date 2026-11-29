package com.example.fieldify.model;

public class Sport {
    private long id;
    private String name;
    private String icon;

    public Sport(long id, String name, String icon) {
        this.id = id;
        this.name = name;
        this.icon = icon;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getIcon() { return icon; }
}