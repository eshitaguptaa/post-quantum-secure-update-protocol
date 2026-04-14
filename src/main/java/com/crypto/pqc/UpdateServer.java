package com.crypto.pqc;

import com.crypto.pqc.storage.UpdateManifestStorage;
import com.crypto.pqc.storage.UpdatePackageStorage;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.List;
import javax.crypto.SecretKey;

public class UpdateServer {
    
    private final PrivateKey dilithiumPrivateKey;
    private final PublicKey dilithiumPublicKey;
    
    public UpdateServer() throws Exception {
        KeyPair dilithiumKeyPair = PQCryptoUtils.generateDilithiumKeyPair();
        this.dilithiumPrivateKey = dilithiumKeyPair.getPrivate();
        this.dilithiumPublicKey = dilithiumKeyPair.getPublic();
        System.out.println("[SERVER] Dilithium key pair generated");
    }
    
    public PublicKey getPublicKey() {
        return dilithiumPublicKey;
    }
    
    public UpdatePackage prepareUpdate(byte[] firmwareData, byte[] prevHash,
                                       PublicKey clientKyberPublicKey) throws Exception {
        return prepareUpdate(firmwareData, "2.0", prevHash, clientKyberPublicKey, null);
    }

    public UpdatePackage prepareUpdate(byte[] firmwareData, byte[] prevHash,
                                       PublicKey clientKyberPublicKey, List<String> consoleLogs) throws Exception {
        return prepareUpdate(firmwareData, "2.0", prevHash, clientKyberPublicKey, consoleLogs);
    }

    public UpdatePackage prepareUpdate(byte[] firmwareData, String version, byte[] prevHash,
                                       PublicKey clientKyberPublicKey) throws Exception {
        return prepareUpdate(firmwareData, version, prevHash, clientKyberPublicKey, null);
    }

    public UpdatePackage prepareUpdate(byte[] firmwareData, String version, byte[] prevHash,
                                       PublicKey clientKyberPublicKey, List<String> consoleLogs) throws Exception {
        
        System.out.println("[SERVER] Phase 2: Preparing update package...");
        if (consoleLogs != null) {
            consoleLogs.add("[SERVER] Preparing update package for version " + version + " (algorithm: CRYSTALS-Dilithium + Kyber + AES-256-GCM)");
        }
        
        UpdateMetadata metadata = new UpdateMetadata(version, prevHash);
        System.out.println("[SERVER] Step 1 - Bundle: Created metadata for version " + version);
        String prevHashHexFull = PQCryptoUtils.bytesToHex(prevHash);
        String packagingLine = "[SERVER] Packaging Update: Version " + version + " linked to PrevHash " + prevHashHexFull;
        System.out.println(packagingLine);
        if (consoleLogs != null) {
            consoleLogs.add(packagingLine);
            consoleLogs.add("[BUNDLE] Metadata created — version: " + version + ", prevHash (SHA3-512): 0x" + prevHashHexFull.substring(0, Math.min(32, prevHashHexFull.length())) + "...");
        }
        UpdateManifestStorage.writeServerManifest(version, prevHash);
        if (consoleLogs != null) {
            consoleLogs.add("[DISK] Plaintext server manifest written to ./" + UpdateManifestStorage.pathForLogs()
                    + " (version + prevHash + algorithms, before encryption)");
        }
        
        SignedUpdateBundle bundle = createSignedBundle(firmwareData, metadata);
        System.out.println("[SERVER] Step 2 - Sign: Signed bundle with Dilithium");
        if (consoleLogs != null) {
            int sigLen = bundle.getSignature() != null ? bundle.getSignature().length : 0;
            String sigSnippet = bundle.getSignature() != null && bundle.getSignature().length > 0
                ? PQCryptoUtils.bytesToHex(bundle.getSignature()).substring(0, Math.min(24, PQCryptoUtils.bytesToHex(bundle.getSignature()).length())) : "N/A";
            consoleLogs.add("[DILITHIUM-3] Signing bundle... Signature length: " + sigLen + " bytes. Signature snippet: 0x" + sigSnippet + "...");
        }
        
        SecretKey aesKey = PQCryptoUtils.generateAESKey();
        byte[] serializedBundle = serializeBundle(bundle);
        PQCryptoUtils.EncryptedData encrypted = PQCryptoUtils.encryptAES(aesKey, serializedBundle);
        System.out.println("[SERVER] Step 3 - Encrypt: Encrypted bundle with AES-256-GCM");
        if (consoleLogs != null) {
            String ivHex = PQCryptoUtils.bytesToHex(encrypted.getIv());
            String ctHex = PQCryptoUtils.bytesToHex(encrypted.getCiphertext());
            consoleLogs.add("[AES-256-GCM] Encrypting signed bundle... Plaintext length: " + serializedBundle.length + " bytes. IV snippet: 0x" + ivHex.substring(0, Math.min(24, ivHex.length())) + "...");
            consoleLogs.add("[AES-256-GCM] Ciphertext length: " + encrypted.getCiphertext().length + " bytes. Ciphertext snippet: 0x" + ctHex.substring(0, Math.min(32, ctHex.length())) + "...");
        }
        
        PQCryptoUtils.EncapsulatedKey encapsulated = PQCryptoUtils.encapsulateKyber(clientKyberPublicKey);
        SecretKey kemDerivedKey = PQCryptoUtils.createAESKey(encapsulated.getSharedSecret());
        PQCryptoUtils.EncryptedData finalEncrypted = PQCryptoUtils.encryptAES(kemDerivedKey, serializedBundle);
        System.out.println("[SERVER] Step 4 - Encapsulate: Encapsulated AES key with Kyber KEM");
        if (consoleLogs != null) {
            String encHex = PQCryptoUtils.bytesToHex(encapsulated.getEncapsulated());
            String sharedHex = PQCryptoUtils.bytesToHex(encapsulated.getSharedSecret());
            consoleLogs.add("[KYBER-768] Encapsulating shared secret for client public key... Ciphertext snippet: 0x" + encHex.substring(0, Math.min(32, encHex.length())) + "...");
            consoleLogs.add("[KYBER-768] Shared secret (AES-256 key material) snippet: 0x" + sharedHex.substring(0, Math.min(32, sharedHex.length())) + "...");
        }
        
        UpdatePackage updatePackage = new UpdatePackage(
            encapsulated.getEncapsulated(),
            finalEncrypted.getCiphertext(),
            finalEncrypted.getIv()
        );
        System.out.println("[SERVER] Step 5 - Transmit: Update package ready for transmission");
        if (consoleLogs != null) {
            consoleLogs.add("[TRANSMIT] Update package assembled — encapsulated key: " + updatePackage.getEncapsulatedKey().length + " bytes, ciphertext: " + updatePackage.getEncryptedPayload().length + " bytes, IV: " + updatePackage.getIv().length + " bytes");
        }

        UpdatePackageStorage.save(updatePackage);
        if (consoleLogs != null) {
            consoleLogs.add("[DISK] Serialized update package to ./" + UpdatePackageStorage.pathForLogs() + " (encrypted payload at rest)");
        }
        
        return updatePackage;
    }
    
    private SignedUpdateBundle createSignedBundle(byte[] firmwareData, UpdateMetadata metadata) 
            throws Exception {
        SignedUpdateBundle tempBundle = new SignedUpdateBundle(firmwareData, metadata, null);
        
        byte[] dataToSign = tempBundle.serializeForSigning();
        
        byte[] signature = PQCryptoUtils.signDilithium(dilithiumPrivateKey, dataToSign);
        
        return new SignedUpdateBundle(firmwareData, metadata, signature);
    }
    
    private byte[] serializeBundle(SignedUpdateBundle bundle) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(bundle);
        oos.flush();
        return baos.toByteArray();
    }
}

