package com.grocery.dao;

import com.grocery.model.User;
import com.grocery.model.UserRole;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for User entities persisted in CSV format.
 */
public class UserDAO {
    private final File dataFile;
    private final List<User> userCache = new ArrayList<>();

    public UserDAO(String filePath) {
        this.dataFile = new File(filePath);
        ensureFileExists();
        load();
    }

    private void ensureFileExists() {
        if (!dataFile.exists()) {
            File parent = dataFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            seedDefaults();
        }
    }

    private void seedDefaults() {
        userCache.clear();
        userCache.add(new User("admin", "admin123", "Store Manager", UserRole.MANAGER));
        userCache.add(new User("cashier1", "pass123", "T. Nischal", UserRole.CASHIER));
        userCache.add(new User("cashier2", "cashier123", "Counter Staff", UserRole.CASHIER));
        save();
    }

    public synchronized void load() {
        userCache.clear();
        if (!dataFile.exists()) {
            seedDefaults();
            return;
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(dataFile), StandardCharsets.UTF_8))) {
            String line;
            boolean isHeader = true;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                String[] parts = line.split(",", -1);
                if (parts.length >= 4) {
                    String username = parts[0].trim();
                    String password = parts[1].trim();
                    String fullName = parts[2].trim();
                    UserRole role = UserRole.valueOf(parts[3].trim().toUpperCase());
                    userCache.add(new User(username, password, fullName, role));
                }
            }
        } catch (Exception e) {
            System.err.println("Error reading users.csv: " + e.getMessage());
            if (userCache.isEmpty()) seedDefaults();
        }
    }

    public synchronized void save() {
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(dataFile), StandardCharsets.UTF_8))) {
            writer.println("username,password,fullName,role");
            for (User u : userCache) {
                writer.printf("%s,%s,%s,%s%n",
                        u.getUsername(),
                        u.getPassword(),
                        u.getFullName(),
                        u.getRole().name());
            }
        } catch (IOException e) {
            System.err.println("Failed to write users.csv: " + e.getMessage());
        }
    }

    public synchronized List<User> getAllUsers() {
        return new ArrayList<>(userCache);
    }

    public synchronized Optional<User> findByUsername(String username) {
        if (username == null) return Optional.empty();
        return userCache.stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username.trim()))
                .findFirst();
    }

    public synchronized boolean addUser(User user) {
        if (user == null || findByUsername(user.getUsername()).isPresent()) {
            return false;
        }
        userCache.add(user);
        save();
        return true;
    }

    public synchronized boolean deleteUser(String username) {
        if (username == null) return false;
        boolean removed = userCache.removeIf(u -> u.getUsername().equalsIgnoreCase(username.trim()));
        if (removed) {
            save();
        }
        return removed;
    }
}
