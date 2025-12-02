package com.adaptivetutor.util;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class PersistenceManager {

    private PersistenceManager() {
        throw new AssertionError("Utility class should not be instantiated");
    }

    public static void saveObjectToFile(Object obj, String filename) throws IOException {
        if (obj == null) {
            throw new IllegalArgumentException("Object to persist must not be null");
        }
        Path path = resolvePath(filename);
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        try (ObjectOutputStream outputStream =
                     new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(path)))) {
            outputStream.writeObject(obj);
        }
    }

    public static Object loadObjectFromFile(String filename) throws IOException {
        Path path = resolvePath(filename);
        if (!Files.exists(path)) {
            return null;
        }

        try (ObjectInputStream inputStream =
                     new ObjectInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            return inputStream.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException("Failed to deserialize object from file: " + filename, e);
        }
    }

    private static Path resolvePath(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            throw new IllegalArgumentException("Filename must not be null or blank");
        }
        return Paths.get(filename.trim());
    }
}
