package com.example.fieldify.model;

public class Notification {
    private long id;
    private long userId;
    private String title;
    private String message;
    private String createdAt;
    private boolean read;

    public Notification(long id, long userId, String title, String message, String createdAt, boolean read) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.message = message;
        this.createdAt = createdAt;
        this.read = read;
    }

    public long getId() { return id; }
    public long getUserId() { return userId; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getCreatedAt() { return createdAt; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}