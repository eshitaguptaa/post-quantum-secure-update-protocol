package com.crypto.pqc;

import com.crypto.pqc.state.DeviceState;
import com.crypto.pqc.state.DeviceStateManager;
import com.crypto.pqc.storage.ClientFirmwareStorage;
import com.crypto.pqc.storage.UpdatePackageStorage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.security.KeyPair;
import java.security.PublicKey;
import java.util.List;
import javax.crypto.SecretKey;

/**
 * Client Device (Target)
 * Implements the client workflow:
 * 1. Decapsulate: Decapsulate AES key using Kyber
 * 2. Decrypt: Decrypt payload using AES-256-GCM
 * 3. Verify: Verify Dilithium signature
 * 4. Verify Hash-Chain: Check rollback protection
 * 5. Install: Install update if all checks pass
 * <p>
 * Device hash/version state persists to {@code device_state.json}. Update packages are read from
 * {@code storage/server/latest_update.pkg}; verified firmware is written to
 * {@code storage/client/installed_firmware.bin}.
 */
public class ClientDevice {

    private final KeyPair kyberKeyPair;
    private final PublicKey serverDilithiumPublicKey;
    private byte[] storedHash;
    private String currentVersion;
    private final DeviceStateManager deviceStateManager;

    /**
     * Initialize the Client Device with default v1.0 state if no persisted file exists.
     *
     * @param serverDilithiumPublicKey Pre-configured server public key
     * @param initialHash            SHA-3 hash of v1.0 firmware used when creating new state
     */
    public ClientDevice(PublicKey serverDilithiumPublicKey, byte[] initialHash) throws Exception {
        this(serverDilithiumPublicKey, initialHash, "1.0");
    }

    /**
     * Initialize the Client Device. If {@code device_state.json} exists, loads {@code storedHash}
     * and {@code currentVersion}. Otherwise initializes with the given defaults and saves.
     */
    public ClientDevice(PublicKey serverDilithiumPublicKey, byte[] defaultHashIfMissing, String defaultVersionIfMissing)
            throws Exception {
        this.kyberKeyPair = PQCryptoUtils.generateKyberKeyPair();
        this.serverDilithiumPublicKey = serverDilithiumPublicKey;
        this.deviceStateManager = new DeviceStateManager();

        if (deviceStateManager.exists()) {
            DeviceState s = deviceStateManager.load();
            this.currentVersion = s.currentVersion;
            this.storedHash = java.util.Arrays.copyOf(s.storedHash, s.storedHash.length);
            System.out.println("[CLIENT] Restored device state from " + DeviceStateManager.STATE_FILE.toAbsolutePath());
            System.out.println("[CLIENT] Persisted version: " + currentVersion + ", hash: "
                    + PQCryptoUtils.bytesToHex(storedHash).substring(0, Math.min(16, PQCryptoUtils.bytesToHex(storedHash).length())) + "...");
        } else {
            this.currentVersion = defaultVersionIfMissing;
            this.storedHash = java.util.Arrays.copyOf(defaultHashIfMissing, defaultHashIfMissing.length);
            deviceStateManager.save(new DeviceState(currentVersion, java.util.Arrays.copyOf(storedHash, storedHash.length)));
            System.out.println("[CLIENT] New device state written to " + DeviceStateManager.STATE_FILE.toAbsolutePath());
            System.out.println("[CLIENT] Initial hash: " + PQCryptoUtils.bytesToHex(storedHash).substring(0, Math.min(16, PQCryptoUtils.bytesToHex(storedHash).length())) + "...");
        }
        System.out.println("[CLIENT] Kyber key pair generated");
        System.out.println("[CLIENT] Server public key configured");
    }

    public PublicKey getKyberPublicKey() {
        return kyberKeyPair.getPublic();
    }

    public byte[] getStoredHash() {
        return java.util.Arrays.copyOf(storedHash, storedHash.length);
    }

    public String getCurrentVersion() {
        return currentVersion;
    }

    public UpdateProcessReport processUpdateWithReport(List<String> consoleLogs) {
        return processUpdateWithReport(null, consoleLogs);
    }

    public UpdateProcessReport processUpdateWithReport(UpdatePackage updatePackageIgnored) {
        return processUpdateWithReport(updatePackageIgnored, null);
    }

    /**
     * Process an update package and return a detailed report. The package is always read from
     * {@code ./storage/server/latest_update.pkg} (the in-memory parameter is ignored so data-at-rest path is used).
     */
    public UpdateProcessReport processUpdateWithReport(UpdatePackage updatePackageIgnored, List<String> consoleLogs) {
        UpdateProcessReport report = new UpdateProcessReport();
        report.steps.add(new StepResult("Kyber Key Decapsulation", "pending", null));
        report.steps.add(new StepResult("AES-256 Payload Decryption", "pending", null));
        report.steps.add(new StepResult("Dilithium Signature Verification", "pending", null));
        report.steps.add(new StepResult("SHA-3 Hash Chain Validation (Rollback Check)", "pending", null));

        UpdatePackage updatePackage;
        try {
            updatePackage = UpdatePackageStorage.load();
        } catch (Exception e) {
            if (consoleLogs != null) {
                consoleLogs.add("[DISK] Failed to read update package from ./" + UpdatePackageStorage.pathForLogs()
                        + " — " + e.getMessage());
            }
            report.steps.get(0).status = "failed";
            report.steps.get(0).message = e.getMessage();
            report.success = false;
            report.errorMessage = "No update package on disk: " + e.getMessage();
            return report;
        }

        try {
            if (consoleLogs != null) {
                consoleLogs.add("[CLIENT] Processing update package (steps: KYBER decapsulate → AES-GCM decrypt → DILITHIUM verify → SHA3 hash-chain)");
                consoleLogs.add("[DISK] Loaded encrypted update from ./" + UpdatePackageStorage.pathForLogs());
            }

            // Step 1: Decapsulate
            if (consoleLogs != null) {
                String encHex = PQCryptoUtils.bytesToHex(updatePackage.getEncapsulatedKey());
                consoleLogs.add("[KYBER-768] Decapsulating shared secret... Encapsulated input snippet: 0x" + encHex.substring(0, Math.min(32, encHex.length())) + "...");
            }
            byte[] decapsulatedKeyBytes = PQCryptoUtils.decapsulateKyber(
                    kyberKeyPair,
                    updatePackage.getEncapsulatedKey()
            );
            SecretKey aesKey = PQCryptoUtils.createAESKey(decapsulatedKeyBytes);
            report.steps.get(0).status = "success";
            if (consoleLogs != null) {
                String keyHex = PQCryptoUtils.bytesToHex(decapsulatedKeyBytes);
                consoleLogs.add("[KYBER-768] Decapsulation OK. Derived key snippet: 0x" + keyHex.substring(0, Math.min(32, keyHex.length())) + "...");
            }

            // Step 2: Decrypt
            if (consoleLogs != null) {
                consoleLogs.add("[AES-256-GCM] Decrypting payload... Ciphertext length: " + updatePackage.getEncryptedPayload().length + " bytes, IV length: " + updatePackage.getIv().length + " bytes");
            }
            PQCryptoUtils.EncryptedData encryptedData = new PQCryptoUtils.EncryptedData(
                    updatePackage.getEncryptedPayload(),
                    updatePackage.getIv()
            );
            byte[] decryptedData = PQCryptoUtils.decryptAES(aesKey, encryptedData);
            SignedUpdateBundle bundle = deserializeBundle(decryptedData);
            report.steps.get(1).status = "success";
            if (consoleLogs != null) {
                consoleLogs.add("[AES-256-GCM] Decryption OK. Payload decrypted, bundle deserialized.");
            }

            // Step 3: Verify signature
            byte[] dataToVerify = bundle.serializeForSigning();
            if (consoleLogs != null) {
                int sigLen = bundle.getSignature() != null ? bundle.getSignature().length : 0;
                consoleLogs.add("[DILITHIUM-3] Verifying signature... Signature length: " + sigLen + " bytes. Data-to-verify length: " + dataToVerify.length + " bytes");
            }
            boolean signatureValid = PQCryptoUtils.verifyDilithium(
                    serverDilithiumPublicKey,
                    dataToVerify,
                    bundle.getSignature()
            );
            if (!signatureValid) {
                report.steps.get(2).status = "failed";
                report.steps.get(2).message = "Invalid Dilithium signature";
                report.success = false;
                report.errorMessage = "Signature verification failed";
                if (consoleLogs != null) {
                    consoleLogs.add("[DILITHIUM-3] Signature verification FAILED. Update rejected.");
                }
                return report;
            }
            report.steps.get(2).status = "success";
            if (consoleLogs != null) {
                consoleLogs.add("[DILITHIUM-3] Signature verification OK.");
            }

            // Step 4: Verify hash chain
            UpdateMetadata metadata = bundle.getMetadata();
            byte[] prevHash = metadata.getPrevHash();
            if (consoleLogs != null) {
                String expectedHex = PQCryptoUtils.bytesToHex(storedHash);
                String receivedHex = PQCryptoUtils.bytesToHex(prevHash);
                consoleLogs.add("[SHA3-512] Hash chain validation — stored (expected) hash: 0x" + expectedHex.substring(0, Math.min(32, expectedHex.length())) + "..., received prevHash: 0x" + receivedHex.substring(0, Math.min(32, receivedHex.length())) + "...");
            }
            if (!java.util.Arrays.equals(prevHash, storedHash)) {
                report.steps.get(3).status = "failed";
                report.steps.get(3).message = "Hash mismatch - Rollback attack detected";
                report.success = false;
                report.errorMessage = "SECURITY ALERT: Hash Mismatch. Rollback Attack Prevented.";
                if (consoleLogs != null) {
                    String expectedHex = PQCryptoUtils.bytesToHex(storedHash);
                    String receivedHex = PQCryptoUtils.bytesToHex(prevHash);
                    consoleLogs.add("[SHA3-512] Hash comparison failed: expected 0x" + expectedHex.substring(0, Math.min(48, expectedHex.length())) + "..., got 0x" + receivedHex.substring(0, Math.min(48, receivedHex.length())) + "...");
                    consoleLogs.add("[SHA3-512] Rollback / replay detected. Update rejected.");
                }
                return report;
            }
            report.steps.get(3).status = "success";
            if (consoleLogs != null) {
                consoleLogs.add("[SHA3-512] Hash chain validation OK. Proceeding to install.");
            }

            installUpdate(bundle);
            byte[] newVersionHash = PQCryptoUtils.computeSHA3(bundle.getFirmwareData());
            deviceStateManager.save(new DeviceState(metadata.getVersion(), java.util.Arrays.copyOf(newVersionHash, newVersionHash.length)));
            storedHash = java.util.Arrays.copyOf(newVersionHash, newVersionHash.length);
            currentVersion = metadata.getVersion();

            report.success = true;
            report.version = metadata.getVersion();
            if (consoleLogs != null) {
                consoleLogs.add("[INSTALL] Update installed. Version: " + metadata.getVersion() + ". Persisted to " + DeviceStateManager.STATE_FILE);
                consoleLogs.add("[DISK] Decrypted firmware written to ./" + ClientFirmwareStorage.pathForLogs());
            }
            return report;

        } catch (Exception e) {
            if (consoleLogs != null) {
                consoleLogs.add("[ERROR] Step failed with exception: " + e.getClass().getSimpleName() + " — " + e.getMessage());
            }
            for (StepResult step : report.steps) {
                if ("pending".equals(step.status)) {
                    step.status = "failed";
                    step.message = e.getMessage();
                    break;
                }
            }
            report.success = false;
            report.errorMessage = e.getMessage();
            return report;
        }
    }

    /**
     * Process and install an update package read from {@code ./storage/server/latest_update.pkg}.
     * The in-memory parameter is ignored.
     */
    public boolean processUpdate(UpdatePackage updatePackageIgnored) throws Exception {
        UpdatePackage updatePackage = UpdatePackageStorage.load();

        System.out.println("\n[CLIENT] Phase 3: Processing update package from " + UpdatePackageStorage.SERVER_PKG_PATH.toAbsolutePath() + "...");

        try {
            byte[] decapsulatedKeyBytes = PQCryptoUtils.decapsulateKyber(
                    kyberKeyPair,
                    updatePackage.getEncapsulatedKey()
            );
            SecretKey aesKey = PQCryptoUtils.createAESKey(decapsulatedKeyBytes);
            System.out.println("[CLIENT] Step 1 - Decapsulate: Recovered AES key from Kyber KEM");

            PQCryptoUtils.EncryptedData encryptedData = new PQCryptoUtils.EncryptedData(
                    updatePackage.getEncryptedPayload(),
                    updatePackage.getIv()
            );
            byte[] decryptedData = PQCryptoUtils.decryptAES(aesKey, encryptedData);
            System.out.println("[CLIENT] Step 2 - Decrypt: Decrypted payload");

            SignedUpdateBundle bundle = deserializeBundle(decryptedData);

            byte[] dataToVerify = bundle.serializeForSigning();
            boolean signatureValid = PQCryptoUtils.verifyDilithium(
                    serverDilithiumPublicKey,
                    dataToVerify,
                    bundle.getSignature()
            );

            if (!signatureValid) {
                System.err.println("[CLIENT] Step 3 - Verify: SIGNATURE VERIFICATION FAILED!");
                System.err.println("[CLIENT] Update rejected: Invalid signature");
                return false;
            }
            System.out.println("[CLIENT] Step 3 - Verify: Dilithium signature verified");

            UpdateMetadata metadata = bundle.getMetadata();
            byte[] prevHash = metadata.getPrevHash();

            if (!java.util.Arrays.equals(prevHash, storedHash)) {
                System.err.println("[CLIENT] Step 4 - Hash-Chain: HASH MISMATCH!");
                System.err.println("[CLIENT] Expected: " + PQCryptoUtils.bytesToHex(storedHash).substring(0, 16) + "...");
                System.err.println("[CLIENT] Received: " + PQCryptoUtils.bytesToHex(prevHash).substring(0, 16) + "...");
                System.err.println("[CLIENT] Update rejected: Rollback attack detected!");
                return false;
            }
            System.out.println("[CLIENT] Step 4 - Hash-Chain: Previous hash verified (rollback protection OK)");

            System.out.println("[CLIENT] Step 5 - Install: All security checks passed");
            installUpdate(bundle);

            byte[] newVersionHash = PQCryptoUtils.computeSHA3(bundle.getFirmwareData());
            deviceStateManager.save(new DeviceState(metadata.getVersion(), java.util.Arrays.copyOf(newVersionHash, newVersionHash.length)));
            storedHash = java.util.Arrays.copyOf(newVersionHash, newVersionHash.length);
            currentVersion = metadata.getVersion();
            System.out.println("[CLIENT] Stored hash updated to version " + metadata.getVersion() + " hash (persisted)");

            return true;

        } catch (Exception e) {
            System.err.println("[CLIENT] Update processing failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private SignedUpdateBundle deserializeBundle(byte[] data) throws Exception {
        ByteArrayInputStream bais = new ByteArrayInputStream(data);
        ObjectInputStream ois = new ObjectInputStream(bais);
        return (SignedUpdateBundle) ois.readObject();
    }

    private void installUpdate(SignedUpdateBundle bundle) throws IOException {
        ClientFirmwareStorage.writeInstalledFirmware(bundle.getFirmwareData());
        System.out.println("\n========================================");
        System.out.println("  UPDATE INSTALLATION SUCCESSFUL!");
        System.out.println("  Version: " + bundle.getMetadata().getVersion());
        System.out.println("  Firmware Size: " + bundle.getFirmwareData().length + " bytes");
        System.out.println("  Written to: " + ClientFirmwareStorage.INSTALLED_FIRMWARE_PATH.toAbsolutePath());
        System.out.println("========================================\n");
    }

    public static class UpdateProcessReport {
        public java.util.List<StepResult> steps = new java.util.ArrayList<>();
        public boolean success;
        public String version;
        public String errorMessage;
    }

    public static class StepResult {
        public String name;
        public String status;
        public String message;

        public StepResult(String name, String status, String message) {
            this.name = name;
            this.status = status;
            this.message = message;
        }
    }
}
