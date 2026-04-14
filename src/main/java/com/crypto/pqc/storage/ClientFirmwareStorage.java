package com.crypto.pqc.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes decrypted, verified firmware bytes to disk after successful installation.
 */
public final class ClientFirmwareStorage {

    public static final Path INSTALLED_FIRMWARE_PATH =
            Path.of("storage", "client", "installed_firmware.bin");

    private ClientFirmwareStorage() {}

    public static void writeInstalledFirmware(byte[] firmware) throws IOException {
        Files.createDirectories(INSTALLED_FIRMWARE_PATH.getParent());
        Files.write(INSTALLED_FIRMWARE_PATH, firmware);
    }

    public static String pathForLogs() {
        return INSTALLED_FIRMWARE_PATH.toString().replace('\\', '/');
    }
}
