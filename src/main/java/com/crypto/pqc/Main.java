package com.crypto.pqc;

import java.security.PublicKey;

/**
 * Main demonstration class for Post-Quantum Secure Update Protocol
 * 
 * This demonstrates the complete workflow:
 * - Phase 1: Key generation and initialization
 * - Phase 2: Server creates and prepares update
 * - Phase 3: Client receives and verifies update
 */
public class Main {
    
    public static void main(String[] args) {
        try {
            System.out.println("========================================");
            System.out.println("Post-Quantum Secure Update Protocol");
            System.out.println("CRYSTALS-Kyber + CRYSTALS-Dilithium");
            System.out.println("========================================\n");
            
            // Phase 1: Setup & Key Generation
            System.out.println("PHASE 1: Setup & Key Generation");
            System.out.println("----------------------------------------");
            
            // Initialize Server
            UpdateServer server = new UpdateServer();
            PublicKey serverPublicKey = server.getPublicKey();
            
            // Create initial firmware version 1.0
            byte[] firmwareV1 = "Firmware Version 1.0 - Initial Release".getBytes();
            byte[] hashV1 = PQCryptoUtils.computeSHA3(firmwareV1);
            System.out.println("[INIT] Initial firmware hash computed: " + 
                               PQCryptoUtils.bytesToHex(hashV1).substring(0, 16) + "...");
            
            // Initialize Client with server's public key and initial hash
            ClientDevice client = new ClientDevice(serverPublicKey, hashV1);
            PublicKey clientKyberPublicKey = client.getKyberPublicKey();
            
            System.out.println("\nPhase 1 Complete: All keys generated and configured\n");
            
            // Phase 2: Server Workflow
            System.out.println("PHASE 2: Server Workflow (The Sender)");
            System.out.println("----------------------------------------");
            
            // Create new firmware version 2.0
            byte[] firmwareV2 = "Firmware Version 2.0 - Security Update with New Features".getBytes();
            System.out.println("[SERVER] Created firmware update v2.0 (" + firmwareV2.length + " bytes)");
            
            // Server prepares the update
            UpdatePackage updatePackage = server.prepareUpdate(
                firmwareV2,
                hashV1,  // Previous version hash
                clientKyberPublicKey
            );
            
            System.out.println("\nPhase 2 Complete: Update package ready for transmission\n");
            
            // Simulate transmission (in real scenario, this would be over network)
            System.out.println("[NETWORK] Transmitting update package to client...");
            System.out.println("  - Encapsulated key size: " + updatePackage.getEncapsulatedKey().length + " bytes");
            System.out.println("  - Encrypted payload size: " + updatePackage.getEncryptedPayload().length + " bytes");
            System.out.println("  - IV size: " + updatePackage.getIv().length + " bytes\n");
            
            // Phase 3: Client Workflow
            System.out.println("PHASE 3: Client Workflow (The Receiver)");
            System.out.println("----------------------------------------");
            
            // Client processes the update
            boolean success = client.processUpdate(updatePackage);
            
            if (success) {
                System.out.println("\n✓ Update successfully installed!");
            } else {
                System.out.println("\n✗ Update installation failed!");
            }
            
            // Demonstrate rollback protection
            System.out.println("\n========================================");
            System.out.println("Testing Rollback Protection");
            System.out.println("========================================");
            
            // Try to send an old version (should be rejected)
            System.out.println("\n[TEST] Attempting to install old version (v1.0) - should be rejected...");
            UpdatePackage oldPackage = server.prepareUpdate(
                firmwareV1,  // Old firmware
                hashV1,      // Old hash
                clientKyberPublicKey
            );
            
            boolean rollbackSuccess = client.processUpdate(oldPackage);
            if (!rollbackSuccess) {
                System.out.println("\n✓ Rollback attack successfully prevented!");
            } else {
                System.out.println("\n✗ ERROR: Rollback protection failed!");
            }
            
            System.out.println("\n========================================");
            System.out.println("Protocol Demonstration Complete");
            System.out.println("========================================");
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

