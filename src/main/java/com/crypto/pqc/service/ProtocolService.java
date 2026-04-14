package com.crypto.pqc.service;

import com.crypto.pqc.ClientDevice;
import com.crypto.pqc.PQCryptoUtils;
import com.crypto.pqc.UpdatePackage;
import com.crypto.pqc.UpdateServer;
import com.crypto.pqc.dto.UpdateResponse;
import com.crypto.pqc.state.DeviceStateManager;
import com.crypto.pqc.storage.UpdatePackageStorage;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProtocolService {

    private UpdateServer server;
    private ClientDevice client;
    private byte[] firmwareV1;
    private byte[] firmwareV2;
    private byte[] hashV1;

    @PostConstruct
    public void init() throws Exception {
        server = new UpdateServer();
        firmwareV1 = "Firmware Version 1.0 - Initial Release".getBytes();
        firmwareV2 = "Firmware Version 2.0 - Security Update with New Features".getBytes();
        hashV1 = PQCryptoUtils.computeSHA3(firmwareV1);
        client = new ClientDevice(server.getPublicKey(), hashV1, "1.0");
    }

    public UpdateResponse deploySecureUpdate() throws Exception {
        List<String> consoleLogs = new ArrayList<>();
        consoleLogs.add("=== Deploy Secure Update (v2.0) ===");
        new DeviceStateManager().delete();
        client = new ClientDevice(server.getPublicKey(), hashV1, "1.0");
        server.prepareUpdate(firmwareV2, hashV1, client.getKyberPublicKey(), consoleLogs);
        return toResponse(client.processUpdateWithReport(consoleLogs), consoleLogs);
    }

    public UpdateResponse simulateRollbackAttack() throws Exception {
        List<String> consoleLogs = new ArrayList<>();
        consoleLogs.add("=== Simulate Rollback Attack (v1.0) ===");
        server.prepareUpdate(firmwareV1, "1.0", hashV1, client.getKyberPublicKey(), consoleLogs);
        return toResponse(client.processUpdateWithReport(consoleLogs), consoleLogs);
    }

    public UpdateResponse simulateMitMAttack() throws Exception {
        List<String> consoleLogs = new ArrayList<>();
        consoleLogs.add("=== Simulate MITM / Tampering Attack ===");
        consoleLogs.add("[MITM] Attacker intercepts valid update and modifies ciphertext in transit.");
        new DeviceStateManager().delete();
        client = new ClientDevice(server.getPublicKey(), hashV1, "1.0");
        UpdatePackage pkg = server.prepareUpdate(firmwareV2, hashV1, client.getKyberPublicKey(), consoleLogs);
        byte[] tamperedPayload = pkg.getEncryptedPayload().clone();
        SecureRandom rng = new SecureRandom();
        int flipCount = Math.min(5, Math.max(2, tamperedPayload.length / 100));
        for (int i = 0; i < flipCount; i++) {
            int idx = rng.nextInt(tamperedPayload.length);
            tamperedPayload[idx] ^= (byte) (1 << (rng.nextInt(8)));
        }
        UpdatePackage tamperedPkg = new UpdatePackage(pkg.getEncapsulatedKey(), tamperedPayload, pkg.getIv());
        UpdatePackageStorage.save(tamperedPkg);
        consoleLogs.add("[MITM] Tampering applied: flipped " + flipCount + " random bit(s) in AES-GCM ciphertext. Ciphertext snippet after tamper: 0x" + PQCryptoUtils.bytesToHex(tamperedPayload).substring(0, Math.min(32, PQCryptoUtils.bytesToHex(tamperedPayload).length())) + "...");
        consoleLogs.add("[DISK] Overwrote ./" + UpdatePackageStorage.pathForLogs() + " with tampered ciphertext");
        consoleLogs.add("[CLIENT] Processing intercepted (tampered) package...");
        return toResponse(client.processUpdateWithReport(consoleLogs), consoleLogs);
    }

    public UpdateResponse simulateReplayAttack() throws Exception {
        List<String> consoleLogs = new ArrayList<>();
        consoleLogs.add("=== Simulate Replay Attack ===");
        consoleLogs.add("[REPLAY] Ensuring device is at v2.0, then sending previously valid v1.0 package.");
        deploySecureUpdate();
        consoleLogs.add("[REPLAY] Device now at v2.0. Preparing valid v1.0 package (replay payload).");
        server.prepareUpdate(firmwareV1, "1.0", hashV1, client.getKyberPublicKey(), consoleLogs);
        consoleLogs.add("[CLIENT] Processing replayed v1.0 package (expect hash-chain failure)...");
        return toResponse(client.processUpdateWithReport(consoleLogs), consoleLogs);
    }

    private UpdateResponse toResponse(ClientDevice.UpdateProcessReport report, List<String> consoleLogs) {
        UpdateResponse resp = new UpdateResponse();
        resp.success = report.success;
        resp.version = report.version;
        resp.errorMessage = report.errorMessage;
        resp.steps = report.steps.stream()
                .map(s -> new UpdateResponse.StepResultDto(s.name, s.status, s.message))
                .collect(java.util.stream.Collectors.toList());
        resp.consoleLogs = consoleLogs != null ? consoleLogs : new ArrayList<>();
        return resp;
    }
}
