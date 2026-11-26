package com.grocery.model;

/**
 * Models a system user (Cashier or Manager) demonstrating Encapsulation.
 */
public class User {
    private String username;
    private String password;
    private String fullName;
    private UserRole role;

    public User(String username, String password, String fullName, UserRole role) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be empty");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }
        this.username = username.trim();
        this.password = password.trim();
        this.fullName = fullName != null ? fullName.trim() : username;
        this.role = role != null ? role : UserRole.CASHIER;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }
        this.password = password.trim();
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName != null ? fullName.trim() : this.username;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        if (role == null) {
            throw new IllegalArgumentException("Role cannot be null");
        }
        this.role = role;
    }

    public boolean isManager() {
        return this.role == UserRole.MANAGER;
    }

    @Override
    public String toString() {
        return fullName + " (" + role + ")";
    }
}
