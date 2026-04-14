package com.crypto.pqc;

import java.io.Serializable;

/**
 * Metadata for firmware updates containing version information
 * and hash chain data for rollback protection.
 */
public class UpdateMetadata implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String version;
    private byte[] prevHash;  // SHA-3 hash of the previous version
    
    public UpdateMetadata(String version, byte[] prevHash) {
        this.version = version;
        this.prevHash = prevHash;
    }
    
    public String getVersion() {
        return version;
    }
    
    public byte[] getPrevHash() {
        return prevHash;
    }
    
    @Override
    public String toString() {
        return "UpdateMetadata{version='" + version + "', prevHash=" + 
               (prevHash != null ? PQCryptoUtils.bytesToHex(prevHash).substring(0, 16) + "..." : "null") + "}";
    }
}

