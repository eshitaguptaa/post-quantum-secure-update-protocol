package com.crypto.pqc;

import java.io.Serializable;

/**
 * Complete update package containing encrypted payload and encapsulated key.
 * This is what gets transmitted from server to client.
 */
public class UpdatePackage implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private byte[] encapsulatedKey;  // Kyber encapsulated AES key
    private byte[] encryptedPayload; // AES-256-GCM encrypted data
    private byte[] iv;               // GCM IV
    
    public UpdatePackage(byte[] encapsulatedKey, byte[] encryptedPayload, byte[] iv) {
        this.encapsulatedKey = encapsulatedKey;
        this.encryptedPayload = encryptedPayload;
        this.iv = iv;
    }
    
    public byte[] getEncapsulatedKey() {
        return encapsulatedKey;
    }
    
    public byte[] getEncryptedPayload() {
        return encryptedPayload;
    }
    
    public byte[] getIv() {
        return iv;
    }
}

