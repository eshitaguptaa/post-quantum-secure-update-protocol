package com.crypto.pqc.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.crypto.pqc.PQCryptoUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes a plaintext {@code server_manifest.json} describing the update being prepared
 * (version, hash-chain link, algorithms) before encryption — for audit / reviewer verification.
 */
public final class UpdateManifestStorage {

    public static final Path MANIFEST_PATH = Path.of("storage", "server", "server_manifest.json");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private UpdateManifestStorage() {}

    /**
     * Persists manifest next to {@link UpdatePackageStorage#SERVER_PKG_PATH}.
     */
    public static void writeServerManifest(String targetVersion, byte[] linkedPrevHash) throws IOException {
        Files.createDirectories(MANIFEST_PATH.getParent());
        ServerManifest manifest = new ServerManifest();
        manifest.targetVersion = targetVersion;
        manifest.linkedPrevHash = PQCryptoUtils.bytesToHex(linkedPrevHash);
        manifest.signatureAlgorithm = "CRYSTALS-Dilithium3";
        manifest.encryptionAlgorithm = "AES-256-GCM";
        manifest.keyEncapsulation = "CRYSTALS-Kyber768";
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(MANIFEST_PATH.toFile(), manifest);
    }

    public static String pathForLogs() {
        return MANIFEST_PATH.toString().replace('\\', '/');
    }

    /** JSON shape for {@code server_manifest.json}. */
    public static class ServerManifest {
        public String targetVersion;
        public String linkedPrevHash;
        public String signatureAlgorithm;
        public String encryptionAlgorithm;
        public String keyEncapsulation;
    }
}
