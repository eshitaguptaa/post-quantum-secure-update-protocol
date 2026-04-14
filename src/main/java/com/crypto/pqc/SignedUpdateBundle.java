package com.crypto.pqc;

import java.io.Serializable;

/**
 * Signed update bundle containing the firmware data, metadata, and signature.
 * This is what gets encrypted before transmission.
 */
public class SignedUpdateBundle implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private byte[] firmwareData;
    private UpdateMetadata metadata;
    private byte[] signature;
    
    public SignedUpdateBundle(byte[] firmwareData, UpdateMetadata metadata, byte[] signature) {
        this.firmwareData = firmwareData;
        this.metadata = metadata;
        this.signature = signature;
    }
    
    public byte[] getFirmwareData() {
        return firmwareData;
    }
    
    public UpdateMetadata getMetadata() {
        return metadata;
    }
    
    public byte[] getSignature() {
        return signature;
    }
    
    /**
     * Serialize the bundle for signing (firmware + metadata)
     */
    public byte[] serializeForSigning() {
        // Simple serialization: concatenate firmware and metadata version/hash
        byte[] versionBytes = metadata.getVersion().getBytes();
        byte[] prevHashBytes = metadata.getPrevHash();
        
        byte[] result = new byte[firmwareData.length + versionBytes.length + prevHashBytes.length];
        System.arraycopy(firmwareData, 0, result, 0, firmwareData.length);
        System.arraycopy(versionBytes, 0, result, firmwareData.length, versionBytes.length);
        System.arraycopy(prevHashBytes, 0, result, firmwareData.length + versionBytes.length, prevHashBytes.length);
        
        return result;
    }
}

