package com.travel.model;

/** 
 * Shows Abstraction and Encapsulation.
 * Base class for all users in the system.
 */
public abstract class User {
    private int id;
    private String name;
    private String email;
    private String passwordHash;
    private Role role;
    private boolean active = true;

    public User() {}
    public User(int id, String name, String email, String passwordHash, Role role) {
        this.id = id; 
        this.name = name; 
        this.email = email; 
        this.passwordHash = passwordHash; 
        this.role = role;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return "User{id=" + id + ", name='" + name + "', role=" + role + "}";
    }
}
