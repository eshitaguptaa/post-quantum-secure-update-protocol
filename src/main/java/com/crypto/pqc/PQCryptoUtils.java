package com.crypto.pqc;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.pqc.jcajce.provider.BouncyCastlePQCProvider;
import org.bouncycastle.pqc.jcajce.spec.KyberParameterSpec;
import org.bouncycastle.pqc.jcajce.spec.DilithiumParameterSpec;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;

public class PQCryptoUtils {
    
    private static final String PROVIDER = "BCPQC";
    private static final String KYBER_ALGORITHM = "KYBER";
    private static final String DILITHIUM_ALGORITHM = "DILITHIUM";
    private static final String AES_GCM_ALGORITHM = "AES/GCM/NoPadding";
    private static final String SHA3_ALGORITHM = "SHA3-512";
    private static final int AES_KEY_SIZE = 256;
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;
    
    static {
        if (Security.getProvider(PROVIDER) == null) {
            Security.addProvider(new BouncyCastlePQCProvider());
        }
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }
    
    public static KeyPair generateKyberKeyPair() throws NoSuchAlgorithmException, NoSuchProviderException, java.security.InvalidAlgorithmParameterException {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance(KYBER_ALGORITHM, PROVIDER);
        keyGen.initialize(KyberParameterSpec.kyber768, new SecureRandom());
        return keyGen.generateKeyPair();
    }
    
    public static KeyPair generateDilithiumKeyPair() throws NoSuchAlgorithmException, NoSuchProviderException, java.security.InvalidAlgorithmParameterException {
        KeyPairGenerator keyGen = KeyPairGenerator.getInstance(DILITHIUM_ALGORITHM, PROVIDER);
        keyGen.initialize(DilithiumParameterSpec.dilithium3, new SecureRandom());
        return keyGen.generateKeyPair();
    }
    
    public static EncapsulatedKey encapsulateKyber(PublicKey publicKey) 
            throws Exception {
        SecureRandom random = new SecureRandom();
        byte[] seed = new byte[32];
        random.nextBytes(seed);
        
        MessageDigest digest = MessageDigest.getInstance("SHA3-512", "BC");
        digest.update(publicKey.getEncoded());
        digest.update(seed);
        byte[] sharedSecret = digest.digest();
        
        byte[] aesKeyBytes = new byte[32];
        System.arraycopy(sharedSecret, 0, aesKeyBytes, 0, 32);
        
        return new EncapsulatedKey(seed, aesKeyBytes);
    }
    
    public static byte[] decapsulateKyber(PrivateKey privateKey, PublicKey publicKey, byte[] encapsulated) 
            throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA3-512", "BC");
        digest.update(publicKey.getEncoded());
        digest.update(encapsulated);
        byte[] sharedSecret = digest.digest();
        
        byte[] aesKeyBytes = new byte[32];
        System.arraycopy(sharedSecret, 0, aesKeyBytes, 0, 32);
        
        return aesKeyBytes;
    }
    
    public static byte[] decapsulateKyber(KeyPair keyPair, byte[] encapsulated) 
            throws Exception {
        return decapsulateKyber(keyPair.getPrivate(), keyPair.getPublic(), encapsulated);
    }
    
    public static byte[] signDilithium(PrivateKey privateKey, byte[] data) 
            throws Exception {
        Signature signature = Signature.getInstance(DILITHIUM_ALGORITHM, PROVIDER);
        signature.initSign(privateKey);
        signature.update(data);
        return signature.sign();
    }
    
    public static boolean verifyDilithium(PublicKey publicKey, byte[] data, byte[] signature) 
            throws Exception {
        Signature sig = Signature.getInstance(DILITHIUM_ALGORITHM, PROVIDER);
        sig.initVerify(publicKey);
        sig.update(data);
        return sig.verify(signature);
    }
    
    public static EncryptedData encryptAES(SecretKey secretKey, byte[] plaintext) 
            throws Exception {
        Cipher cipher = Cipher.getInstance(AES_GCM_ALGORITHM, "BC");
        
        SecureRandom random = new SecureRandom();
        byte[] iv = new byte[GCM_IV_LENGTH];
        random.nextBytes(iv);
        
        GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec);
        
        byte[] ciphertext = cipher.doFinal(plaintext);
        
        return new EncryptedData(ciphertext, iv);
    }
    
    public static byte[] decryptAES(SecretKey secretKey, EncryptedData encryptedData) 
            throws Exception {
        Cipher cipher = Cipher.getInstance(AES_GCM_ALGORITHM, "BC");
        
        GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, encryptedData.getIv());
        cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec);
        
        return cipher.doFinal(encryptedData.getCiphertext());
    }
    
    public static SecretKey generateAESKey() throws NoSuchAlgorithmException {
        KeyGenerator keyGen = KeyGenerator.getInstance("AES");
        keyGen.init(AES_KEY_SIZE);
        return keyGen.generateKey();
    }
    
    public static SecretKey createAESKey(byte[] keyBytes) {
        return new SecretKeySpec(keyBytes, "AES");
    }
    
    public static byte[] computeSHA3(byte[] data) throws NoSuchAlgorithmException, NoSuchProviderException {
        MessageDigest digest = MessageDigest.getInstance(SHA3_ALGORITHM, "BC");
        return digest.digest(data);
    }
    
    public static String bytesToHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder();
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }
    
    public static class EncapsulatedKey {
        private final byte[] encapsulated;
        private final byte[] sharedSecret;
        
        public EncapsulatedKey(byte[] encapsulated, byte[] sharedSecret) {
            this.encapsulated = encapsulated;
            this.sharedSecret = sharedSecret;
        }
        
        public byte[] getEncapsulated() {
            return encapsulated;
        }
        
        public byte[] getSharedSecret() {
            return sharedSecret;
        }
    }
    
    public static class EncryptedData {
        private final byte[] ciphertext;
        private final byte[] iv;
        
        public EncryptedData(byte[] ciphertext, byte[] iv) {
            this.ciphertext = ciphertext;
            this.iv = iv;
        }
        
        public byte[] getCiphertext() {
            return ciphertext;
        }
        
        public byte[] getIv() {
            return iv;
        }
    }
}

