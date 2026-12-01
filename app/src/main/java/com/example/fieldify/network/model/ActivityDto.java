package com.example.fieldify.network.model;

import com.google.gson.annotations.SerializedName;

public class ActivityDto {
    @SerializedName("id")
    private Long id;

    @SerializedName("title")
    private String title;

    @SerializedName("description")
    private String description;

    @SerializedName("timestamp")
    private String timestamp;

    @SerializedName("type")
    private String type;

    public ActivityDto() {}

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getTimestamp() { return timestamp; }
    public String getType() { return type; }
}
