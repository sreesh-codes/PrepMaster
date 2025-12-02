package com.adaptivetutor.util;

import com.adaptivetutor.model.User;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class UserCsvStore {

    private static final Path USER_CSV = Paths.get("data", "users.csv");

    private UserCsvStore() {
    }

    public static List<CsvUser> readUsers() {
        List<CsvUser> users = new ArrayList<>();
        if (!Files.exists(USER_CSV)) {
            return users;
        }
        try (BufferedReader reader = Files.newBufferedReader(USER_CSV)) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                String[] parts = trimmed.split(",");
                if (parts.length < 2) {
                    continue;
                }
                String username = parts[0].trim();
                String email = parts[1].trim();
                boolean admin = parts.length > 2 && Boolean.parseBoolean(parts[2].trim());
                if (!username.isEmpty() && !email.isEmpty()) {
                    users.add(new CsvUser(username, email, admin));
                }
            }
        } catch (IOException ex) {
            System.err.println("Failed to read users.csv: " + ex.getMessage());
        }
        return users;
    }

    public static void saveUsers(Collection<User> users) {
        try {
            Path parent = USER_CSV.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(USER_CSV)) {
                writer.write("username,email,isAdmin");
                writer.newLine();
                for (User user : users) {
                    writer.write(user.getUsername() + "," + user.getEmail() + "," + user.isAdmin());
                    writer.newLine();
                }
            }
        } catch (IOException ex) {
            System.err.println("Failed to save users.csv: " + ex.getMessage());
        }
    }

    public record CsvUser(String username, String email, boolean admin) {
    }
}

