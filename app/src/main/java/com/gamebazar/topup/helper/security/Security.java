package com.gamebazar.topup.helper.security;

import android.util.Base64;
import android.util.Log;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class Security {
    static {
        System.loadLibrary("native-lib");
    }
    public native static String getPass();
    public static String SECRETARY = new String(Base64.decode(getPass(), Base64.DEFAULT));
    // Decrypt the data
    public static String decryptData(String encodedString) {
        try {
            // Decode the base64 string using Android's Base64 class
            byte[] decodedBytes = Base64.decode(encodedString, Base64.DEFAULT);

            // AES requires a 16-byte key (128 bits)
            byte[] passwordBytes = SECRETARY.getBytes("UTF-8");
            SecretKeySpec secretKeySpec = new SecretKeySpec(passwordBytes, "AES");

            // Initialize cipher for AES decryption
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, secretKeySpec);

            // Perform decryption
            byte[] decryptedBytes = cipher.doFinal(decodedBytes);

            // Convert decrypted bytes to string
            return new String(decryptedBytes, "UTF-8");
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // Encrypt the data
    public static String encryptData(String plainText) {
        try {
            // AES requires a 16-byte key (128 bits)
            byte[] passwordBytes = SECRETARY.getBytes("UTF-8");
            SecretKeySpec secretKeySpec = new SecretKeySpec(passwordBytes, "AES");

            // Initialize cipher for AES encryption
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec);

            // Encrypt the plain text
            byte[] encryptedBytes = cipher.doFinal(plainText.getBytes("UTF-8"));

            // Return the encrypted string as base64 encoding using Android's Base64 class
            Log.d("ENCODED_DATA", "data: "+Base64.encodeToString(encryptedBytes, Base64.DEFAULT));
            return Base64.encodeToString(encryptedBytes, Base64.DEFAULT);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
