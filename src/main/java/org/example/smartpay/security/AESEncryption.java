package org.example.smartpay.security;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Properties;
import java.io.InputStream;

public class AESEncryption {
    private static SecretKeySpec secretKey;

    static {
        try {
            // Load key from config
            Properties prop = new Properties();
            try (InputStream input = AESEncryption.class.getClassLoader().getResourceAsStream("config.properties")) {
                if (input != null) {
                    prop.load(input);
                }
            }
            String rawKey = prop.getProperty("aes.secret.key", "SmartPaySecureKeyVeinTemplates256");
            
            // Adjust key to 32 bytes (256 bits)
            byte[] keyBytes = new byte[32];
            byte[] rawBytes = rawKey.getBytes(StandardCharsets.UTF_8);
            System.arraycopy(rawBytes, 0, keyBytes, 0, Math.min(rawBytes.length, 32));
            
            secretKey = new SecretKeySpec(keyBytes, "AES");
        } catch (Exception e) {
            e.printStackTrace();
            // Fallback key
            byte[] keyBytes = new byte[32];
            System.arraycopy("FallbackSecretKeySmartPay32Bytes".getBytes(StandardCharsets.UTF_8), 0, keyBytes, 0, 32);
            secretKey = new SecretKeySpec(keyBytes, "AES");
        }
    }

    public static String encrypt(String strToEncrypt) {
        try {
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            return Base64.getEncoder().encodeToString(cipher.doFinal(strToEncrypt.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            System.err.println("Error while encrypting: " + e.toString());
            return null;
        }
    }

    public static String decrypt(String strToDecrypt) {
        try {
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            return new String(cipher.doFinal(Base64.getDecoder().decode(strToDecrypt)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("Error while decrypting: " + e.toString());
            return null;
        }
    }

    public static byte[] encryptBytes(byte[] bytesToEncrypt) {
        try {
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            return cipher.doFinal(bytesToEncrypt);
        } catch (Exception e) {
            System.err.println("Error while encrypting bytes: " + e.toString());
            return null;
        }
    }

    public static byte[] decryptBytes(byte[] bytesToDecrypt) {
        try {
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            return cipher.doFinal(bytesToDecrypt);
        } catch (Exception e) {
            System.err.println("Error while decrypting bytes: " + e.toString());
            return null;
        }
    }
}
