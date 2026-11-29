package com.example.fieldify.model;

public class User {
    private long id;
    private String name;
    private String email;
    private String password;
    private String phone;
    private String role;
    private String profileImageUri;
    private boolean verified;

    public User(long id, String name, String email, String password, String phone, String role, boolean verified) {
        this(id, name, email, password, phone, role, null, verified);
    }

    public User(long id, String name, String email, String password, String phone, String role, String profileImageUri, boolean verified) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.phone = phone;
        this.role = role;
        this.profileImageUri = profileImageUri;
        this.verified = verified;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public String getPhone() { return phone; }
    public String getRole() { return role; }
    public String getProfileImageUri() { return profileImageUri; }
    public boolean isVerified() { return verified; }
}