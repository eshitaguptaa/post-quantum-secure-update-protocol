package com.crypto.pqc.storage;

import com.crypto.pqc.UpdatePackage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persists {@link UpdatePackage} to disk (Java serialization) for data-at-rest verification.
 */
public final class UpdatePackageStorage {

    public static final Path SERVER_PKG_PATH = Path.of("storage", "server", "latest_update.pkg");

    private UpdatePackageStorage() {}

    public static void save(UpdatePackage pkg) throws IOException {
        Files.createDirectories(SERVER_PKG_PATH.getParent());
        try (ObjectOutputStream oos = new ObjectOutputStream(
                Files.newOutputStream(SERVER_PKG_PATH))) {
            oos.writeObject(pkg);
        }
    }

    public static UpdatePackage load() throws IOException, ClassNotFoundException {
        if (!Files.isRegularFile(SERVER_PKG_PATH)) {
            throw new IOException("Update package file not found: " + SERVER_PKG_PATH.toAbsolutePath());
        }
        try (ObjectInputStream ois = new ObjectInputStream(
                Files.newInputStream(SERVER_PKG_PATH))) {
            return (UpdatePackage) ois.readObject();
        }
    }

    public static String pathForLogs() {
        return SERVER_PKG_PATH.toString().replace('\\', '/');
    }
}
