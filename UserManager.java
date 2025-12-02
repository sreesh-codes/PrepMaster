package com.adaptivetutor.service;

import com.adaptivetutor.model.SessionSummary;
import com.adaptivetutor.model.User;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class UserManager {

    private final Map<String, User> users = new HashMap<>();
    private Path binaryStorePath = Paths.get("data", "users.dat");
    private boolean autoPersist = false;

    public synchronized void configurePersistence(Path binaryPath, boolean autoPersist) {
        if (binaryPath != null) {
            this.binaryStorePath = binaryPath;
        }
        this.autoPersist = autoPersist;
    }

    public synchronized void persistNow() {
        if (binaryStorePath == null) {
            return;
        }
        try {
            saveUsersToFile(binaryStorePath.toString());
        } catch (IOException e) {
            System.err.println("Failed to persist users: " + e.getMessage());
        }
    }

    private void persistIfNeeded() {
        if (autoPersist) {
            persistNow();
        }
    }

    public synchronized User registerUser(String username, String email) {
        String sanitizedUsername = sanitizeUsername(username);
        String normalizedUsername = sanitizedUsername.toLowerCase();
        String sanitizedEmail = sanitizeEmail(email);
        boolean shouldBeAdmin = "admin".equalsIgnoreCase(sanitizedUsername);

        User existing = users.get(normalizedUsername);
        if (existing != null) {
            if (!existing.getEmail().equals(sanitizedEmail)) {
                existing.setEmail(sanitizedEmail);
            }
            existing.setAdmin(existing.isAdmin() || shouldBeAdmin);
            persistIfNeeded();
            return existing;
        }

        User newUser = new User(sanitizedUsername, sanitizedEmail);
        newUser.setAdmin(shouldBeAdmin);
        users.put(normalizedUsername, newUser);
        persistIfNeeded();
        return newUser;
    }

    public synchronized User findUser(String username) {
        if (username == null) {
            return null;
        }
        String trimmed = username.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return users.get(trimmed.toLowerCase());
    }

    public synchronized List<User> getAllUsers() {
        return new ArrayList<>(users.values());
    }

    public synchronized void resetUserProgress(User user) {
        if (user == null) {
            return;
        }
        user.setPerformanceData(new HashMap<>());
        user.setSessionHistory(new ArrayList<>());
        persistIfNeeded();
    }

    public synchronized boolean isEmpty() {
        return users.isEmpty();
    }

    public synchronized void clear() {
        users.clear();
        persistIfNeeded();
    }

    public synchronized void saveUsersToFile(String filename) throws IOException {
        Path path = Paths.get(filename);
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        List<UserRecord> records = new ArrayList<>();
        for (User user : users.values()) {
            records.add(UserRecord.fromUser(user));
        }

        try (ObjectOutputStream outputStream =
                     new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(path)))) {
            outputStream.writeObject(records);
        }
    }

    public synchronized void loadUsersFromFile(String filename) throws IOException {
        Path path = Paths.get(filename);
        if (!Files.exists(path)) {
            users.clear();
            return;
        }

        try (ObjectInputStream inputStream =
                     new ObjectInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            Object data = inputStream.readObject();
            if (!(data instanceof List<?> rawList)) {
                throw new IOException("Unexpected data format in users file.");
            }

            Map<String, User> loaded = new HashMap<>();
            for (Object item : rawList) {
                if (item instanceof UserRecord record) {
                    User user = record.toUser();
                    if (user != null) {
                        loaded.put(user.getUsername().trim().toLowerCase(), user);
                    }
                }
            }

            users.clear();
            users.putAll(loaded);
        } catch (ClassNotFoundException e) {
            throw new IOException("Failed to deserialize users data.", e);
        }
    }

    private String sanitizeUsername(String username) {
        Objects.requireNonNull(username, "Username must not be null");
        String trimmed = username.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Username must not be blank");
        }
        return trimmed;
    }

    private String sanitizeEmail(String email) {
        Objects.requireNonNull(email, "Email must not be null");
        String trimmed = email.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Email must not be blank");
        }
        int atIndex = trimmed.indexOf('@');
        if (atIndex <= 0 || atIndex == trimmed.length() - 1 || trimmed.indexOf('@', atIndex + 1) != -1) {
            throw new IllegalArgumentException("Email must contain a single '@' with characters on both sides.");
        }
        return trimmed;
    }

    private static final class UserRecord implements Serializable {
        private static final long serialVersionUID = 1L;

        private String userId;
        private String username;
        private String email;
        private Map<String, List<Double>> performanceData;
        private List<SessionSummary> sessionHistory;
        private boolean admin;

        static UserRecord fromUser(User user) {
            UserRecord record = new UserRecord();
            record.userId = user.getUserId();
            record.username = user.getUsername();
            record.email = user.getEmail();
            record.performanceData = deepCopyPerformanceData(user.getPerformanceData());
            record.sessionHistory = copySessionHistory(user.getSessionHistory());
            record.admin = user.isAdmin();
            return record;
        }

        User toUser() {
            if (username == null || username.isBlank() || email == null) {
                return null;
            }
            User user = new User(username.trim(), email.trim());
            user.setUserId(userId);
            user.setPerformanceData(performanceData);
            user.setSessionHistory(sessionHistory);
            user.setAdmin(admin);
            return user;
        }

        private static Map<String, List<Double>> deepCopyPerformanceData(Map<String, List<Double>> source) {
            if (source == null) {
                return new HashMap<>();
            }
            Map<String, List<Double>> copy = new HashMap<>();
            for (Map.Entry<String, List<Double>> entry : source.entrySet()) {
                List<Double> values = entry.getValue();
                if (values == null) {
                    continue;
                }
                copy.put(entry.getKey(), new ArrayList<>(values));
            }
            return copy;
        }

        private static List<SessionSummary> copySessionHistory(List<SessionSummary> source) {
            if (source == null) {
                return new ArrayList<>();
            }
            return new ArrayList<>(source);
        }
    }
}

