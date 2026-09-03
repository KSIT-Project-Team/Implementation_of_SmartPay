package org.example.smartpay.security;

import org.mindrot.jbcrypt.BCrypt;

public class BCryptHasher {

    // Hash a password
    public static String hashPassword(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(10));
    }

    // Verify password match
    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (Exception e) {
            System.err.println("BCrypt verification failed: " + e.getMessage());
            return false;
        }
    }
}
