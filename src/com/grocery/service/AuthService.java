package com.grocery.service;

import com.grocery.dao.UserDAO;
import com.grocery.model.User;
import com.grocery.model.UserRole;

import java.util.List;
import java.util.Optional;

/**
 * Service managing user authentication, role checks, and user administration.
 */
public class AuthService {
    private final UserDAO userDAO;
    private User currentUser;

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public synchronized Optional<User> authenticate(String username, String password) {
        Optional<User> userOpt = userDAO.findByUsername(username);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (user.getPassword().equals(password.trim())) {
                this.currentUser = user;
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    public synchronized void logout() {
        this.currentUser = null;
    }

    public synchronized User getCurrentUser() {
        return currentUser;
    }

    public synchronized boolean isManagerLoggedIn() {
        return currentUser != null && currentUser.isManager();
    }

    public synchronized List<User> listAllUsers() {
        return userDAO.getAllUsers();
    }

    /**
     * Creates a new user account. Only managers can perform this.
     */
    public synchronized boolean createUser(String username, String password, String fullName, UserRole role) {
        if (!isManagerLoggedIn()) {
            throw new SecurityException("Access Denied: Only Store Managers can create accounts.");
        }
        User newUser = new User(username, password, fullName, role);
        return userDAO.addUser(newUser);
    }

    /**
     * Deletes a user account.
     * Prevents self-deletion of active manager account.
     */
    public synchronized boolean deleteUser(String username) {
        if (!isManagerLoggedIn()) {
            throw new SecurityException("Access Denied: Only Store Managers can delete accounts.");
        }
        if (currentUser.getUsername().equalsIgnoreCase(username)) {
            throw new IllegalArgumentException("Cannot delete the currently logged-in manager account!");
        }
        return userDAO.deleteUser(username);
    }
}
